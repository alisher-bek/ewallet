package uz.ewallet.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import uz.ewallet.auth.dto.UserLookupResponse;
import uz.ewallet.auth.entity.User;
import uz.ewallet.auth.repository.UserRepository;

/**
 * Servislararo (ichki) chaqiruv uchun endpoint — gateway ortidan emas, to'g'ridan-to'g'ri
 * wallet-service tomonidan chaqiriladi (email bo'yicha transfer qilishda qabul qiluvchining
 * userId'sini topish uchun). Gateway'da bu yo'l ochilmaydi, faqat docker tarmog'i ichida
 * xizmatlar bir-birini nomi bilan chaqira oladi.
 *
 * Trade-off: bu servislararo sinxron HTTP chaqiruvi, chunki email->userId moslashuvi faqat
 * auth-service bazasida bor va uni boshqa servis bazasidan to'g'ridan-to'g'ri o'qish taqiqlangan.
 */
@RestController
@RequestMapping("/api/v1/internal/users")
@RequiredArgsConstructor
@Tag(name = "Internal", description = "Faqat servislararo ichki chaqiruvlar uchun")
public class InternalUserController {

    private final UserRepository userRepository;

    @GetMapping("/lookup")
    @Operation(summary = "Email bo'yicha foydalanuvchini topish (ichki)")
    public ResponseEntity<UserLookupResponse> lookup(@RequestParam("email") String email) {
        return userRepository.findByEmail(email)
                .map(u -> ResponseEntity.ok(new UserLookupResponse(u.getId(), u.getEmail())))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
