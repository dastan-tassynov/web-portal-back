package com.centernit.webportal.dto.payment;

import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
public class CreateOrderRequest {
    @NotNull(message = "Не указан курс")
    private Long subjectId;
}
