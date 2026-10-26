package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;

/** Простые настройки сайта, которые админ меняет без деплоя (ключ → значение). */
@Entity
@Table(name = "portal_site_settings")
@Getter
@Setter
public class SiteSetting {
    @Id
    @Column(name = "setting_key", length = 100)
    private String key;

    @Column(name = "setting_value", length = 1000)
    private String value;
}
