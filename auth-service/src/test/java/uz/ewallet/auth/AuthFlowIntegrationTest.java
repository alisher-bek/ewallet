package uz.ewallet.auth;

import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import uz.ewallet.auth.dto.AuthResponse;
import uz.ewallet.auth.dto.LoginRequest;
import uz.ewallet.auth.dto.RefreshRequest;
import uz.ewallet.auth.dto.RegisterRequest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * auth-service uchun login/refresh oqimi testi (talab: "auth-service: login/refresh
 * oqimi testi"). RabbitMQ real ishga tushirilmaydi — RabbitTemplate mock qilingan,
 * chunki bu test faqat auth oqimini tekshiradi, event publishing'ni emas.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthFlowIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("auth_db_test")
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

    @MockBean
    RabbitTemplate rabbitTemplate; // haqiqiy RabbitMQ'siz test qilish uchun

    private String baseUrl() {
        return "http://localhost:" + port + "/api/v1/auth";
    }

    @Test
    void registerThenLoginThenRefresh_shouldSucceed() {
        String email = "student" + System.nanoTime() + "@example.com";
        RegisterRequest registerRequest = new RegisterRequest(email, "SuperSecret123");

        ResponseEntity<AuthResponse> registerResponse =
                restTemplate.postForEntity(baseUrl() + "/register", registerRequest, AuthResponse.class);

        assertThat(registerResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(registerResponse.getBody()).isNotNull();
        assertThat(registerResponse.getBody().accessToken()).isNotBlank();
        assertThat(registerResponse.getBody().refreshToken()).isNotBlank();

        LoginRequest loginRequest = new LoginRequest(email, "SuperSecret123");
        ResponseEntity<AuthResponse> loginResponse =
                restTemplate.postForEntity(baseUrl() + "/login", loginRequest, AuthResponse.class);
        assertThat(loginResponse.getStatusCode()).isEqualTo(HttpStatus.OK);

        String firstRefreshToken = loginResponse.getBody().refreshToken();
        ResponseEntity<AuthResponse> refreshResponse =
                restTemplate.postForEntity(baseUrl() + "/refresh", new RefreshRequest(firstRefreshToken), AuthResponse.class);
        assertThat(refreshResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(refreshResponse.getBody().refreshToken()).isNotEqualTo(firstRefreshToken);

        // Refresh token rotation: eski token endi ishlamasligi kerak
        ResponseEntity<String> reuseResponse =
                restTemplate.postForEntity(baseUrl() + "/refresh", new RefreshRequest(firstRefreshToken), String.class);
        assertThat(reuseResponse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void login_withWrongPassword_shouldReturn401() {
        String email = "wrongpass" + System.nanoTime() + "@example.com";
        restTemplate.postForEntity(baseUrl() + "/register", new RegisterRequest(email, "CorrectPass1"), AuthResponse.class);

        ResponseEntity<String> response = restTemplate.postForEntity(
                baseUrl() + "/login", new LoginRequest(email, "WrongPass1"), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void register_withDuplicateEmail_shouldReturn409() {
        String email = "dup" + System.nanoTime() + "@example.com";
        restTemplate.postForEntity(baseUrl() + "/register", new RegisterRequest(email, "Password123"), AuthResponse.class);

        ResponseEntity<String> response = restTemplate.postForEntity(
                baseUrl() + "/register", new RegisterRequest(email, "Password123"), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
}
