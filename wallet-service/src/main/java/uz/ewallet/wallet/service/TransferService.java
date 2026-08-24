package uz.ewallet.wallet.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import uz.ewallet.wallet.dto.TransferRequest;
import uz.ewallet.wallet.dto.TransferResponse;
import uz.ewallet.wallet.exception.MissingIdempotencyKeyException;

@Service
@RequiredArgsConstructor
public class TransferService {

    private static final String TRANSFER_ENDPOINT = "POST /transfers";

    private final WalletLedgerService walletLedgerService;
    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    public TransferResponse transfer(Long fromUserId, TransferRequest request, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new MissingIdempotencyKeyException();
        }

        var cached = idempotencyService.reserve(idempotencyKey, TRANSFER_ENDPOINT, fromUserId, request);
        if (cached.isPresent()) {
            return readJson(cached.get().body());
        }

        var result = walletLedgerService.transfer(fromUserId, request.toEmail(), request.amount());
        TransferResponse response = new TransferResponse(
                result.fromWalletId(), result.toWalletId(), result.amount(), result.fromBalanceAfter());

        idempotencyService.complete(idempotencyKey, 200, response);
        return response;
    }

    private TransferResponse readJson(String json) {
        try {
            return objectMapper.readValue(json, TransferResponse.class);
        } catch (Exception e) {
            throw new IllegalStateException("Keshlangan javobni o'qib bo'lmadi", e);
        }
    }
}
