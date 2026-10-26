package com.centernit.webportal.dto.content;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Настройки, которые видит сайт: открыт ли приём заявок. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SiteSettingsDTO {
    private boolean workgroupsOpen;
    private boolean lecturerOpen;
}
