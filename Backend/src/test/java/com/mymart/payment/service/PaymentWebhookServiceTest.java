package com.mymart.payment.service;

import com.mymart.order.service.OrderService;
import com.mymart.payment.entity.PaymentWebhookEvent;
import com.mymart.payment.gateway.PaymentGateway;
import com.mymart.payment.repository.PaymentRefundRepository;
import com.mymart.payment.repository.PaymentRepository;
import com.mymart.payment.repository.PaymentWebhookEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PaymentWebhookServiceTest {

    private PaymentWebhookEventRepository eventRepository;
    private PaymentRepository paymentRepository;
    private PaymentRefundRepository refundRepository;
    private OrderService orderService;
    private PaymentGateway gateway;
    private PaymentWebhookService service;

    @BeforeEach
    void setUp() {
        eventRepository = Mockito.mock(PaymentWebhookEventRepository.class);
        paymentRepository = Mockito.mock(PaymentRepository.class);
        refundRepository = Mockito.mock(PaymentRefundRepository.class);
        orderService = Mockito.mock(OrderService.class);
        gateway = Mockito.mock(PaymentGateway.class);
        when(gateway.getName()).thenReturn("RAZORPAY");
        when(gateway.verifyWebhookSignature(any(), any())).thenReturn(true);
        service = new PaymentWebhookService(eventRepository, paymentRepository,
                refundRepository, orderService, List.of(gateway));
    }

    @Test
    void invalidSignature_rejected() {
        when(gateway.verifyWebhookSignature(any(), any())).thenReturn(false);
        assertFalse(service.handleRazorpayWebhook("{}", "bad", null));
        verify(eventRepository, never()).save(any());
    }

    @Test
    void duplicateEventId_isIdempotent() {
        String payload = "{\"event\":\"payment.captured\",\"payload\":{}}";
        when(eventRepository.existsByEventId("evt-1")).thenReturn(true);
        assertTrue(service.handleRazorpayWebhook(payload, "sig", "evt-1"));
        verify(eventRepository, never()).save(any(PaymentWebhookEvent.class));
        verifyNoInteractions(paymentRepository);
    }

    @Test
    void newEvent_savedAndProcessed() {
        String payload = "{\"event\":\"unknown.event\",\"payload\":{}}";
        when(eventRepository.existsByEventId(any())).thenReturn(false);
        when(eventRepository.save(any(PaymentWebhookEvent.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        assertTrue(service.handleRazorpayWebhook(payload, "sig", "evt-2"));
        verify(eventRepository, times(2)).save(any(PaymentWebhookEvent.class));
    }

    @Test
    void processingFailure_marksEventFailed() {
        String payload = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_1\"}}}}";
        when(eventRepository.existsByEventId(any())).thenReturn(false);
        when(eventRepository.save(any(PaymentWebhookEvent.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(paymentRepository.findByGatewayPaymentId("pay_1")).thenThrow(new RuntimeException("db down"));
        assertTrue(service.handleRazorpayWebhook(payload, "sig", "evt-3"));
        verify(eventRepository, atLeastOnce()).save(argThat(e ->
                "FAILED".equals(e.getProcessingStatus())));
    }
}
