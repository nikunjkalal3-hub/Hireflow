package com.hireflow.repository;
import com.hireflow.entity.RefreshToken;
import com.hireflow.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken,Long>{


    Optional<RefreshToken> findByTokenHash(String tokenHash);

    void deleteAllByUser(User user);
    @Modifying
    @Query("""
       UPDATE RefreshToken rt
       SET rt.revoked = true
       WHERE rt.user.id = :userId
       AND rt.revoked = false
       """)
    int revokeAllActiveTokensByUserId(@Param("userId") Long userId);


}
