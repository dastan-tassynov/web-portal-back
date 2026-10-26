package com.centernit.webportal.controller;

import com.centernit.webportal.model.Role;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.UserRepository;
import com.centernit.webportal.config.JwtUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
//@CrossOrigin(origins = "http://localhost:4200")
public class AuthController {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtils jwtUtils) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
    }

    // 1. РЕГИСТРАЦИЯ СТУДЕНТА (Учителя)
    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@RequestBody Map<String, String> request) {
        String username = request.get("username"); // Сюда фронт шлет Email
        String iin = request.get("iin");           // Принимаем ИИН
        String password = request.get("password");
        String fullName = request.get("fullName");
        String phoneNumber = request.get("phoneNumber"); // Если есть

        // 1. Проверяем валидность переданного ИИН
        if (iin == null || iin.trim().length() != 12) {
            return ResponseEntity.badRequest().body(Map.of("message", "Некорректный ИИН. Он должен содержать 12 цифр."));
        }

        // 2. Проверяем, существует ли уже пользователь с таким логином (Email)
        if (userRepository.findByUsername(username).isPresent()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Пользователь с таким Email уже зарегистрирован!"));
        }

        // 3. Проверяем уникальность ИИН
        if (userRepository.findByIin(iin).isPresent()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Пользователь с данным ИИН уже существует в системе!"));
        }

        // 4. Создаем пользователя
        User user = new User();
        user.setUsername(username);
        user.setIin(iin); // Твое новое поле записывается сюда!
        user.setFullName(fullName);
        user.setPhoneNumber(phoneNumber);

        // Хэшируем пароль перед сохранением
        user.setPassword(passwordEncoder.encode(password));

        // Назначаем базовую роль
        user.getRoles().add(Role.ROLE_USER);

        userRepository.save(user);

        return ResponseEntity.ok(Map.of("message", "Регистрация на qPortal выполнена успешно!"));
    }

    // 2. ВХОД В СИСТЕМУ (LOGIN)
    @PostMapping("/login")
    public ResponseEntity<?> loginUser(@RequestBody Map<String, String> request) {
        String username = request.get("username");
        String password = request.get("password");

        // Ищем юзера в таблице portal_users
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Неверный логин или пароль"));

        // Проверяем хэшированный пароль
        if (!passwordEncoder.matches(password, user.getPassword())) {
            return ResponseEntity.status(401).body(Map.of("message", "Неверный логин или пароль"));
        }

        // Генерируем токен с учетом коллекции ролей Set<Role>
        String token = jwtUtils.generateToken(user.getUsername(), user.getRoles());

        // Возвращаем данные на фронт
        return ResponseEntity.ok(Map.of(
                "token", token,
                "username", user.getUsername(),
                "fullName", user.getFullName() != null ? user.getFullName() : user.getUsername(),
                "roles", user.getRoles() // Отправляем массив ролей на Angular
        ));
    }

}
