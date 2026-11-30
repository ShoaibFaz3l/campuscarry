package com.campuscarry.admin.controller;

import com.campuscarry.admin.dto.AdminMetricsResponse;
import com.campuscarry.admin.dto.AdminUserSummaryResponse;
import com.campuscarry.admin.service.AdminService;
import com.campuscarry.auth.security.CustomUserDetails;
import com.campuscarry.dispute.dto.DisputeResponse;
import com.campuscarry.dispute.dto.ResolveDisputeRequest;
import com.campuscarry.dispute.entity.DisputeStatus;
import com.campuscarry.dispute.service.DisputeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * All endpoints here resolve under the servlet context-path plus
 * {@code /admin/**}, which {@link com.campuscarry.config.SecurityConfig}
 * restricts to {@code ROLE_ADMIN}. Verification review
 * ({@code GET /admin/verifications}, {@code POST /admin/verifications/{id}/decision})
 * already lives on {@code VerificationController} from Phase 1 — not
 * duplicated here.
 */
@RestController
@RequestMapping("/admin")
public class AdminController {

    private final AdminService adminService;
    private final DisputeService disputeService;

    public AdminController(AdminService adminService, DisputeService disputeService) {
        this.adminService = adminService;
        this.disputeService = disputeService;
    }

    @GetMapping("/metrics")
    public ResponseEntity<AdminMetricsResponse> metrics() {
        return ResponseEntity.ok(adminService.getMetrics());
    }

    @GetMapping("/users")
    public ResponseEntity<Page<AdminUserSummaryResponse>> listUsers(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(adminService.listUsers(pageable));
    }

    @PostMapping("/users/{id}/suspend")
    public ResponseEntity<AdminUserSummaryResponse> suspendUser(@PathVariable UUID id) {
        return ResponseEntity.ok(adminService.suspendUser(id));
    }

    @PostMapping("/users/{id}/activate")
    public ResponseEntity<AdminUserSummaryResponse> activateUser(@PathVariable UUID id) {
        return ResponseEntity.ok(adminService.activateUser(id));
    }

    @GetMapping("/disputes")
    public ResponseEntity<Page<DisputeResponse>> listDisputes(
            @RequestParam(defaultValue = "OPEN") DisputeStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(disputeService.listByStatus(status, pageable));
    }

    @PostMapping("/disputes/{id}/resolve")
    public ResponseEntity<DisputeResponse> resolveDispute(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody ResolveDisputeRequest request) {
        return ResponseEntity.ok(disputeService.resolve(id, principal.getId(), request));
    }
}
