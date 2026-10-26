package com.centernit.webportal.dto.common;

import com.centernit.webportal.model.User;
import lombok.Builder;
import lombok.Getter;

import java.util.List;
import java.util.stream.Collectors;

/** Безопасное представление пользователя: без хэша пароля и ИИН. */
@Getter
@Builder
public class UserDTO {
    private final Long id;
    private final String username;
    private final String fullName;
    private final String phoneNumber;
    private final List<String> roles;

    public static UserDTO from(User user) {
        return UserDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .phoneNumber(user.getPhoneNumber())
                .roles(user.getRoles().stream().map(Enum::name).sorted().collect(Collectors.toList()))
                .build();
    }
}
