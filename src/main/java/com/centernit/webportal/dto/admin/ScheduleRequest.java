package com.centernit.webportal.dto.admin;

import lombok.Data;

import javax.validation.Valid;
import javax.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

/** Расписание курса целиком (заменяет прежнее). */
@Data
public class ScheduleRequest {
    @Valid
    @Size(max = 200)
    private List<ScheduleItemRequest> items = new ArrayList<>();
}
