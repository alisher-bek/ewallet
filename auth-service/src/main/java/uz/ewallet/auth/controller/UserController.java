package uz.ewallet.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uz.ewallet.auth.dto.UserResponse;
import uz.ewallet.auth.entity.User;
import uz.ewallet.auth.exception.UserNotFoundException;
import uz.ewallet.auth.repository.UserRepository;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "Joriy foydalanuvchi ma'lumoti")
public class UserController {

    private final UserRepository userRepository;

    /**
     * Foydalanuvchi ID'si api-gateway tomonidan JWT'dan olib, X-User-Id header orqali
     * uzatiladi (gateway JWT'ni tekshiradi, downstream servislar qayta parse qilmaydi —
     * bu yondashuv har bir servisda JWT sirini takror saqlash zaruriyatini yo'qotadi).
     */
    @GetMapping("/me")
    @Operation(summary = "Joriy foydalanuvchi ma'lumoti")
    public UserResponse me(@RequestHeader("X-User-Id") Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        return new UserResponse(user.getId(), user.getEmail(), user.getCreatedAt());
    }
}
