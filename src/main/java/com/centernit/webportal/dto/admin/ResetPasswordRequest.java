package com.centernit.webportal.dto.admin;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/** Пароль передаётся в теле запроса, а не в URL (URL попадает в логи прокси и сервера). */
@Data
public class ResetPasswordRequest {
    @NotBlank
    @Size(min = 8, max = 100, message = "Пароль должен содержать от 8 до 100 символов")
    private String newPassword;
}
