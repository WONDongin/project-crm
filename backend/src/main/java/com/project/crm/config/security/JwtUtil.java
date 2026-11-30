// JWT 생성 및 검증 유틸리티
package com.project.crm.config.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;

@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-token-expiration}")
    private long accessTokenExpiration;

    private Key key;

    // JWT 서명 키 초기화
    @PostConstruct
    public void init() {
        this.key = Keys.hmacShaKeyFor(secret.getBytes());
    }

    // JWT 생성
    public String generateToken(String email, String role, String name, Long userId, long authVersion) {

        Date now = new Date();
        Date expiry = new Date(now.getTime() + accessTokenExpiration);

        return Jwts.builder()
                .setSubject(email)
                .claim("role", role)
                .claim("name", name)
                .claim("uid", userId)
                .claim("ver", authVersion)
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    // 토큰 검증
    public boolean validateToken(String token) {
        try {
            getClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    // 이메일 추출
    public String getEmail(String token) {
        return getClaims(token).getSubject();
    }

    // role 추출
    public String getRole(String token) {
        return getClaims(token).get("role", String.class);
    }

    // 토큰 클레임 조회
    private Claims getClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    // 토큰 사용자 ID 조회
    public Long getUserId(String token) {
        Number value = getClaims(token).get("uid", Number.class);
        return value == null ? null : value.longValue();
    }

    // 토큰 인증 버전 조회
    public Long getAuthVersion(String token) {
        Number value = getClaims(token).get("ver", Number.class);
        return value == null ? null : value.longValue();
    }

    // 이름 추출
    public String getName(String token) {
        return getClaims(token).get("name", String.class);
    }
}
