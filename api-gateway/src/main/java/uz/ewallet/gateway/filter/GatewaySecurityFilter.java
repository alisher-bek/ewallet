package uz.ewallet.gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * API Gateway — tizimning YAGONA KIRISH NUQTASI (single entry point).
 *
 * React UI va tashqi dunyo faqat shu servis (:8080) orqali auth-service,
 * wallet-service va notification-service'ga murojaat qiladi. Boshqa hech qanday
 * yo'l orqali (masalan servisga to'g'ridan-to'g'ri) kirish nazarda tutilmagan —
 * productionda boshqa servislarning portlari tashqariga umuman ochilmasligi kerak,
 * faqat shu gateway'ning porti (8080) ochiq bo'ladi.
 *
 * Bitta filterda ikkita vazifa:
 *  1) Correlation-Id — har bir so'rovga generatsiya qilinib, downstream'ga uzatiladi
 *     (talab: "so'rovlar bo'ylab correlation ID, gateway'da generatsiya qilinib,
 *     downstream'ga uzatiladi").
 *  2) JWT tekshiruvi — ochiq yo'llardan (register/login/refresh) boshqa HAR BIR so'rovda
 *     "Authorization: Bearer <token>" borligi va yaroqliligi tekshiriladi. Muvaffaqiyatli
 *     bo'lsa, foydalanuvchi ID'si "X-User-Id" header orqali downstream servislarga
 *     uzatiladi — downstream servislar JWT'ni o'zi qayta tekshirmaydi, faqat shu
 *     header'ga ishonadi. Demak, JWT sirini biladigan yagona joy — shu gateway.
 */
@Component
public class GatewaySecurityFilter implements GlobalFilter, Ordered {

    private static final String CORRELATION_ID_HEADER = "X-Correlation-Id";
    private static final String USER_ID_HEADER = "X-User-Id";

    private final SecretKey signingKey;
    private final List<String> openPaths;

    public GatewaySecurityFilter(@Value("${app.jwt.secret}") String secret,
                                 @Value("${app.jwt.open-paths}") String openPathsCsv) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.openPaths = Arrays.asList(openPathsCsv.split(","));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String correlationId = exchange.getRequest()
                .getHeaders()
                .getFirst(CORRELATION_ID_HEADER);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        ServerHttpRequest.Builder requestBuilder = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove(USER_ID_HEADER);
                    headers.remove(CORRELATION_ID_HEADER);
                })
                .header(CORRELATION_ID_HEADER, correlationId);

        exchange.getResponse().getHeaders()
                .add(CORRELATION_ID_HEADER, correlationId);

        String path = exchange.getRequest().getURI().getPath();

        if (openPaths.stream().anyMatch(path::equals)) {
            return chain.filter(
                    exchange.mutate()
                            .request(requestBuilder.build())
                            .build()
            );
        }

        String authHeader = exchange
                .getRequest()
                .getHeaders()
                .getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return unauthorized(exchange, "Authorization header (Bearer token) talab qilinadi");
        }

        String token = authHeader.substring("Bearer ".length());
        String userId;
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(signingKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            userId = claims.getSubject();
        } catch (JwtException | IllegalArgumentException ex) {
            return unauthorized(exchange, "Token yaroqsiz yoki muddati tugagan");
        }

        requestBuilder.header(USER_ID_HEADER, userId);
        return chain.filter(exchange.mutate().request(requestBuilder.build()).build());
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().add(HttpHeaders.CONTENT_TYPE, "application/json");
        String body = String.format("{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"%s\"}", message);
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return 0;
    }
}