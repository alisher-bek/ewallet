package uz.ewallet.wallet;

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
import uz.ewallet.wallet.dto.TopupRequest;
import uz.ewallet.wallet.dto.WalletResponse;
import uz.ewallet.wallet.entity.Wallet;
import uz.ewallet.wallet.repository.WalletRepository;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Talab: "topup va transfer uchun Idempotency-Key header majburiy: takroriy so'rov
 * operatsiyani qayta bajarmaydi; kalit bir xil, body boshqa — 409".
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class IdempotencyTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("wallet_db_test_idem")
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

    private HttpEntity<TopupRequest> entity(long userId, String idempotencyKey, TopupRequest body) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-User-Id", String.valueOf(userId));
        if (idempotencyKey != null) headers.set("Idempotency-Key", idempotencyKey);
        return new HttpEntity<>(body, headers);
    }

    private String topupUrl() {
        return "http://localhost:" + port + "/api/v1/wallets/my/topup";
    }

    @Test
    void sameIdempotencyKeySameBody_shouldOnlyApplyOnce() {
        long userId = 8001L;
        walletRepository.save(Wallet.builder().userId(userId).balance(0L).build());

        String key = UUID.randomUUID().toString();
        TopupRequest body = new TopupRequest(50_000L);

        ResponseEntity<WalletResponse> first = restTemplate.postForEntity(topupUrl(), entity(userId, key, body), WalletResponse.class);
        ResponseEntity<WalletResponse> second = restTemplate.postForEntity(topupUrl(), entity(userId, key, body), WalletResponse.class);

        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(first.getBody().balance()).isEqualTo(50_000L);
        assertThat(second.getBody().balance()).isEqualTo(50_000L); // qayta qo'shilmagan, keshdan qaytgan

        Wallet wallet = walletRepository.findByUserId(userId).orElseThrow();
        assertThat(wallet.getBalance()).isEqualTo(50_000L); // faqat bir marta qo'shildi
    }

    @Test
    void sameIdempotencyKeyDifferentBody_shouldReturn409() {
        long userId = 8002L;
        walletRepository.save(Wallet.builder().userId(userId).balance(0L).build());

        String key = UUID.randomUUID().toString();
        restTemplate.postForEntity(topupUrl(), entity(userId, key, new TopupRequest(10_000L)), WalletResponse.class);

        ResponseEntity<String> conflict = restTemplate.postForEntity(
                topupUrl(), entity(userId, key, new TopupRequest(99_999L)), String.class);

        assertThat(conflict.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void missingIdempotencyKey_shouldReturn400() {
        long userId = 8003L;
        walletRepository.save(Wallet.builder().userId(userId).balance(0L).build());

        ResponseEntity<String> response = restTemplate.postForEntity(
                topupUrl(), entity(userId, null, new TopupRequest(1_000L)), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void concurrentDuplicateTopupRequests_shouldApplyExactlyOnce() throws InterruptedException {
        long userId = 8004L;
        walletRepository.save(Wallet.builder().userId(userId).balance(0L).build());

        String key = UUID.randomUUID().toString();
        int parallelCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(parallelCount);
        CountDownLatch latch = new CountDownLatch(parallelCount);
        AtomicInteger okCount = new AtomicInteger();

        for (int i = 0; i < parallelCount; i++) {
            executor.submit(() -> {
                try {
                    ResponseEntity<String> resp = restTemplate.postForEntity(
                            topupUrl(), entity(userId, key, new TopupRequest(20_000L)), String.class);
                    if (resp.getStatusCode() == HttpStatus.OK) okCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }
        latch.await();
        executor.shutdown();

        // Faqat bitta so'rov haqiqatda operatsiyani bajaradi; qolganlari keshdan (200) yoki
        // "hozircha qayta ishlanmoqda" (409) javob oladi — lekin balansga faqat bir marta ta'sir qiladi.
        Wallet wallet = walletRepository.findByUserId(userId).orElseThrow();
        assertThat(wallet.getBalance()).isEqualTo(20_000L);
        assertThat(okCount.get()).isGreaterThanOrEqualTo(1);
    }
}
