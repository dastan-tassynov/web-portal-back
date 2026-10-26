package com.centernit.webportal.controller;

import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.dto.payment.KaspiCallbackResponse;
import com.centernit.webportal.exception.ApiException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.service.KaspiCallbackService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.List;

/**
 * Точка входа для платёжного терминала Kaspi (протокол check / pay).
 * <p>
 * Выключена по умолчанию (app.payment.kaspi.callback-enabled=false) — до подписания договора
 * и получения спецификации. Защита: белый список IP Kaspi + Basic-auth.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
public class KaspiCallbackController {

    private final KaspiCallbackService callbackService;
    private final AppProperties properties;

    @RequestMapping(value = "/api/payment/kaspi/callback", method = {RequestMethod.GET, RequestMethod.POST})
    public KaspiCallbackResponse callback(HttpServletRequest request,
                                          @RequestParam("command") String command,
                                          @RequestParam("txn_id") String txnId,
                                          @RequestParam(value = "account", required = false) String account,
                                          @RequestParam(value = "sum", required = false) BigDecimal sum) {
        AppProperties.Kaspi kaspi = properties.getPayment().getKaspi();
        if (!kaspi.isCallbackEnabled()) {
            throw new NotFoundException("Not found");
        }
        verifyIp(request, kaspi.getAllowedIps());
        verifyBasicAuth(request, kaspi);
        log.info("Kaspi callback: command={}, txn={}, account={}, sum={}", command, txnId, account, sum);
        return callbackService.handle(command, txnId, account, sum);
    }

    private static void verifyIp(HttpServletRequest request, List<String> allowedIps) {
        List<String> allowed = allowedIps.stream().map(String::trim).filter(ip -> !ip.isEmpty()).collect(java.util.stream.Collectors.toList());
        if (allowed.isEmpty()) {
            return;
        }
        // getRemoteAddr учитывает X-Forwarded-For только при server.forward-headers-strategy=framework
        // и доверенном прокси — подделать адрес заголовком снаружи нельзя.
        String ip = request.getRemoteAddr();
        if (!allowed.contains(ip)) {
            log.warn("Kaspi callback rejected from IP {}", ip);
            throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden");
        }
    }

    private static void verifyBasicAuth(HttpServletRequest request, AppProperties.Kaspi kaspi) {
        if (kaspi.getCallbackUsername() == null || kaspi.getCallbackUsername().isBlank()) {
            return;
        }
        String expected = "Basic " + Base64.getEncoder().encodeToString(
                (kaspi.getCallbackUsername() + ":" + kaspi.getCallbackPassword()).getBytes(StandardCharsets.UTF_8));
        String actual = request.getHeader(HttpHeaders.AUTHORIZATION);
        boolean ok = actual != null && MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8));
        if (!ok) {
            log.warn("Kaspi callback rejected: bad credentials from {}", request.getRemoteAddr());
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }
    }
}
