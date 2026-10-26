package com.centernit.webportal.service;

import com.centernit.webportal.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Отправка выданного сертификата в реестр Өрлеу.
 * Токен берётся из переменной окружения ORLEU_API_TOKEN; без токена интеграция просто пропускается.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrleuClient {

    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final int COURSE_QUAL_TYPE_ID = 2;

    private final RestTemplate restTemplate;
    private final AppProperties properties;

    /** @return true, если реестр принял данные. Ошибки не пробрасываются — выдача сертификата важнее. */
    public boolean sendCertificate(CertificateRecord record) {
        AppProperties.Orleu config = properties.getOrleu();
        if (!config.isEnabled()) {
            log.warn("Orleu integration disabled (ORLEU_API_TOKEN is empty), certificate {} not sent", record.getNumber());
            return false;
        }

        String[] nameParts = record.getFullName() == null ? new String[0] : record.getFullName().trim().split("\\s+");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("surname", nameParts.length > 0 ? nameParts[0] : "");
        body.put("name", nameParts.length > 1 ? nameParts[1] : "");
        body.put("middleName", nameParts.length > 2 ? nameParts[2] : "");
        body.put("year", String.valueOf(record.getEndDate().getYear()));
        body.put("iin", record.getIin());
        body.put("startingDate", record.getStartDate().format(ISO_DATE));
        body.put("endingDate", record.getEndDate().format(ISO_DATE));
        body.put("certificateNumber", record.getNumber());
        body.put("hours", record.getHours());
        body.put("courseQualTypeId", COURSE_QUAL_TYPE_ID);
        body.put("programmUnique", record.getProgramCode());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(config.getToken());

        String url = UriComponentsBuilder.fromHttpUrl(config.getApiUrl())
                .queryParam("bin", config.getBin())
                .toUriString();
        try {
            ResponseEntity<String> response = restTemplate.postForEntity(url, new HttpEntity<>(List.of(body), headers), String.class);
            log.info("Certificate {} sent to Orleu, status={}", record.getNumber(), response.getStatusCodeValue());
            return response.getStatusCode().is2xxSuccessful();
        } catch (RestClientException e) {
            log.error("Failed to send certificate {} to Orleu: {}", record.getNumber(), e.getMessage());
            return false;
        }
    }

    /** Данные сертификата для реестра. */
    @lombok.Value
    public static class CertificateRecord {
        String fullName;
        String iin;
        String number;
        LocalDate startDate;
        LocalDate endDate;
        int hours;
        String programCode;
    }
}
