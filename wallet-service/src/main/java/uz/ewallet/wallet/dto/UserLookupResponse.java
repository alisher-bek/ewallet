package uz.ewallet.wallet.dto;

/** auth-service'ning GET /api/v1/users/lookup?email=... javobi (ichki servislararo chaqiruv uchun). */
public record UserLookupResponse(
        Long id,
        String email
) {
}
