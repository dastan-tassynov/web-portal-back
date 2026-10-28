package com.centernit.webportal.controller;

import com.centernit.webportal.service.HalykPaymentService;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * postLink Halyk ePay. Содержимому не доверяем — берём только номер счёта
 * и сами спрашиваем статус у банка.
 */
@RestController
@RequiredArgsConstructor
public class HalykNotifyController {

    private final HalykPaymentService halykPaymentService;

    @PostMapping("/api/payment/halyk/notify")
    public ResponseEntity<Void> notify(@RequestBody(required = false) JsonNode body) {
        if (body != null) {
            String invoiceId = body.path("invoiceId").asText(body.path("invoiceID").asText(""));
            halykPaymentService.onBankNotification(invoiceId);
        }
        return ResponseEntity.ok().build();
    }
}
