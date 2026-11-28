package com.soa;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "eureka.client.enabled=false")
class GatewayserviceApplicationTests {

    private static final String TEST_SIGNING_KEY = UUID.randomUUID().toString() + UUID.randomUUID();
    private static final String TEST_USER = "test-admin";
    private static final String TEST_CREDENTIAL = "test-" + UUID.randomUUID();

    @DynamicPropertySource
    static void configureTestProperties(DynamicPropertyRegistry registry) {
        registry.add("JWT_SECRET", () -> TEST_SIGNING_KEY);
        registry.add("JWT_DEMO_USERNAME", () -> TEST_USER);
        registry.add("JWT_DEMO_PASSWORD", () -> TEST_CREDENTIAL);
    }

    @LocalServerPort
    private int port;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private RouteLocator routeLocator;

    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        this.webTestClient = WebTestClient
                .bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @Test
    void contextLoadsAndRoutesAreConfigured() {
        var routeIds = routeLocator.getRoutes()
                .map(route -> route.getId())
                .collectList()
                .block();

        assertNotNull(routeIds);
        assertTrue(routeIds.contains("slotservice"));
        assertTrue(routeIds.contains("bookingservice"));
        assertTrue(routeIds.contains("paymentservice"));
    }

    @Test
    void login_validCredentials_returnsJwtToken() {
        webTestClient.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("username", TEST_USER, "password", TEST_CREDENTIAL))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.token").isNotEmpty()
                .jsonPath("$.tokenType").isEqualTo("Bearer")
                .jsonPath("$.expiresIn").isEqualTo(3600);
    }

    @Test
    void login_invalidCredentials_returnsUnauthorized() {
        webTestClient.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("username", TEST_USER, "password", "invalid-attempt"))
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void protectedEndpoint_missingToken_returnsUnauthorized() {
        webTestClient.get()
                .uri("/api/slots")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void protectedEndpoint_fakeToken_returnsUnauthorized() {
        webTestClient.get()
                .uri("/api/slots")
                .header("Authorization", "Bearer fake.invalid.token")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void protectedEndpoint_expiredToken_returnsUnauthorized() {
        Instant past = Instant.now().minusSeconds(600);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("smart-parking")
                .issuedAt(past.minusSeconds(3600))
                .expiresAt(past)
                .subject("admin")
                .build();
        String expiredToken = jwtEncoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        webTestClient.get()
                .uri("/api/slots")
                .header("Authorization", "Bearer " + expiredToken)
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void protectedEndpoint_validToken_passesAuthentication() {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("smart-parking")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .subject("admin")
                .build();
        String validToken = jwtEncoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        webTestClient.get()
                .uri("/api/slots")
                .header("Authorization", "Bearer " + validToken)
                .exchange()
                .expectStatus().value(status -> assertNotEquals(HttpStatus.UNAUTHORIZED.value(), status));
    }

    @Test
    void optionsPreflight_isPermittedWithoutToken() {
        webTestClient.options()
                .uri("/api/slots")
                .exchange()
                .expectStatus().value(status -> assertNotEquals(HttpStatus.UNAUTHORIZED.value(), status));
    }

    @Test
    void login_missingFields_returnsBadRequest() {
        webTestClient.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("username", "", "password", ""))
                .exchange()
                .expectStatus().isBadRequest();
    }
}
