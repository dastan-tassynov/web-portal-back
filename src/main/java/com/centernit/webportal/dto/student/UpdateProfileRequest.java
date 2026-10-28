package com.centernit.webportal.dto.student;

import com.centernit.webportal.common.PhoneNumbers;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class UpdateProfileRequest {
    @NotBlank(message = "Укажите фамилию")
    @Size(max = 100)
    private String lastName;

    @NotBlank(message = "Укажите имя")
    @Size(max = 100)
    private String firstName;

    @Size(max = 100)
    private String middleName;

    @Size(max = 30, message = PhoneNumbers.FORMAT_MESSAGE)
    private String phoneNumber;

    @Size(max = 150)
    private String region;

    @Size(max = 150)
    private String position;

    @Size(max = 300)
    private String workplace;
}
