package com.campuscarry.user.controller;

import com.campuscarry.auth.security.CustomUserDetails;
import com.campuscarry.user.dto.StudentVerificationRequest;
import com.campuscarry.user.dto.StudentVerificationResponse;
import com.campuscarry.user.dto.VerificationDecisionRequest;
import com.campuscarry.user.entity.VerificationStatus;
import com.campuscarry.user.service.StudentVerificationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
public class VerificationController {

    private final StudentVerificationService verificationService;

    public VerificationController(StudentVerificationService verificationService) {
        this.verificationService = verificationService;
    }

    // --- Student-facing ---

    @PostMapping(value = "/verifications", consumes = "multipart/form-data")
    public ResponseEntity<StudentVerificationResponse> submit(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestPart("campusName") String campusName,
            @RequestPart("idPhoto") MultipartFile idPhoto) {

        StudentVerificationRequest request = new StudentVerificationRequest(campusName);
        StudentVerificationResponse response = verificationService.submit(principal.getId(), request, idPhoto);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/verifications/me")
    public ResponseEntity<List<StudentVerificationResponse>> myHistory(
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(verificationService.getMyHistory(principal.getId()));
    }

    // --- Admin-facing (protected by SecurityConfig's /admin/** -> ROLE_ADMIN matcher) ---

    @GetMapping("/admin/verifications")
    public ResponseEntity<Page<StudentVerificationResponse>> listPending(
            @RequestParam(defaultValue = "PENDING") VerificationStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(verificationService.listByStatus(status, pageable));
    }

    @PostMapping("/admin/verifications/{verificationId}/decision")
    public ResponseEntity<StudentVerificationResponse> decide(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable UUID verificationId,
            @Valid @RequestBody VerificationDecisionRequest request) {
        return ResponseEntity.ok(verificationService.decide(verificationId, admin.getId(), request));
    }
}
