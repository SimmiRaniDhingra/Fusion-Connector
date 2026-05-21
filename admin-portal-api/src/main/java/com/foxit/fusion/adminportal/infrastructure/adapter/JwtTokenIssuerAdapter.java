package com.foxit.fusion.adminportal.infrastructure.adapter;

import com.foxit.fusion.adminportal.domain.port.TokenIssuerPort;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtTokenIssuerAdapter implements TokenIssuerPort {

    private final SecretKey secretKey;

    public JwtTokenIssuerAdapter(@Value("${jwt.secret}") String secret) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public String issueOrgToken(String orgId, String tenantId) {
        long now = System.currentTimeMillis();
        long expiry = now + 24L * 60 * 60 * 1000; // 24 hours

        return Jwts.builder()
                .setSubject(orgId)
                .claim("tenantId", tenantId)
                .claim("orgId", orgId)
                .claim("type", "org")
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(expiry))
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact();
    }

    @Override
    public String issueUserSessionToken(String userId, String orgId, String externalRole) {
        long now = System.currentTimeMillis();
        long expiry = now + 60L * 60 * 1000; // 1 hour

        return Jwts.builder()
                .setSubject(userId)
                .claim("orgId", orgId)
                .claim("externalRole", externalRole)
                .claim("type", "session")
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(expiry))
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact();
    }
}
