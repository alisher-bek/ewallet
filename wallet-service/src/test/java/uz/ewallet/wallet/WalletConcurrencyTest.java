package uz.ewallet.wallet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import uz.ewallet.wallet.client.AuthServiceClient;
import uz.ewallet.wallet.dto.TransferRequest;
import uz.ewallet.wallet.dto.TransferResponse;
import uz.ewallet.wallet.dto.WalletResponse;
import uz.ewallet.wallet.entity.Wallet;
import uz.ewallet.wallet.repository.WalletRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Talab: "wallet-service: ... majburiy concurrency test (50 parallel transfer) va
 * idempotentlik testi" + "o'zaro transferlarda deadlock bo'lmasligi kerak".
 *
 * RabbitMQ va auth-service haqiqiy ishga tushirilmaydi — RabbitTemplate va AuthServiceClient
 * mock qilingan, chunki bu testlar faqat wallet-service'ning o'z ichidagi parallellik va
 * atomarlik kafolatlarini tekshiradi.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WalletConcurrencyTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("wallet_db_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate restTemplate;

    @Autowired
    WalletRepository walletRepository;

    @MockBean
    RabbitTemplate rabbitTemplate;

    @MockBean
    AuthServiceClient authServiceClient;

    private final Map<String, Long> emailToUserId = new HashMap<>();

    @BeforeEach
    void setUp() {
        emailToUserId.clear();
        when(authServiceClient.resolveUserIdByEmail(anyString()))
                .thenAnswer(invocation -> emailToUserId.get(invocation.getArgument(0, String.class)));
    }

    private Long createWallet(long userId, long initialBalance) {
        Wallet wallet = Wallet.builder().userId(userId).balance(initialBalance).build();
        return walletRepository.save(wallet).getId();
    }

    private void registerEmail(String email, long userId) {
        emailToUserId.put(email, userId);
    }

    private HttpEntity<TransferRequest> transferRequestEntity(long fromUserId, String idempotencyKey, TransferRequest body) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-User-Id", String.valueOf(fromUserId));
        headers.set("Idempotency-Key", idempotencyKey);
        return new HttpEntity<>(body, headers);
    }

    @Test
    void fiftyParallelTransfersFromSingleWallet_balanceShouldNeverGoNegativeOrCorrupt() throws InterruptedException {
        long senderId = 9001L;
        long initialBalance = 100_000_000L; // 1 000 000.00 so'm (tiyin'da)
        long transferAmount = 1_000_000L;   // 10 000.00 so'm
        int parallelCount = 50;

        createWallet(senderId, initialBalance);

        // Har bir parallel transfer uchun alohida qabul qiluvchi hamyon
        for (int i = 0; i < parallelCount; i++) {
            long recipientUserId = 9100L + i;
            createWallet(recipientUserId, 0L);
            registerEmail("recipient" + i + "@example.com", recipientUserId);
        }

        ExecutorService executor = Executors.newFixedThreadPool(parallelCount);
        CountDownLatch latch = new CountDownLatch(parallelCount);
        AtomicInteger successCount = new AtomicInteger();

        for (int i = 0; i < parallelCount; i++) {
            final int idx = i;
            executor.submit(() -> {
                try {
                    TransferRequest body = new TransferRequest("recipient" + idx + "@example.com", transferAmount);
                    HttpEntity<TransferRequest> entity = transferRequestEntity(senderId, UUID.randomUUID().toString(), body);
                    ResponseEntity<TransferResponse> response = restTemplate.postForEntity(
                            "http://localhost:" + port + "/api/v1/transfers", entity, TransferResponse.class);
                    if (response.getStatusCode() == HttpStatus.OK) {
                        successCount.incrementAndGet();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        assertThat(successCount.get()).isEqualTo(parallelCount);

        Wallet senderWallet = walletRepository.findByUserId(senderId).orElseThrow();
        long expectedBalance = initialBalance - (long) parallelCount * transferAmount;
        assertThat(senderWallet.getBalance()).isEqualTo(expectedBalance);
        assertThat(senderWallet.getBalance()).isGreaterThanOrEqualTo(0L);

        long totalReceived = 0L;
        for (int i = 0; i < parallelCount; i++) {
            totalReceived += walletRepository.findByUserId(9100L + i).orElseThrow().getBalance();
        }
        assertThat(totalReceived).isEqualTo((long) parallelCount * transferAmount);
    }

    @Test
    void mutualConcurrentTransfers_shouldNotDeadlockAndShouldConserveTotalBalance() throws InterruptedException {
        long userA = 9500L;
        long userB = 9501L;
        long initialBalance = 50_000_000L;
        long transferAmount = 100_000L;
        int roundsEachDirection = 25;

        createWallet(userA, initialBalance);
        createWallet(userB, initialBalance);
        registerEmail("userA@example.com", userA);
        registerEmail("userB@example.com", userB);

        int totalRequests = roundsEachDirection * 2;
        ExecutorService executor = Executors.newFixedThreadPool(20);
        CountDownLatch latch = new CountDownLatch(totalRequests);
        AtomicInteger successCount = new AtomicInteger();

        for (int i = 0; i < roundsEachDirection; i++) {
            // A -> B
            executor.submit(() -> {
                try {
                    TransferRequest body = new TransferRequest("userB@example.com", transferAmount);
                    HttpEntity<TransferRequest> entity = transferRequestEntity(userA, UUID.randomUUID().toString(), body);
                    ResponseEntity<TransferResponse> response = restTemplate.postForEntity(
                            "http://localhost:" + port + "/api/v1/transfers", entity, TransferResponse.class);
                    if (response.getStatusCode() == HttpStatus.OK) successCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
            // B -> A
            executor.submit(() -> {
                try {
                    TransferRequest body = new TransferRequest("userA@example.com", transferAmount);
                    HttpEntity<TransferRequest> entity = transferRequestEntity(userB, UUID.randomUUID().toString(), body);
                    ResponseEntity<TransferResponse> response = restTemplate.postForEntity(
                            "http://localhost:" + port + "/api/v1/transfers", entity, TransferResponse.class);
                    if (response.getStatusCode() == HttpStatus.OK) successCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        // Barcha so'rovlar deadlock'da abadiy osilib qolmasligi kerak
        boolean completedInTime = latch.await(60, java.util.concurrent.TimeUnit.SECONDS);
        executor.shutdown();

        assertThat(completedInTime).as("Barcha so'rovlar 60 soniya ichida tugashi kerak (deadlock yo'q)").isTrue();
        assertThat(successCount.get()).isEqualTo(totalRequests); // teng summalar, balans doim yetarli

        long finalA = walletRepository.findByUserId(userA).orElseThrow().getBalance();
        long finalB = walletRepository.findByUserId(userB).orElseThrow().getBalance();

        // Teng miqdorda o'zaro transfer qilingani uchun balanslar boshlang'ich holatga qaytishi kerak
        assertThat(finalA).isEqualTo(initialBalance);
        assertThat(finalB).isEqualTo(initialBalance);
        assertThat(finalA + finalB).isEqualTo(initialBalance * 2); // umumiy summa saqlanadi
    }
}
