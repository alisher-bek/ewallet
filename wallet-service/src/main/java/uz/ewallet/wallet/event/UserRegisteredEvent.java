package uz.ewallet.wallet.event;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * auth-service'dagi uz.ewallet.auth.event.UserRegisteredEvent bilan bir xil shaklda (JSON orqali
 * moslashadi). Umumiy (shared) modul ataylab ishlatilmadi — mikroservislar bir-biridan mustaqil
 * bo'lishi uchun har biri o'z kontraktiga ega (trade-off: bir oz kod takrorlanishi, README'da izohlangan).
 */
public record UserRegisteredEvent(
        UUID eventId,
        Long userId,
        String email,
        Instant occurredAt
) implements Serializable {
}
