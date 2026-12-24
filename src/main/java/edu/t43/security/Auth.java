package edu.t43.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import edu.t43.exception.BusinessException;


@Component
public class Auth implements HandlerInterceptor {
    public static final int STUDENT = 1;
    public static final int KEEPER = 2;
    public static final int REVIEWER = 3;
    private final SecretKey key;

    public Auth(@Value("${app.jwt-secret}") String secret) {
        key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String issue(long id, int role) {
        return Jwts.builder().subject(Long.toString(id)).claim("role", role)
                .expiration(new Date(System.currentTimeMillis() + 8 * 60 * 60 * 1000)).signWith(key).compact();
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) throw new BusinessException(401, "请先登录");
        try {
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(header.substring(7)).getPayload();
            request.setAttribute("userId", Long.parseLong(claims.getSubject()));
            request.setAttribute("role", claims.get("role", Integer.class));
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
    }

    public static long user(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }

    public static int role(HttpServletRequest request) {
        return (Integer) request.getAttribute("role");
    }

    public static long require(HttpServletRequest request, int expected) {
        if (role(request) != expected) throw new BusinessException(403, "当前角色没有操作权限");
        return user(request);
    }
}
