package com.centernit.webportal.dto.payment;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

/**
 * Ответ на запрос платёжного терминала (протокол «check/pay»).
 * ВАЖНО: точный формат (JSON или XML, имена полей, коды) сверить со спецификацией Kaspi,
 * когда она будет получена.
 */
@Getter
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class KaspiCallbackResponse {
    @JsonProperty("txn_id")
    private final String txnId;

    @JsonProperty("prv_txn")
    private final String providerTxn;

    private final BigDecimal sum;

    private final int result;

    private final String comment;
}
