package com.hrm.api.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.SignatureException;
import io.jsonwebtoken.UnsupportedJwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Date;

/**
 * Chiu trach nhiem TAO va XAC THUC JWT token.
 * Su dung jjwt 0.9.1 theo dung yeu cau de bai.
 */
@Component
public class JwtProvider {

    private static final Logger log = LoggerFactory.getLogger(JwtProvider.class);

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.jwt.expiration-ms}")
    private long jwtExpirationMs;

    /**
     * Tao chuoi JWT moi tu thong tin da xac thuc thanh cong.
     * Payload (Claims) chua:
     *  - subject: username
     *  - claim "role": quyen cua user (lay tu authorities dau tien cua UserPrincipal)
     *  - issuedAt: thoi diem tao token
     *  - expiration: han su dung = now + 1 ngay
     */
    public String generateToken(UserPrincipal userPrincipal) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + jwtExpirationMs);

        // Lay quyen dau tien cua user (vd "ROLE_ADMIN") de dua vao claim "role"
        String role = userPrincipal.getAuthorities().stream()
                .findFirst()
                .map(Object::toString)
                .orElse("USER");

        return Jwts.builder()
                .setSubject(userPrincipal.getUsername())
                .claim("role", role)
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .signWith(SignatureAlgorithm.HS512, jwtSecret)
                .compact(); // buoc THUC SU sinh ra chuoi Token 3 phan
    }

    /** Lay lai username (subject) tu 1 token da hop le */
    public String getUsernameFromToken(String token) {
        Claims claims = Jwts.parser()
                .setSigningKey(jwtSecret)
                .parseClaimsJws(token)
                .getBody();
        return claims.getSubject();
    }

    /** Kiem tra chu ky va han su dung cua token co hop le hay khong */
    public boolean validateToken(String token) {
        try {
            Jwts.parser().setSigningKey(jwtSecret).parseClaimsJws(token);
            return true;
        } catch (SignatureException ex) {
            log.error("Chu ky JWT khong hop le: {}", ex.getMessage());
        } catch (MalformedJwtException ex) {
            log.error("Token JWT khong dung dinh dang: {}", ex.getMessage());
        } catch (ExpiredJwtException ex) {
            log.error("Token JWT da het han: {}", ex.getMessage());
        } catch (UnsupportedJwtException ex) {
            log.error("Token JWT khong duoc ho tro: {}", ex.getMessage());
        } catch (IllegalArgumentException ex) {
            log.error("Chuoi claims JWT rong: {}", ex.getMessage());
        }
        return false;
    }
}
