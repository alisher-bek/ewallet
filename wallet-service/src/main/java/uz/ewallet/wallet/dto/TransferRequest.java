package uz.ewallet.wallet.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record TransferRequest(
        @NotBlank @Email String toEmail,
        @Positive(message = "Summa musbat bo'lishi kerak") long amount
) {
}
