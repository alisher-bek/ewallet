package uz.ewallet.wallet.dto;

import jakarta.validation.constraints.Positive;

public record TopupRequest(
        @Positive(message = "Summa musbat bo'lishi kerak") long amount
) {
}
