package com.campuscarry.auth.service;

import com.campuscarry.auth.entity.RefreshToken;
import com.campuscarry.auth.repository.RefreshTokenRepository;
import com.campuscarry.auth.security.JwtTokenProvider;
import com.campuscarry.common.exception.UnauthorizedException;
import com.campuscarry.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

/**
 * Persists only the SHA-256 hash of each refresh token's {@code jti} claim
 * (never the raw token) so that a leaked database cannot be used to forge
 * sessions, while still allowing revocation and rotation-chain tracking.
 */
@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtTokenProvider jwtTokenProvider;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository, JwtTokenProvider jwtTokenProvider) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional
    public JwtTokenProvider.GeneratedRefreshToken issue(User user) {
        JwtTokenProvider.GeneratedRefreshToken generated = jwtTokenProvider.generateRefreshToken(user.getId());

        RefreshToken entity = RefreshToken.builder()
                .user(user)
                .tokenHash(hash(generated.jti()))
                .issuedAt(Instant.now())
                .expiresAt(generated.expiresAt())
                .build();

        refreshTokenRepository.save(entity);
        return generated;
    }

    /**
     * Validates a presented refresh JWT (signature + expiry + type via
     * {@link JwtTokenProvider}) and cross-checks it against the persisted,
     * non-revoked record. Returns the matching {@link RefreshToken} row.
     */
    @Transactional(readOnly = true)
    public RefreshToken validate(String rawToken) {
        io.jsonwebtoken.Claims claims;
        try {
            claims = jwtTokenProvider.parseClaims(rawToken);
        } catch (Exception ex) {
            throw new UnauthorizedException("INVALID_REFRESH_TOKEN", "Refresh token is invalid or expired.");
        }

        if (!jwtTokenProvider.isRefreshToken(claims)) {
            throw new UnauthorizedException("INVALID_REFRESH_TOKEN", "Token is not a refresh token.");
        }

        String jti = jwtTokenProvider.getJti(claims);
        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash(jti))
                .orElseThrow(() -> new UnauthorizedException("INVALID_REFRESH_TOKEN", "Refresh token is unknown."));

        if (!stored.isUsable()) {
            throw new UnauthorizedException("INVALID_REFRESH_TOKEN", "Refresh token has been revoked or expired.");
        }

        return stored;
    }

    /** Revokes {@code current} and issues + persists a brand-new refresh token, chaining the two. */
    @Transactional
    public JwtTokenProvider.GeneratedRefreshToken rotate(RefreshToken current, User user) {
        JwtTokenProvider.GeneratedRefreshToken generated = jwtTokenProvider.generateRefreshToken(user.getId());

        RefreshToken next = RefreshToken.builder()
                .user(user)
                .tokenHash(hash(generated.jti()))
                .issuedAt(Instant.now())
                .expiresAt(generated.expiresAt())
                .build();
        refreshTokenRepository.save(next);

        current.setRevokedAt(Instant.now());
        current.setReplacedBy(next);
        refreshTokenRepository.save(current);

        return generated;
    }

    @Transactional
    public void revoke(RefreshToken token) {
        token.setRevokedAt(Instant.now());
        refreshTokenRepository.save(token);
    }

    @Transactional
    public void revokeAllForUser(User user) {
        refreshTokenRepository.revokeAllForUser(user.getId(), Instant.now());
    }

    private String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException ex) {
            // SHA-256 is guaranteed to be available on every standard JVM.
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }
}
