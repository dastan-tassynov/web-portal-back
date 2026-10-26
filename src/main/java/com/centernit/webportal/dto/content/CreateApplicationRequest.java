package com.centernit.webportal.dto.content;

import com.centernit.webportal.model.ApplicationType;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Data
public class CreateApplicationRequest {
    @NotNull
    private ApplicationType type;

    @NotBlank(message = "Укажите тему")
    @Size(max = 300)
    private String topic;

    @Size(max = 2000)
    private String message;
}
