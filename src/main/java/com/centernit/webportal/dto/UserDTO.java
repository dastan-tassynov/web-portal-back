package com.centernit.webportal.dto;

import lombok.Data;
import java.util.Set;

@Data
public class UserDTO {
    private Long id;
    private String username; // ИИН
    private String fullName;
    private String phoneNumber;
    private Set<String> roles; // Роли в виде простых строк ("ROLE_USER")
}
