package com.centernit.webportal.config;

import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter{
    private final JwtUtils jwtUtils;

    public JwtAuthenticationFilter(JwtUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            // 1. Извлекаем токен из заголовка Authorization ("Bearer <токен>")
            String jwt = parseJwt(request);

            // 2. Если токен есть и он валиден по правилам твоего JwtUtils
            if (jwt != null && jwtUtils.validateToken(jwt)) {
                String username = jwtUtils.getUsernameFromToken(jwt);

                // ИСПРАВЛЕНО: Используем твой готовый метод из JwtUtils с правильным ключом!
                String rolesString = jwtUtils.getRolesFromToken(jwt);

                if (rolesString != null && !rolesString.isEmpty()) {
                    // Превращаем строковые роли (например, "ROLE_USER,ROLE_ADMIN") в GrantedAuthority для Спринга
                    List<SimpleGrantedAuthority> authorities = Arrays.stream(rolesString.split(","))
                            .map(String::trim)
                            .map(SimpleGrantedAuthority::new)
                            .collect(Collectors.toList());

                    // 3. Создаем объект аутентификации Spring Security
                    UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                            username, null, authorities);

                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    // 4. Помещаем пользователя в системный контекст безопасности Спринга
                    SecurityContextHolder.getContext().setAuthentication(authentication);

                    // Логируем для уверенности, что авторизация прошла
                    logger.info("Пользователь [" + username + "] авторизован с ролями: " + authorities);
                }
            }
        } catch (Exception e) {
            logger.error("Не удалось установить аутентификацию пользователя: {}", e);
        }

        // Передаем запрос дальше по цепочке фильтров
        filterChain.doFilter(request, response);
    }

    // Вспомогательный метод парсинга строки "Bearer <токен>"
    private String parseJwt(HttpServletRequest request) {
        String headerAuth = request.getHeader("Authorization");

        if (StringUtils.hasText(headerAuth) && headerAuth.startsWith("Bearer ")) {
            return headerAuth.substring(7);
        }

        return null;
    }
}
