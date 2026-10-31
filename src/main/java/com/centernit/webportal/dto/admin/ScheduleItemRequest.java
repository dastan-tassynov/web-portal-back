package com.centernit.webportal.dto.admin;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.time.LocalDateTime;

@Data
public class ScheduleItemRequest {
    @NotNull(message = "Укажите дату и время занятия")
    private LocalDateTime startsAt;

    @Min(5)
    @Max(600)
    private Integer durationMinutes;

    @NotBlank
    @Pattern(regexp = "LECTURE|WEBINAR|CONSULTATION|SELF_STUDY|TEST", message = "Неизвестный тип занятия")
    private String type;

    @NotBlank(message = "Укажите тему занятия")
    @Size(max = 300)
    private String title;

    @Size(max = 500)
    @Pattern(regexp = "^$|^https?://.+", message = "Ссылка должна начинаться с http:// или https://")
    private String link;
}
