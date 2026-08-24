package uz.ewallet.auth.repository;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import uz.ewallet.auth.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByToken(String token);
    void deleteByUserId(Long userId);
    @Modifying
    @Query("""
       update RefreshToken r
       set r.revoked = true
       where r.userId = :userId
         and r.revoked = false
       """)
    int revokeAllByUserId(Long userId);
}
