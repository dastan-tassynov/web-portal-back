package com.centernit.webportal.dto.auth;

import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;

@Getter
@Setter
public class ResendCodeRequest {
    @NotBlank
    @Email
    private String email;
}
