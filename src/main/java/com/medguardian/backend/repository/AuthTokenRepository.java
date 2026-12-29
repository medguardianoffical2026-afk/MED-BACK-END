package com.medguardian.backend.repository;

import com.medguardian.backend.entity.AuthToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AuthTokenRepository extends JpaRepository<AuthToken, Long> {

	Optional<AuthToken> findByToken(String token);

	@Query("SELECT t FROM AuthToken t JOIN FETCH t.user WHERE t.token = :token")
	Optional<AuthToken> findByTokenWithUser(@Param("token") String token);
}
