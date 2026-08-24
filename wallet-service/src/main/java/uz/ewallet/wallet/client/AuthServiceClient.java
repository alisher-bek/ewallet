package uz.ewallet.wallet.client;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import uz.ewallet.wallet.dto.UserLookupResponse;
import uz.ewallet.wallet.exception.RecipientNotFoundException;

import java.util.Optional;

/**
 * wallet-service'dan auth-service'ga ICHKI sinxron HTTP chaqiruv (RestClient).
 * Faqat email -> userId moslashuvi uchun ishlatiladi (transfer paytida qabul qiluvchini topish).
 *
 * Nega sinxron: email->userId moslashuvi transfer so'rovi davomida DARHOL kerak — foydalanuvchi
 * "mablag' yetarli emas" kabi natijani shu zumda kutmoqda, shuning uchun asinxron (event) usul
 * mos emas. Trade-off: transfer paytida auth-service vaqtincha ishlamasa, transfer ham amalga
 * oshmaydi (503/xatolik) — bu ataylab qabul qilingan chegara, chunki email->userId ma'lumoti
 * faqat auth-service bazasida bor.
 */
@Component
@RequiredArgsConstructor
public class AuthServiceClient {

    private final RestClient authServiceRestClient;

    public Long resolveUserIdByEmail(String email) {
        try {
            UserLookupResponse response = authServiceRestClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/api/v1/internal/users/lookup")
                            .queryParam("email", email).build())
                    .retrieve()
                    .body(UserLookupResponse.class);
            return Optional.ofNullable(response)
                    .map(UserLookupResponse::id)
                    .orElseThrow(() -> new RecipientNotFoundException(email));
        } catch (HttpClientErrorException.NotFound ex) {
            throw new RecipientNotFoundException(email);
        }
    }
}
