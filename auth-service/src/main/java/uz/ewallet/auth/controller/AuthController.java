package uz.ewallet.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import uz.ewallet.auth.dto.AuthResponse;
import uz.ewallet.auth.dto.LoginRequest;
import uz.ewallet.auth.dto.RefreshRequest;
import uz.ewallet.auth.dto.RegisterRequest;
import uz.ewallet.auth.service.AuthService;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Ro'yxatdan o'tish, login, token yangilash")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Ro'yxatdan o'tish (email + parol)")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Login -> access token (JWT, 15 daq) + refresh token")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Access tokenni yangilash")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ResponseEntity.ok(authService.refresh(request.refreshToken()));
    }
}
