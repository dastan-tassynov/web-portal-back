package com.centernit.webportal.controller;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.dto.payment.CreateOrderRequest;
import com.centernit.webportal.dto.payment.HalykPaymentDTO;
import com.centernit.webportal.dto.payment.OrderDTO;
import com.centernit.webportal.security.CurrentUserService;
import com.centernit.webportal.service.HalykPaymentService;
import com.centernit.webportal.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/** Покупка курсов студентом. */
@RestController
@RequestMapping("/api/student/orders")
@RequiredArgsConstructor
public class StudentOrderController {

    private final PaymentService paymentService;
    private final HalykPaymentService halykPaymentService;
    private final CurrentUserService currentUser;

    @PostMapping
    public OrderDTO create(@Valid @RequestBody CreateOrderRequest request, Language lang) {
        return paymentService.createOrder(currentUser.getCurrentUser(), request.getSubjectId(), lang);
    }

    @GetMapping
    public List<OrderDTO> list(Language lang) {
        return paymentService.getOrders(currentUser.getCurrentUser(), lang);
    }

    @GetMapping("/{orderId}")
    public OrderDTO get(@PathVariable Long orderId, Language lang) {
        return paymentService.getOrder(currentUser.getCurrentUser(), orderId, lang);
    }

    /** Оплата картой Halyk: параметры для payment-api.js. */
    @PostMapping("/{orderId}/halyk")
    public HalykPaymentDTO halyk(@PathVariable Long orderId, Language lang) {
        return halykPaymentService.start(currentUser.getCurrentUser(), orderId, lang);
    }

    /** Проверить статус оплаты в банке (страница возврата, кнопка «Проверить»). */
    @PostMapping("/{orderId}/check")
    public OrderDTO check(@PathVariable Long orderId, Language lang) {
        return halykPaymentService.check(currentUser.getCurrentUser(), orderId, lang);
    }

    /** Тестовая оплата (только при app.payment.kaspi.stub-enabled=true). */
    @PostMapping("/{orderId}/stub-pay")
    public OrderDTO stubPay(@PathVariable Long orderId, Language lang) {
        return paymentService.payWithStub(currentUser.getCurrentUser(), orderId, lang);
    }
}
