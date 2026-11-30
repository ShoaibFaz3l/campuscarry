package com.campuscarry.payment.exception;

import com.campuscarry.common.exception.ResourceNotFoundException;

import java.util.UUID;

public class PaymentTransactionNotFoundException extends ResourceNotFoundException {

    public PaymentTransactionNotFoundException(UUID transactionId) {
        super("No payment transaction found with id " + transactionId + ".");
    }

    public static PaymentTransactionNotFoundException forGatewayOrder(String gatewayOrderId) {
        return new PaymentTransactionNotFoundException(gatewayOrderId);
    }

    private PaymentTransactionNotFoundException(String gatewayOrderId) {
        super("No payment transaction found for gateway order " + gatewayOrderId + ".");
    }
}
