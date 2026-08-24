package uz.ewallet.auth.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(
        @Email(message = "Email formati noto'g'ri")
        @NotBlank(message = "Email bo'sh bo'lishi mumkin emas")
        String email,

        @NotBlank(message = "Parol bo'sh bo'lishi mumkin emas")
        @Size(min = 6, message = "Parol kamida 6 belgidan iborat bo'lsin")
        String password
) {}
