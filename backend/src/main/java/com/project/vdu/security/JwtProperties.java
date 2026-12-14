package com.project.vdu.security;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Base64;

@ConfigurationProperties(prefix = "app.security.jwt")
public class JwtProperties {

	private String secret;
	private Duration expiration = Duration.ofHours(1);
	private byte[] signingKey;

	@PostConstruct
	void validate() {
		if (expiration == null || expiration.isZero() || expiration.isNegative()) {
			throw new IllegalStateException("JWT expiration must be a positive duration");
		}
		getSigningKey();
	}

	public void setSecret(String secret) {
		this.secret = secret;
	}

	public void setExpiration(Duration expiration) {
		this.expiration = expiration;
	}

	public Duration getExpiration() {
		return expiration;
	}

	public byte[] getSigningKey() {
		if (signingKey == null) {
			if (secret == null || secret.isBlank()) {
				throw new IllegalStateException("JWT secret is required; set JWT_SECRET to a Base64-encoded key");
			}
			try {
				signingKey = Base64.getDecoder().decode(secret);
			}
			catch (IllegalArgumentException exception) {
				throw new IllegalStateException("JWT secret must be valid Base64 encoding", exception);
			}
			if (signingKey.length < 32) {
				throw new IllegalStateException("Decoded JWT secret must contain at least 32 bytes");
			}
		}
		return signingKey.clone();
	}
}
