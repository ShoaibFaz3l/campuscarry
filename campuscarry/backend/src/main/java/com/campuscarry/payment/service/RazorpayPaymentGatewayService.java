package com.campuscarry.payment.service;

import com.campuscarry.config.RazorpayConfig;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.Utils;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

@Service
public class RazorpayPaymentGatewayService {

    private static final Logger log = LoggerFactory.getLogger(RazorpayPaymentGatewayService.class);

    private final RazorpayConfig razorpayConfig;
    private final SandboxPaymentGatewayService sandboxGateway;

    public RazorpayPaymentGatewayService(RazorpayConfig razorpayConfig,
                                          SandboxPaymentGatewayService sandboxGateway) {
        this.razorpayConfig = razorpayConfig;
        this.sandboxGateway = sandboxGateway;
    }

    public boolean isRazorpayConfigured() {
        return razorpayConfig.isConfigured();
    }

    public String getKeyId() {
        return razorpayConfig.getKeyId();
    }

    public RazorpayOrderResult createOrder(BigDecimal amount, String currency, String requestIdStr) {
        if (!razorpayConfig.isConfigured()) {
            log.info("Razorpay keys not configured; using sandbox gateway for order creation.");
            var sandboxOrder = sandboxGateway.createOrder(amount, currency, "request:" + requestIdStr);
            return new RazorpayOrderResult(sandboxOrder.gatewayOrderId(), amount, currency, false, "SANDBOX");
        }

        try {
            RazorpayClient razorpayClient = new RazorpayClient(razorpayConfig.getKeyId(), razorpayConfig.getKeySecret());

            // Convert amount to paise (e.g. 39.87 -> 3987 paise)
            long amountInPaise = amount.multiply(BigDecimal.valueOf(100)).longValue();

            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", amountInPaise);
            orderRequest.put("currency", currency != null ? currency : "INR");
            orderRequest.put("receipt", "req_" + (requestIdStr.length() > 20 ? requestIdStr.substring(0, 20) : requestIdStr));
            
            JSONObject notes = new JSONObject();
            notes.put("request_id", requestIdStr);
            notes.put("platform", "CampusCarry");
            orderRequest.put("notes", notes);

            Order order = razorpayClient.orders.create(orderRequest);
            String orderId = order.get("id");
            log.info("Created real Razorpay order {} for request {} with amount {} paise", orderId, requestIdStr, amountInPaise);

            return new RazorpayOrderResult(orderId, amount, currency, true, "RAZORPAY");

        } catch (Exception e) {
            log.error("Failed to create Razorpay order for request {}, falling back to sandbox: {}", requestIdStr, e.getMessage(), e);
            var sandboxOrder = sandboxGateway.createOrder(amount, currency, "request:" + requestIdStr);
            return new RazorpayOrderResult(sandboxOrder.gatewayOrderId(), amount, currency, false, "SANDBOX");
        }
    }

    public boolean verifyPaymentSignature(String razorpayOrderId, String razorpayPaymentId, String razorpaySignature) {
        if (!razorpayConfig.isConfigured()) {
            log.warn("Razorpay not configured during signature verification; accepting sandbox simulation call.");
            return true;
        }

        try {
            JSONObject options = new JSONObject();
            options.put("razorpay_order_id", razorpayOrderId);
            options.put("razorpay_payment_id", razorpayPaymentId);
            options.put("razorpay_signature", razorpaySignature);

            boolean isValid = Utils.verifyPaymentSignature(options, razorpayConfig.getKeySecret());
            if (isValid) {
                log.info("Razorpay signature verified successfully for order {} and payment {}", razorpayOrderId, razorpayPaymentId);
            } else {
                log.error("Razorpay signature verification FAILED for order {} and payment {}", razorpayOrderId, razorpayPaymentId);
            }
            return isValid;
        } catch (Exception e) {
            log.error("Error verifying Razorpay signature for order {}: {}", razorpayOrderId, e.getMessage(), e);
            // Fallback manual HMAC-SHA256 check
            return verifyHmacSha256(razorpayOrderId + "|" + razorpayPaymentId, razorpaySignature, razorpayConfig.getKeySecret());
        }
    }

    public boolean verifyWebhookSignature(String payload, String signatureHeader) {
        String secret = razorpayConfig.getWebhookSecret();
        if (secret == null || secret.trim().isEmpty()) {
            secret = razorpayConfig.getKeySecret();
        }
        if (secret == null || secret.trim().isEmpty()) {
            return true;
        }
        try {
            return Utils.verifyWebhookSignature(payload, signatureHeader, secret);
        } catch (Exception e) {
            log.error("Failed to verify Razorpay webhook signature: {}", e.getMessage());
            return verifyHmacSha256(payload, signatureHeader, secret);
        }
    }

    private boolean verifyHmacSha256(String data, String expectedSignature, String secret) {
        try {
            Mac sha256Hmac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            sha256Hmac.init(secretKey);
            byte[] hash = sha256Hmac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString().equalsIgnoreCase(expectedSignature);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            log.error("HMAC SHA256 calculation failed", e);
            return false;
        }
    }

    public record RazorpayOrderResult(
            String gatewayOrderId,
            BigDecimal amount,
            String currency,
            boolean isRealRazorpay,
            String provider
    ) {}
}
