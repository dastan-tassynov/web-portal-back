package com.centernit.webportal.security;

import com.centernit.webportal.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

/**
 * Выпуск и проверка JWT.
 * <ul>
 *     <li>access-токен — для заголовка Authorization (тип {@code access});</li>
 *     <li>stream-токен — короткоживущий, привязан к одному уроку, кладётся в URL видео
 *     (тег &lt;video&gt; не умеет отправлять заголовки). Основной токен в URL больше не передаётся.</li>
 * </ul>
 * Секрет берётся из конфигурации, поэтому токены переживают перезапуск сервера.
 */
@Service
public class JwtService {

    private static final String CLAIM_TYPE = "typ";
    private static final String CLAIM_LESSON = "lid";
    private static final String TYPE_ACCESS = "access";
    private static final String TYPE_STREAM = "stream";
    private static final int MIN_SECRET_BYTES = 32;

    private final Key key;
    private final Duration accessTtl;
    private final Duration streamTtl;

    public JwtService(AppProperties properties) {
        byte[] secret = decodeSecret(properties.getJwt().getSecret());
        if (secret.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("app.jwt.secret слишком короткий: нужно минимум 32 байта (openssl rand -base64 48)");
        }
        this.key = Keys.hmacShaKeyFor(secret);
        this.accessTtl = properties.getJwt().getExpiration();
        this.streamTtl = properties.getJwt().getStreamTokenTtl();
    }

    /** Принимает обычный Base64 и URL-safe Base64 (с '-' и '_'). */
    static byte[] decodeSecret(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            throw new IllegalStateException("app.jwt.secret не задан");
        }
        try {
            return (value.indexOf('-') >= 0 || value.indexOf('_') >= 0)
                    ? Decoders.BASE64URL.decode(value)
                    : Decoders.BASE64.decode(value);
        } catch (RuntimeException e) {
            throw new IllegalStateException("app.jwt.secret должен быть строкой в Base64 "
                    + "(сгенерируйте: openssl rand -base64 48)", e);
        }
    }

    public String generateAccessToken(String username) {
        return build(username, TYPE_ACCESS, null, accessTtl);
    }

    public String generateStreamToken(String username, Long lessonId) {
        return build(username, TYPE_STREAM, lessonId, streamTtl);
    }

    /** Возвращает username, если токен валиден и это access-токен. */
    public Optional<String> parseAccessToken(String token) {
        return parse(token)
                .filter(claims -> TYPE_ACCESS.equals(claims.get(CLAIM_TYPE, String.class)))
                .map(Claims::getSubject);
    }

    /** Возвращает username, если stream-токен валиден и выдан именно на этот урок. */
    public Optional<String> parseStreamToken(String token, Long lessonId) {
        return parse(token)
                .filter(claims -> TYPE_STREAM.equals(claims.get(CLAIM_TYPE, String.class)))
                .filter(claims -> lessonId.equals(claims.get(CLAIM_LESSON, Long.class)))
                .map(Claims::getSubject);
    }

    private String build(String username, String type, Long lessonId, Duration ttl) {
        Instant now = Instant.now();
        io.jsonwebtoken.JwtBuilder builder = Jwts.builder()
                .setSubject(username)
                .claim(CLAIM_TYPE, type)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plus(ttl)));
        if (lessonId != null) {
            builder.claim(CLAIM_LESSON, lessonId);
        }
        return builder.signWith(key).compact();
    }

    private Optional<Claims> parse(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
