package uz.ewallet.wallet.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.ewallet.wallet.entity.IdempotencyKeyRecord;

import java.util.Optional;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKeyRecord, Long> {
    Optional<IdempotencyKeyRecord> findByIdempotencyKey(String idempotencyKey);
}
