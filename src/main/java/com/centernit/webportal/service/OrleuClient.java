package com.centernit.webportal.service;

import com.centernit.webportal.config.AppProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * HTTP-клиент API Өрлеу (реестр слушателей курсов ПК, «LMS»).
 * Документация: /import, /listener, /update, /op, /coursetypes; авторизация — Bearer-токен, привязанный к БИН.
 * Клиент только ходит в сеть и разбирает ответы; что и когда отправлять, решает {@link OrleuSyncService}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrleuClient {

    private final RestTemplate restTemplate;
    private final AppProperties properties;
    private final ObjectMapper objectMapper;

    /** POST /import — добавить слушателей. */
    public Result importListeners(List<Map<String, Object>> rows) {
        String url = withBin("/import").toUriString();
        return exchange(url, HttpMethod.POST, rows);
    }

    /** PUT /update — обновить запись слушателя по pedId. */
    public Result update(long pedId, Map<String, Object> row) {
        String url = withBin("/update").queryParam("updatedPedId", pedId).toUriString();
        return exchange(url, HttpMethod.PUT, row);
    }

    /** GET /listener — записи слушателя по ИИН (и коду программы). */
    public List<JsonNode> listener(String iin, String programCode) {
        UriComponentsBuilder builder = withBin("/listener").queryParam("iin", iin);
        if (programCode != null && !programCode.isBlank()) {
            builder.queryParam("opcode", programCode);
        }
        return asList(get(builder.toUriString()));
    }

    /** GET /op — утверждённые образовательные программы организации. */
    public List<JsonNode> programs() {
        return asList(get(withBin("/op").toUriString()));
    }

    /** GET /coursetypes — справочник типов курсов (заодно проверка токена и связи). */
    public List<JsonNode> courseTypes() {
        return asList(get(cfg().url("/coursetypes")));
    }

    // ------------------------------------------------------------------ helpers

    private Result exchange(String url, HttpMethod method, Object body) {
        try {
            ResponseEntity<String> response = restTemplate.exchange(url, method, new HttpEntity<>(body, headers()), String.class);
            return Result.ok(response.getStatusCodeValue(), response.getBody());
        } catch (HttpStatusCodeException e) {
            log.warn("Orleu {} {} -> {} {}", method, url, e.getRawStatusCode(), e.getResponseBodyAsString());
            return Result.http(e.getRawStatusCode(), e.getResponseBodyAsString(), objectMapper);
        } catch (RestClientException e) {
            log.warn("Orleu {} {} failed: {}", method, url, e.getMessage());
            return Result.network(e.getMessage());
        }
    }

    private JsonNode get(String url) {
        ResponseEntity<JsonNode> response = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(headers()), JsonNode.class);
        return response.getBody();
    }

    private HttpHeaders headers() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        headers.setBearerAuth(cfg().getToken().trim());
        return headers;
    }

    private UriComponentsBuilder withBin(String path) {
        return UriComponentsBuilder.fromHttpUrl(cfg().url(path)).queryParam("bin", cfg().getBin());
    }

    private AppProperties.Orleu cfg() {
        AppProperties.Orleu cfg = properties.getOrleu();
        if (!cfg.isEnabled()) {
            throw new IllegalStateException("Интеграция с Өрлеу выключена (app.orleu.*)");
        }
        return cfg;
    }

    private static List<JsonNode> asList(JsonNode node) {
        List<JsonNode> list = new ArrayList<>();
        if (node != null && node.isArray()) {
            node.forEach(list::add);
        }
        return list;
    }

    /** Итог запроса на запись: принят / отклонён (ошибки данных) / сбой связи. */
    @Getter
    public static class Result {
        public enum Kind { OK, DUPLICATE, REJECTED, UNAUTHORIZED, SERVER_ERROR, NETWORK }

        private final Kind kind;
        private final int status;
        /** Понятное описание для администратора. */
        private final String message;

        private Result(Kind kind, int status, String message) {
            this.kind = kind;
            this.status = status;
            this.message = message;
        }

        static Result ok(int status, String body) {
            return new Result(Kind.OK, status, body);
        }

        static Result network(String message) {
            return new Result(Kind.NETWORK, 0, "Нет связи с Өрлеу: " + message);
        }

        /**
         * 400 на /import — массив [{ColumnName, ColumnItems}]. Если ошибка только «Duplicate»,
         * запись уже есть в реестре — это успех.
         */
        static Result http(int status, String body, ObjectMapper mapper) {
            if (status == 401 || status == 403) {
                return new Result(Kind.UNAUTHORIZED, status, "Өрлеу не принял токен или БИН (HTTP " + status + ")");
            }
            if (status >= 500) {
                return new Result(Kind.SERVER_ERROR, status, "Ошибка сервера Өрлеу (HTTP " + status + ")");
            }
            List<String> columns = validationColumns(body, mapper);
            if (!columns.isEmpty() && columns.stream().allMatch("Duplicate"::equalsIgnoreCase)) {
                return new Result(Kind.DUPLICATE, status, "Запись уже есть в реестре");
            }
            String details = columns.isEmpty() ? truncate(body) : "ошибки в полях: " + String.join(", ", columns);
            return new Result(Kind.REJECTED, status, "Өрлеу отклонил данные (HTTP " + status + "): " + details);
        }

        public boolean isAccepted() {
            return kind == Kind.OK || kind == Kind.DUPLICATE;
        }

        /** Сбой, который может пройти сам: сеть, 5xx, токен (могут поправить). */
        public boolean isRetryable() {
            return kind == Kind.NETWORK || kind == Kind.SERVER_ERROR || kind == Kind.UNAUTHORIZED;
        }

        static List<String> validationColumns(String body, ObjectMapper mapper) {
            List<String> columns = new ArrayList<>();
            try {
                JsonNode node = body == null ? null : mapper.readTree(body);
                if (node != null && node.isArray()) {
                    for (JsonNode item : node) {
                        String column = item.path("ColumnName").asText(item.path("columnName").asText(""));
                        if (!column.isEmpty()) {
                            columns.add(column);
                        }
                    }
                }
            } catch (Exception ignored) {
                // тело не JSON — покажем как есть
            }
            return columns;
        }

        private static String truncate(String body) {
            if (body == null || body.isBlank()) {
                return "без описания";
            }
            return body.length() > 300 ? body.substring(0, 300) + "…" : body;
        }
    }
}
