package com.campuscarry.payment.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Local-dev stand-in for a real gateway's order-creation API (Razorpay's
 * {@code orders.create}, Cashfree's {@code /orders}, etc). No network call
 * happens here — it just mints an order id in the same shape a real
 * gateway SDK call would return. The corresponding "payment confirmation"
 * side of a real integration is a webhook POSTed back to us; in sandbox
 * mode that's simulated by {@code POST /payments/sandbox/simulate} instead
 * of an actual gateway delivering it — see {@link PaymentTransactionService}.
 */
@Component
public class SandboxPaymentGatewayService {

    private static final String ORDER_ID_PREFIX = "sandbox_order_";

    public SandboxOrder createOrder(BigDecimal amount, String currency, String receiptReference) {
        String orderId = ORDER_ID_PREFIX + UUID.randomUUID();
        return new SandboxOrder(orderId, amount, currency, receiptReference);
    }

    public record SandboxOrder(String gatewayOrderId, BigDecimal amount, String currency, String receiptReference) {
    }
}
