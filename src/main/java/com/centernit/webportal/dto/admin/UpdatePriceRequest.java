package com.centernit.webportal.dto.admin;

import lombok.Data;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Digits;
import java.math.BigDecimal;

@Data
public class UpdatePriceRequest {
    /** null или 0 — курс становится бесплатным. */
    @DecimalMin(value = "0", message = "Цена не может быть отрицательной")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal price;
}
