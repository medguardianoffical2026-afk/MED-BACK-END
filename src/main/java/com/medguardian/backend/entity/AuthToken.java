package com.medguardian.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Duration;
import java.time.Instant;

@Entity
@Table(
		name = "auth_tokens",
		uniqueConstraints = {
				@UniqueConstraint(name = "uk_auth_tokens_token", columnNames = "token")
		},
		indexes = {
				@Index(name = "idx_auth_tokens_user_id", columnList = "user_id")
		}
)
public class AuthToken {

	public static final Duration DEFAULT_TTL = Duration.ofHours(14);

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "token", nullable = false, unique = true, length = 128)
	private String token;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_auth_tokens_user"))
	private User user;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	@Column(name = "revoked", nullable = false)
	private boolean revoked = false;

	protected AuthToken() {
		// Required by JPA
	}

	public AuthToken(String token, User user, Instant createdAt, Instant expiresAt) {
		this.token = token;
		this.user = user;
		this.createdAt = createdAt;
		this.expiresAt = expiresAt;
		this.revoked = false;
	}

	@PrePersist
	void onCreate() {
		if (this.createdAt == null) {
			this.createdAt = Instant.now();
		}
		if (this.expiresAt == null) {
			this.expiresAt = this.createdAt.plus(DEFAULT_TTL);
		}
	}

	public boolean isExpired(Instant now) {
		return !now.isBefore(this.expiresAt);
	}

	public boolean isActive(Instant now) {
		return !this.revoked && now.isBefore(this.expiresAt);
	}

	public Long getId() {
		return id;
	}

	public String getToken() {
		return token;
	}

	public User getUser() {
		return user;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}

	public boolean isRevoked() {
		return revoked;
	}

	public void setRevoked(boolean revoked) {
		this.revoked = revoked;
	}
}
