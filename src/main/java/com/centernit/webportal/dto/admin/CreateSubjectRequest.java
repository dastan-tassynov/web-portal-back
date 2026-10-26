package com.centernit.webportal.dto.admin;

import lombok.Data;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Digits;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

@Data
public class CreateSubjectRequest {
    @NotBlank(message = "Укажите код программы")
    @Size(max = 100)
    private String programCode;

    @NotBlank(message = "Укажите язык курса")
    private String language;

    @NotBlank(message = "Укажите название курса")
    @Size(max = 255)
    private String title;

    @Size(max = 10000)
    private String description;

    @Min(0)
    @Max(10000)
    private Integer hours;

    /** Цена в тенге; пусто или 0 — бесплатный курс. */
    @DecimalMin(value = "0", message = "Цена не может быть отрицательной")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal price;
}
