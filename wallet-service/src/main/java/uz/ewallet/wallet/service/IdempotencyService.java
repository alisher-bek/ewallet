package uz.ewallet.wallet.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import uz.ewallet.wallet.entity.IdempotencyKeyRecord;
import uz.ewallet.wallet.exception.IdempotencyConflictException;
import uz.ewallet.wallet.repository.IdempotencyKeyRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Idempotency-Key boshqaruvi (talab: "kalit bir xil, body boshqa — 409").
 *
 * Ish jarayoni (WalletService/TransferService'da ishlatiladi):
 *  1) reserve(...)  — kalitni REQUIRES_NEW alohida tranzaksiyada "band qilib qo'yadi".
 *     - Agar kalit umuman yangi bo'lsa -> Optional.empty() qaytadi, chaqiruvchi
 *       asosiy biznes-logikani bajarishi kerak.
 *     - Agar kalit bor va so'rov tanasi bir xil bo'lsa -> avvalgi javob qaytariladi (keshdan).
 *     - Agar kalit bor, lekin so'rov tanasi boshqacha bo'lsa -> IdempotencyConflictException (409).
 *  2) complete(...) — biznes-logika tugagach, natija shu yozuvga yoziladi.
 *
 * DB'dagi UNIQUE(idempotency_key) constraint parallel so'rovlarda ham (masalan bitta kalit bilan
 * bir vaqtda ikkita so'rov kelsa) faqat bittasiga "band qilish" huquqini beradi.
 */
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final ObjectMapper objectMapper;

    public record CachedResponse(int status, String body) {
    }

    @Transactional
    public Optional<CachedResponse> reserve(
            String idempotencyKey,
            String endpoint,
            Long userId,
            Object requestPayload
    ) {
        String requestHash = hash(requestPayload);

        Optional<IdempotencyKeyRecord> existing =
                idempotencyKeyRepository.findByIdempotencyKey(idempotencyKey);

        if (existing.isPresent()) {
            return handleExisting(existing.get(), requestHash);
        }

        try {
            IdempotencyKeyRecord record = IdempotencyKeyRecord.builder()
                    .idempotencyKey(idempotencyKey)
                    .endpoint(endpoint)
                    .userId(userId)
                    .requestHash(requestHash)
                    .build();

            idempotencyKeyRepository.save(record);

            return Optional.empty();

        } catch (DataIntegrityViolationException e) {
            /*
             * Parallel request race:
             * boshqa transaction shu keyni bizdan oldin INSERT qilgan.
             *
             * Shu transaction endi PostgreSQL'da aborted.
             * Shuning uchun bu yerda SELECT qilish mumkin EMAS.
             */
            throw new IdempotencyConflictException(
                    "So'rov ayni vaqtda boshqa transaction tomonidan qayta ishlanmoqda"
            );
        }
    }

    private Optional<CachedResponse> handleExisting(
            IdempotencyKeyRecord existing,
            String requestHash
    ) {
        if (!existing.getRequestHash().equals(requestHash)) {
            throw new IdempotencyConflictException(
                    "Idempotency-Key '" +
                            existing.getIdempotencyKey() +
                            "' allaqachon boshqa so'rov tanasi bilan ishlatilgan"
            );
        }

        if (!existing.isCompleted()) {
            throw new IdempotencyConflictException(
                    "So'rov hozircha qayta ishlanmoqda, birozdan so'ng qayta urinib ko'ring"
            );
        }

        return Optional.of(
                new CachedResponse(
                        existing.getResponseStatus(),
                        existing.getResponseBody()
                )
        );
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void complete(String idempotencyKey, int status, Object responseBody) {
        IdempotencyKeyRecord record = idempotencyKeyRepository.findByIdempotencyKey(idempotencyKey)
                .orElseThrow(() -> new IllegalStateException("Idempotency yozuvi topilmadi: " + idempotencyKey));
        record.setResponseStatus(status);
        record.setResponseBody(writeJson(responseBody));
        idempotencyKeyRepository.save(record);
    }

    private String hash(Object payload) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(writeJson(payload).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 mavjud emas", e);
        }
    }

    private String writeJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            throw new IllegalStateException("JSON serializatsiya xatosi", e);
        }
    }
}
