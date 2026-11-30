package com.campuscarry.request.controller;

import com.campuscarry.auth.security.CustomUserDetails;
import com.campuscarry.payment.dto.CheckoutResponse;
import com.campuscarry.payment.service.PaymentTransactionService;
import com.campuscarry.request.dto.CancelRequestRequest;
import com.campuscarry.request.dto.CreateRequestRequest;
import com.campuscarry.request.dto.RequestDetailResponse;
import com.campuscarry.request.dto.RequestSummaryResponse;
import com.campuscarry.request.dto.RequestUrgency;
import com.campuscarry.request.service.RequestService;
import com.campuscarry.task.service.TaskLifecycleService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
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

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/requests")
public class RequestController {

    private final RequestService requestService;
    private final PaymentTransactionService paymentTransactionService;
    private final TaskLifecycleService taskLifecycleService;

    public RequestController(RequestService requestService,
                              PaymentTransactionService paymentTransactionService,
                              TaskLifecycleService taskLifecycleService) {
        this.requestService = requestService;
        this.paymentTransactionService = paymentTransactionService;
        this.taskLifecycleService = taskLifecycleService;
    }

    @PostMapping
    public ResponseEntity<RequestDetailResponse> create(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody CreateRequestRequest request) {
        RequestDetailResponse response = requestService.createRequest(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<Page<RequestSummaryResponse>> feed(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(required = false) BigDecimal minReward,
            @RequestParam(required = false) BigDecimal maxTotal,
            @RequestParam(required = false, defaultValue = "ANYTIME") RequestUrgency urgency,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<RequestSummaryResponse> feed =
                requestService.getFeed(keyword, categoryId, minReward, maxTotal, urgency, pageable);
        return ResponseEntity.ok(feed);
    }

    @GetMapping("/{id}")
    public ResponseEntity<RequestDetailResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(requestService.getById(id));
    }

    /** Requester prepays here — the request moves PENDING_PAYMENT -> OPEN only once the escrow hold is confirmed. */
    @PostMapping("/{id}/checkout")
    public ResponseEntity<CheckoutResponse> checkout(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID id) {
        return ResponseEntity.ok(paymentTransactionService.checkout(id, principal.getId()));
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<RequestDetailResponse> accept(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID id) {
        return ResponseEntity.ok(requestService.acceptRequest(id, principal.getId()));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<RequestDetailResponse> cancel(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) CancelRequestRequest request) {
        boolean isAdmin = principal.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        CancelRequestRequest body = request != null ? request : new CancelRequestRequest(null);
        return ResponseEntity.ok(taskLifecycleService.cancelTask(id, principal.getId(), isAdmin, body.reason()));
    }
}
