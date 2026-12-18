package com.batteryerp.erp.common.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    static final String ACCESS = "access";
    static final String REFRESH = "refresh";

    private final byte[] secret;

    public JwtService(@Value("${erp.security.jwt-secret}") String secret) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    public String createAccessToken(String username, AppRole role) {
        return sign(username, role, ACCESS, Instant.now().plusSeconds(30 * 60));
    }

    public String createRefreshToken(String username, AppRole role) {
        return sign(username, role, REFRESH, Instant.now().plusSeconds(7 * 24 * 60 * 60));
    }

    public JwtUser parseAccessToken(String token) {
        return parse(token, ACCESS);
    }

    public JwtUser parseRefreshToken(String token) {
        return parse(token, REFRESH);
    }

    private String sign(String username, AppRole role, String type, Instant expiresAt) {
        try {
            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .subject(username)
                    .claim("role", role.name())
                    .claim("typ", type)
                    .expirationTime(Date.from(expiresAt))
                    .build();
            SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
            jwt.sign(new MACSigner(secret));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("JWT 서명에 실패했습니다.", e);
        }
    }

    private JwtUser parse(String token, String expectedType) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!jwt.verify(new MACVerifier(secret))) {
                throw new InvalidTokenException();
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            Date expiration = claims.getExpirationTime();
            if (expiration == null
                    || expiration.before(new Date())
                    || !expectedType.equals(claims.getStringClaim("typ"))) {
                throw new InvalidTokenException();
            }
            return new JwtUser(claims.getSubject(), AppRole.valueOf(claims.getStringClaim("role")));
        } catch (InvalidTokenException e) {
            throw e;
        } catch (Exception e) {
            throw new InvalidTokenException();
        }
    }

    public record JwtUser(String username, AppRole role) {}

    public static class InvalidTokenException extends RuntimeException {}
}
