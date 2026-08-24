package uz.ewallet.wallet.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.ewallet.wallet.entity.Wallet;

import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet, Long> {

    /** Lock'siz o'qish — balansni ko'rsatish uchun (GET /wallets/my). */
    Optional<Wallet> findByUserId(Long userId);

    boolean existsByUserId(Long userId);

    /**
     * Topup va transfer paytida ishlatiladi: qatorni SELECT ... FOR UPDATE bilan qulflaydi,
     * shu orqali bitta hamyonga bir vaqtda kelgan parallel so'rovlar navbat bilan ishlaydi
     * va balans buzilmaydi (race condition oldini oladi).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Wallet w where w.userId = :userId")
    Optional<Wallet> findByUserIdForUpdate(@Param("userId") Long userId);
}
