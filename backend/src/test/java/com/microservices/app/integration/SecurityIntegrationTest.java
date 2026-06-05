package com.microservices.app.integration;

import com.microservices.app.repositories.UserRepository;
import com.microservices.app.security.request.LoginRequest;
import com.microservices.app.security.request.SignupRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.profiles.active=test",
                "server.ssl.enabled=false",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "spring.jpa.show-sql=false"
        }
)
@Testcontainers
@DisplayName("Security Integration Tests with Testcontainers")
class SecurityIntegrationTest {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>(DockerImageName.parse("mysql:8.0"))
            .withDatabaseName("security_integration_tests")
            .withUsername("test")
            .withPassword("test");

    @Container
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379);

    @LocalServerPort
    private int port;

    private final RestTemplate restTemplate = new RestTemplate();
    private final AtomicInteger requestCounter = new AtomicInteger();

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private com.microservices.app.repositories.PatientRepository patientRepository;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @DynamicPropertySource
    static void containerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.datasource.driver-class-name", MYSQL::getDriverClassName);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
    }

    @BeforeEach
    void cleanUsers() {
        patientRepository.deleteAll();
        userRepository.deleteAll();
        redisTemplate.getConnectionFactory().getConnection().serverCommands().flushAll();
    }

    @Test
    void signupPersistsUserWithDefaultUserRole() {
        ResponseEntity<Map> response = post("/api/auth/public/signup", signupRequest("alice", "alice@example.com"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("message", "User registered successfully!");
        assertThat(userRepository.findUserByUserName("alice")).isPresent()
                .get()
                .extracting(user -> user.getRole().getRoleName().name())
                .isEqualTo("ROLE_USER");
    }

    @Test
    void signinReturnsAccessTokenAndRefreshCookieAfterSignup() {
        post("/api/auth/public/signup", signupRequest("bob", "bob@example.com"));

        ResponseEntity<Map> response = post("/api/auth/public/signin", loginRequest("bob"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("username", "bob");
        assertThat(response.getBody()).containsKey("jwtToken");
        assertThat(response.getHeaders().getFirst(HttpHeaders.SET_COOKIE))
                .contains("refreshToken=")
                .contains("HttpOnly");
    }

    @Test
    void signinRejectsInvalidCredentials() {
        post("/api/auth/public/signup", signupRequest("charlie", "charlie@example.com"));
        LoginRequest request = loginRequest("charlie");
        request.setPassword("WrongPassword1@");

        assertThatThrownBy(() -> post("/api/auth/public/signin", request))
                .isInstanceOf(HttpClientErrorException.Unauthorized.class)
                .hasMessageContaining("401");
    }

    @Test
    void refreshRejectsMissingRefreshTokenCookie() {
        CsrfToken csrfToken = csrfToken();

        assertThatThrownBy(() -> post("/api/auth/public/refresh", Map.of(), csrfToken.headers()))
                .isInstanceOf(HttpClientErrorException.Unauthorized.class);
    }

    private ResponseEntity<Map> post(String path, Object body) {
        return post(path, body, new HttpHeaders());
    }

    private ResponseEntity<Map> post(String path, Object body, HttpHeaders extraHeaders) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.add("X-Forwarded-For", "127.0.0." + requestCounter.incrementAndGet());
        headers.addAll(extraHeaders);
        return restTemplate.postForEntity(baseUrl() + path, new HttpEntity<>(body, headers), Map.class);
    }

    private CsrfToken csrfToken() {
        HttpHeaders headers = new HttpHeaders();
        headers.add("X-Forwarded-For", "127.0.0." + requestCounter.incrementAndGet());

        ResponseEntity<Map<String, String>> response = restTemplate.exchange(
                baseUrl() + "/api/csrf-token",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                new ParameterizedTypeReference<>() {}
        );

        String cookie = response.getHeaders().getFirst(HttpHeaders.SET_COOKIE);
        assertThat(cookie).isNotBlank();
        assertThat(response.getBody()).containsKeys("token", "headerName");

        return new CsrfToken(
                response.getBody().get("headerName"),
                response.getBody().get("token"),
                cookie.split(";", 2)[0]
        );
    }

    private SignupRequest signupRequest(String username, String email) {
        SignupRequest request = new SignupRequest();
        request.setUsername(username);
        request.setEmail(email);
        request.setPassword("Password1@");
        request.setRole(Set.of("user"));
        return request;
    }

    private LoginRequest loginRequest(String username) {
        LoginRequest request = new LoginRequest();
        request.setUsername(username);
        request.setPassword("Password1@");
        return request;
    }

    private String baseUrl() {
        return "http://localhost:" + port;
    }

    private record CsrfToken(String headerName, String token, String cookie) {
        private HttpHeaders headers() {
            HttpHeaders headers = new HttpHeaders();
            headers.add(headerName, token);
            headers.add(HttpHeaders.COOKIE, cookie);
            return headers;
        }
    }
}
