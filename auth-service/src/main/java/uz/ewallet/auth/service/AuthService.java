package uz.ewallet.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.ewallet.auth.config.RabbitMQConfig;
import uz.ewallet.auth.dto.AuthResponse;
import uz.ewallet.auth.dto.LoginRequest;
import uz.ewallet.auth.dto.RegisterRequest;
import uz.ewallet.auth.entity.RefreshToken;
import uz.ewallet.auth.entity.User;
import uz.ewallet.auth.event.UserRegisteredEvent;
import uz.ewallet.auth.exception.EmailAlreadyExistsException;
import uz.ewallet.auth.exception.InvalidCredentialsException;
import uz.ewallet.auth.exception.InvalidRefreshTokenException;
import uz.ewallet.auth.repository.RefreshTokenRepository;
import uz.ewallet.auth.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ApplicationEventPublisher eventPublisher;
    private final RefreshTokenSecurityService refreshTokenSecurityService;

    @Value("${app.rabbitmq.user-events-exchange}")
    private String userEventsExchange;

    @Value("${app.jwt.refresh-token-ttl-ms}")
    private long refreshTokenTtlMs;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Transactional
    public AuthResponse register(RegisterRequest request) {

            if (userRepository.existsByEmail(request.email())) {
                throw new EmailAlreadyExistsException(request.email());
            }

            User user = User.builder()
                    .email(request.email())
                    .passwordHash(passwordEncoder.encode(request.password()))
                    .build();

            user = userRepository.save(user);

            eventPublisher.publishEvent(
                    UserRegisteredEvent.of(user.getId(), user.getEmail())
            );

            return issueTokens(user);
        }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        return issueTokens(user);
    }

    @Transactional
    public AuthResponse refresh(String rawRefreshToken) {
        RefreshToken stored = refreshTokenRepository.findByToken(rawRefreshToken)
                .orElseThrow(() -> new InvalidRefreshTokenException("Refresh token topilmadi"));

        if (stored.isRevoked()) {

            refreshTokenSecurityService.revokeAll(stored.getUserId());

            throw new InvalidRefreshTokenException(
                    "Refresh token bekor qilingan. Barcha faol sessiyalar tugatildi."
            );
        }

        if (stored.isExpired()) {
            throw new InvalidRefreshTokenException("Refresh token muddati tugagan");
        }

        User user = userRepository.findById(stored.getUserId())
                .orElseThrow(() -> new InvalidRefreshTokenException("Foydalanuvchi topilmadi"));

        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        return issueTokens(user);
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail());

        String rawRefreshToken = generateSecureRandomToken();
        RefreshToken refreshToken = RefreshToken.builder()
                .userId(user.getId())
                .token(rawRefreshToken)
                .expiresAt(LocalDateTime.now().plusNanos(refreshTokenTtlMs * 1_000_000L))
                .revoked(false)
                .build();
        refreshTokenRepository.save(refreshToken);

        return new AuthResponse(accessToken, rawRefreshToken, jwtService.getAccessTokenTtlMs());
    }

    private String generateSecureRandomToken() {
        byte[] bytes = new byte[64];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
