package com.centernit.webportal.config;

import com.centernit.webportal.service.CustomUserDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.Collections;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
    private final CustomUserDetailsService userDetailsService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(CustomUserDetailsService userDetailsService, JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.userDetailsService = userDetailsService;
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public RoleHierarchy roleHierarchy() {
        RoleHierarchyImpl roleHierarchy = new RoleHierarchyImpl();
        String hierarchy = "ROLE_SUPERADMIN > ROLE_ADMIN \n ROLE_ADMIN > ROLE_USER";
        roleHierarchy.setHierarchy(hierarchy);
        return roleHierarchy;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // 1. Включаем CORS с нашей явной конфигурацией (смотри бин ниже)
                .cors().configurationSource(corsConfigurationSource())
                .and()

                // Отключаем CSRF, так как авторизация идет через JWT-токены
                .csrf().disable()

                // Переводим сессии в режим STATELESS
                .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                .and()

                .authorizeRequests()
                // Разрешаем ВСЕ предварительные запросы OPTIONS (Preflight) без авторизации!
                .antMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()

                .antMatchers("/api/public/advertisements/images/**").permitAll()
                .antMatchers("/api/student/videos/stream/lesson/**").permitAll()
                // Публичные эндпоинты
                .antMatchers("/api/auth/**", "/api/public/**", "/login", "/register").permitAll()
                .antMatchers("/api/payment/halyk/callback", "/api/payment/kaspi/**").permitAll()

                // Защищенные эндпоинты по уровням ролей
                .antMatchers("/api/superadmin/**").hasRole("SUPERADMIN")
                .antMatchers("/api/admin/**").hasRole("ADMIN")
                .antMatchers("/api/student/**", "/api/courses/**", "/api/videos/**").hasRole("USER")

                // Все остальные запросы требуют авторизации
                .anyRequest().authenticated();

        // ВСТАВЛЯЕМ НАШ JWT-ФИЛЬТР В ЦЕПОЧКУ
        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // 2. Глобальный источник конфигурации CORS для Spring Security фильтра
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // Указываем точный адрес твоего Angular приложения
        configuration.setAllowedOrigins(Arrays.asList(
                "http://localhost:4200",
                "https://cconit-portal.vercel.app"
        ));

        // Разрешаем стандартные методы, включая OPTIONS для префлайтов
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));

        // Разрешаем любые заголовки (включая Authorization, Content-Type, и т.д.)
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "Cache-Control", "X-Requested-With"));

        // Разрешаем передачу токенов/кук credentials
        configuration.setAllowCredentials(true);

        // Экспонируем заголовок авторизации, если Angular потребуется читать его из ответа
        configuration.setExposedHeaders(Collections.singletonList("Authorization"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        // Применяем эти правила ко всем эндпоинтам бэка
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
