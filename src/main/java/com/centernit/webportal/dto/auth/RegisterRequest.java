package com.centernit.webportal.dto.auth;

import com.centernit.webportal.common.PhoneNumbers;
import lombok.Data;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Data
public class RegisterRequest {
    /** E-mail, используется как логин. */
    @NotBlank(message = "Введите e-mail")
    @Email(message = "Некорректный e-mail")
    @Size(max = 150, message = "E-mail слишком длинный")
    private String username;

    @NotBlank(message = "Введите ИИН")
    @Pattern(regexp = "\\d{12}", message = "ИИН должен состоять ровно из 12 цифр")
    private String iin;

    @NotBlank(message = "Введите пароль")
    @Size(min = 8, max = 100, message = "Пароль должен содержать от 8 до 100 символов")
    private String password;

    @NotBlank(message = "Введите ФИО")
    @Size(max = 200, message = "ФИО слишком длинное")
    private String fullName;

    @Size(max = 30, message = PhoneNumbers.FORMAT_MESSAGE)
    private String phoneNumber;
}
