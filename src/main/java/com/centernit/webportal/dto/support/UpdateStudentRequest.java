package com.centernit.webportal.dto.support;

import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Getter
@Setter
public class UpdateStudentRequest {
    @NotBlank
    @Size(max = 100)
    private String lastName;
    @NotBlank
    @Size(max = 100)
    private String firstName;
    @Size(max = 100)
    private String middleName;
    @NotBlank
    @Pattern(regexp = "\\d{12}", message = "ИИН должен состоять ровно из 12 цифр")
    private String iin;
    @Pattern(regexp = "^$|^\\+?\\d{10,15}$", message = "Некорректный номер телефона")
    private String phoneNumber;
}
