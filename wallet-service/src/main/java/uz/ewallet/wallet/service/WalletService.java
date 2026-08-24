package uz.ewallet.wallet.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.ewallet.wallet.dto.TopupRequest;
import uz.ewallet.wallet.dto.TransactionResponse;
import uz.ewallet.wallet.dto.WalletResponse;
import uz.ewallet.wallet.entity.Wallet;
import uz.ewallet.wallet.entity.WalletTransaction;
import uz.ewallet.wallet.exception.MissingIdempotencyKeyException;
import uz.ewallet.wallet.exception.WalletNotFoundException;
import uz.ewallet.wallet.repository.WalletRepository;
import uz.ewallet.wallet.repository.WalletTransactionRepository;

@Service
@RequiredArgsConstructor
public class WalletService {

    private static final String TOPUP_ENDPOINT = "POST /wallets/my/topup";

    private final WalletRepository walletRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final WalletLedgerService walletLedgerService;
    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public WalletResponse getMyWallet(Long userId) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new WalletNotFoundException(userId));
        return toResponse(wallet);
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> getMyTransactions(Long userId, Pageable pageable) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new WalletNotFoundException(userId));
        return walletTransactionRepository.findByWalletIdOrderByCreatedAtDesc(wallet.getId(), pageable)
                .map(this::toTransactionResponse);
    }

    /**
     * Idempotency-Key tekshiruvi (reserve) alohida REQUIRES_NEW tranzaksiyada, haqiqiy pul
     * operatsiyasi esa WalletLedgerService'da (o'z @Transactional chegarasi bilan) bajariladi.
     * Shu bilan idempotency yozuvi hech qachon "yarim tugallangan" tranzaksiya bilan bog'lanib qolmaydi.
     */
    public WalletResponse topup(Long userId, TopupRequest request, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new MissingIdempotencyKeyException();
        }

        var cached = idempotencyService.reserve(idempotencyKey, TOPUP_ENDPOINT, userId, request);
        if (cached.isPresent()) {
            return readJson(cached.get().body(), WalletResponse.class);
        }

        WalletResponse response = walletLedgerService.topup(userId, request.amount());
        idempotencyService.complete(idempotencyKey, 200, response);
        return response;
    }

    private WalletResponse toResponse(Wallet wallet) {
        return new WalletResponse(wallet.getId(), wallet.getUserId(), wallet.getBalance());
    }

    private TransactionResponse toTransactionResponse(WalletTransaction tx) {
        return new TransactionResponse(tx.getId(), tx.getType(), tx.getAmount(), tx.getBalanceAfter(),
                tx.getRelatedWalletId(), tx.getDescription(), tx.getCreatedAt());
    }

    private <T> T readJson(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (Exception e) {
            throw new IllegalStateException("Keshlangan javobni o'qib bo'lmadi", e);
        }
    }
}
