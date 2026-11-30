package com.campuscarry.task.controller;

import com.campuscarry.auth.security.CustomUserDetails;
import com.campuscarry.handover.dto.GenerateOtpResponse;
import com.campuscarry.handover.dto.VerifyOtpRequest;
import com.campuscarry.handover.service.HandoverOtpService;
import com.campuscarry.purchase.dto.PurchaseReceiptResponse;
import com.campuscarry.purchase.service.PurchaseReceiptService;
import com.campuscarry.task.dto.TaskProgressResponse;
import com.campuscarry.task.service.TaskLifecycleService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/tasks")
public class TaskController {

    private final TaskLifecycleService taskLifecycleService;
    private final PurchaseReceiptService purchaseReceiptService;
    private final HandoverOtpService handoverOtpService;

    public TaskController(TaskLifecycleService taskLifecycleService,
                           PurchaseReceiptService purchaseReceiptService,
                           HandoverOtpService handoverOtpService) {
        this.taskLifecycleService = taskLifecycleService;
        this.purchaseReceiptService = purchaseReceiptService;
        this.handoverOtpService = handoverOtpService;
    }

    @GetMapping("/mine/requester")
    public ResponseEntity<List<TaskProgressResponse>> myTasksAsRequester(
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(taskLifecycleService.getMyTasksAsRequester(principal.getId()));
    }

    @GetMapping("/mine/helper")
    public ResponseEntity<List<TaskProgressResponse>> myTasksAsHelper(
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(taskLifecycleService.getMyTasksAsHelper(principal.getId()));
    }

    @GetMapping("/{requestId}")
    public ResponseEntity<TaskProgressResponse> progress(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID requestId) {
        return ResponseEntity.ok(taskLifecycleService.getProgress(requestId, principal.getId()));
    }

    @PostMapping("/{requestId}/mark-purchased")
    public ResponseEntity<TaskProgressResponse> markPurchased(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID requestId) {
        return ResponseEntity.ok(taskLifecycleService.markPurchased(requestId, principal.getId()));
    }

    @PostMapping("/{requestId}/mark-in-transit")
    public ResponseEntity<TaskProgressResponse> markInTransit(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID requestId) {
        return ResponseEntity.ok(taskLifecycleService.markInTransit(requestId, principal.getId()));
    }

    @PostMapping("/{requestId}/mark-ready-for-handover")
    public ResponseEntity<TaskProgressResponse> markReadyForHandover(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID requestId) {
        return ResponseEntity.ok(taskLifecycleService.markReadyForHandover(requestId, principal.getId()));
    }

    // --- Purchase receipt (city purchase & bill upload) ---

    @PostMapping(value = "/{requestId}/receipt", consumes = "multipart/form-data")
    public ResponseEntity<PurchaseReceiptResponse> uploadReceipt(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID requestId,
            @RequestParam("actualAmount") BigDecimal actualAmount,
            @RequestParam(value = "shopName", required = false) String shopName,
            @RequestParam(value = "purchasedAt", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant purchasedAt,
            @RequestParam("receiptImage") MultipartFile receiptImage,
            @RequestParam(value = "productPhoto", required = false) MultipartFile productPhoto) {
        PurchaseReceiptResponse response = purchaseReceiptService.uploadReceipt(
                requestId, principal.getId(), actualAmount, shopName, purchasedAt, receiptImage, productPhoto);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{requestId}/receipt")
    public ResponseEntity<PurchaseReceiptResponse> getReceipt(@PathVariable UUID requestId) {
        return ResponseEntity.ok(purchaseReceiptService.getLatestReceipt(requestId));
    }

    // --- Handover OTP ---

    @PostMapping("/{requestId}/handover/generate-otp")
    public ResponseEntity<GenerateOtpResponse> generateOtp(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID requestId) {
        return ResponseEntity.ok(handoverOtpService.generateOtp(requestId, principal.getId()));
    }

    @PostMapping("/{requestId}/handover/verify-otp")
    public ResponseEntity<TaskProgressResponse> verifyOtp(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID requestId,
            @Valid @RequestBody VerifyOtpRequest request) {
        return ResponseEntity.ok(handoverOtpService.verifyOtp(requestId, principal.getId(), request.code()));
    }
}
