package uz.ewallet.wallet.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import uz.ewallet.wallet.dto.TopupRequest;
import uz.ewallet.wallet.dto.TransactionResponse;
import uz.ewallet.wallet.dto.WalletResponse;
import uz.ewallet.wallet.service.WalletService;

@RestController
@RequestMapping("/api/v1/wallets")
@RequiredArgsConstructor
@Tag(name = "Wallet", description = "Hamyon, top-up, tranzaksiya tarixi")
public class WalletController {

    private final WalletService walletService;

    @GetMapping("my")
    @Operation(summary = "O'z hamyoni va balansi")
    public WalletResponse myWallet(@RequestHeader("X-User-Id") Long userId) {
        return walletService.getMyWallet(userId);
    }

    @PostMapping("my/topup")
    @Operation(summary = "Hamyonni to'ldirish (Idempotency-Key header majburiy)")
    public ResponseEntity<WalletResponse> topup(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody TopupRequest request) {
        return ResponseEntity.ok(walletService.topup(userId, request, idempotencyKey));
    }

    @GetMapping("my/transactions")
    @Operation(summary = "Tarix (pagination + filtr)")
    public Page<TransactionResponse> myTransactions(
            @RequestHeader("X-User-Id") Long userId,
            @Parameter(hidden = true) @PageableDefault(size = 10) Pageable pageable) {
        return walletService.getMyTransactions(userId, pageable);
    }
}
