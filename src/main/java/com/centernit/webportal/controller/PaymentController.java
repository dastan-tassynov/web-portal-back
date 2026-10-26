package com.centernit.webportal.controller;

import com.centernit.webportal.model.*;
import com.centernit.webportal.repository.*;
import com.centernit.webportal.service.HalykPayService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/payment")
//@CrossOrigin(origins = "http://localhost:4200")
public class PaymentController {
    private final HalykPayService halykPayService;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;

    public PaymentController(HalykPayService halykPayService,
                             UserRepository userRepository,
                             SubjectRepository subjectRepository) {
        this.halykPayService = halykPayService;
        this.userRepository = userRepository;
        this.subjectRepository = subjectRepository;
    }

    // 1. Инициализация оплаты через Halyk (вызывает студент из ЛК)
    @PostMapping("/halyk/init/{subjectId}")
    public ResponseEntity<?> initHalykPay(
            @PathVariable Long subjectId,
            @RequestParam BigDecimal amount,
            @AuthenticationPrincipal UserDetails userDetails) {

        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Предмет не найден"));

        Map<String, Object> paymentData = halykPayService.prepareHalykPayment(user, subject, amount);
        return ResponseEntity.ok(paymentData); // Возвращает данные для виджета Epay
    }

    // 2. Официальный вебхук от Народного Банка (Сюда стучится сервер Халык банка при оплате)
    // Эндпоинт должен быть открыт в SecurityConfig через .antMatchers("/api/payment/halyk/callback").permitAll()
    @PostMapping("/halyk/callback")
    public ResponseEntity<String> halykCallback(@RequestBody Map<String, Object> payload) {
        try {
            // Разбор типового XML/JSON ответа Халык банка
            String invoiceId = (String) payload.get("invoiceId");
            String status = (String) payload.get("status");
            String id = (String) payload.get("id"); // ID транзакции банка

            halykPayService.confirmHalykPayment(invoiceId, id, status);
            return ResponseEntity.ok("OK");
        } catch (Exception e) {
            return ResponseEntity.status(400).body("Error processing callback: " + e.getMessage());
        }
    }

    // 3. ЗАГЛУШКА ПОД КАСПИ (Kaspi Payment API Mock)
    // Когда Kaspi пришлет спецификацию, этот эндпоинт будет принимать их XML/JSON HTTP GET запросы.
    @GetMapping("/kaspi/endpoint")
    public ResponseEntity<?> kaspiMockApi(
            @RequestParam("command") String command,
            @RequestParam("txn_id") String txnId,
            @RequestParam(value = "account", required = false) String account, // Обычно это ID заказа или ИИН
            @RequestParam(value = "sum", required = false) Double sum) {

        Map<String, Object> kaspiResponse = new HashMap<>();

        // Логика обработки команды проверки существования заказа
        if ("check".equalsIgnoreCase(command)) {
            kaspiResponse.put("txn_id", txnId);
            kaspiResponse.put("result", 0); // 0 означает успех по протоколам большинства банков
            kaspiResponse.put("comment", "Заказ qPortal проверен, готов к оплате");
            return ResponseEntity.ok(kaspiResponse);
        }

        // Логика обработки команды фактической оплаты
        if ("pay".equalsIgnoreCase(command)) {
            kaspiResponse.put("txn_id", txnId);
            kaspiResponse.put("result", 0);
            kaspiResponse.put("comment", "Платеж успешно проведен на qPortal");
            // Тут в будущем будет вызов: kaspiPayService.confirm(account, sum);
            return ResponseEntity.ok(kaspiResponse);
        }

        kaspiResponse.put("result", 1);
        kaspiResponse.put("comment", "Неизвестная команда");
        return ResponseEntity.status(400).body(kaspiResponse);
    }
}
