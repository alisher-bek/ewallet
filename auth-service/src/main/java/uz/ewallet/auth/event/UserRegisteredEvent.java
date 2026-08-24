package uz.ewallet.auth.event;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * auth-service ro'yxatdan o'tish tugagach shu eventni RabbitMQ'ga chiqaradi.
 * wallet-service buni tinglab, foydalanuvchi uchun hamyon (0 balans) ochadi.
 *
 * Nega asinxron (event) usul tanlandi, sinxron chaqiruv emas:
 *  - auth-service wallet-service ishlab turishiga bog'liq bo'lib qolmaydi
 *    (wallet-service vaqtincha o'chgan bo'lsa ham ro'yxatdan o'tish muvaffaqiyatli tugaydi).
 *  - Trade-off: wallet bir zumda emas, ozgina kechikib yaratiladi (eventual consistency).
 *    wallet-service consumer eventId bo'yicha idempotent ishlaydi (bir xil userId uchun
 *    hamyon allaqachon bo'lsa, qayta yaratmaydi) — at-least-once delivery bilan mos.
 */
public record UserRegisteredEvent(
        UUID eventId,
        Long userId,
        String email,
        Instant occurredAt
) implements Serializable {

    public static UserRegisteredEvent of(Long userId, String email) {
        return new UserRegisteredEvent(UUID.randomUUID(), userId, email, Instant.now());
    }
}
