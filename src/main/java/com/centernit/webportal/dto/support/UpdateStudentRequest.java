package com.centernit.webportal.dto.support;

import com.centernit.webportal.common.PhoneNumbers;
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
    @Size(max = 30, message = PhoneNumbers.FORMAT_MESSAGE)
    private String phoneNumber;
}
