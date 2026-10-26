package com.centernit.webportal.service;

import com.centernit.webportal.dto.payment.KaspiCallbackResponse;
import com.centernit.webportal.model.CourseOrder;
import com.centernit.webportal.model.OrderStatus;
import com.centernit.webportal.repository.CourseOrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KaspiCallbackServiceTest {

    @Mock
    private CourseOrderRepository orderRepository;
    @Mock
    private PaymentService paymentService;
    @InjectMocks
    private KaspiCallbackService service;

    @Test
    void checkUnknownAccount() {
        when(orderRepository.findByExternalTransactionId("000")).thenReturn(Optional.empty());
        KaspiCallbackResponse response = service.handle("check", "t1", "000", BigDecimal.TEN);
        assertThat(response.getResult()).isEqualTo(KaspiCallbackService.Result.ACCOUNT_NOT_FOUND);
    }

    @Test
    void payWithWrongAmountIsRejected() {
        when(orderRepository.findByProviderTransactionId("t1")).thenReturn(Optional.empty());
        when(orderRepository.findByExternalTransactionId("123")).thenReturn(Optional.of(order(new BigDecimal("15000"))));

        KaspiCallbackResponse response = service.handle("pay", "t1", "123", new BigDecimal("1"));

        assertThat(response.getResult()).isEqualTo(KaspiCallbackService.Result.WRONG_AMOUNT);
        verify(paymentService, never()).markPaid(any(), anyString());
    }

    @Test
    void payMarksOrderPaid() {
        CourseOrder order = order(new BigDecimal("15000.00"));
        when(orderRepository.findByProviderTransactionId("t1")).thenReturn(Optional.empty());
        when(orderRepository.findByExternalTransactionId("123")).thenReturn(Optional.of(order));

        KaspiCallbackResponse response = service.handle("pay", "t1", "123", new BigDecimal("15000"));

        assertThat(response.getResult()).isEqualTo(KaspiCallbackService.Result.OK);
        verify(paymentService).markPaid(order, "t1");
    }

    @Test
    void repeatedPayIsIdempotent() {
        CourseOrder order = order(new BigDecimal("15000"));
        order.setStatus(OrderStatus.PAID);
        when(orderRepository.findByProviderTransactionId("t1")).thenReturn(Optional.of(order));

        KaspiCallbackResponse response = service.handle("pay", "t1", "123", new BigDecimal("15000"));

        assertThat(response.getResult()).isEqualTo(KaspiCallbackService.Result.OK);
        verify(paymentService, never()).markPaid(any(), anyString());
    }

    private static CourseOrder order(BigDecimal amount) {
        CourseOrder order = new CourseOrder();
        order.setId(7L);
        order.setAmount(amount);
        order.setStatus(OrderStatus.PENDING);
        order.setExternalTransactionId("123");
        return order;
    }
}
