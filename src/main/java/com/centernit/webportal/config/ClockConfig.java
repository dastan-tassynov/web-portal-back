package com.centernit.webportal.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class ClockConfig {

    /** Часы приложения: в тестах подменяются фиксированными. */
    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("Asia/Almaty"));
    }
}
