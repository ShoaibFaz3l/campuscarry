package com.campuscarry.dispute.controller;

import com.campuscarry.auth.security.CustomUserDetails;
import com.campuscarry.dispute.dto.DisputeEvidenceResponse;
import com.campuscarry.dispute.dto.DisputeResponse;
import com.campuscarry.dispute.dto.RaiseDisputeRequest;
import com.campuscarry.dispute.service.DisputeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
public class DisputeController {

    private final DisputeService disputeService;

    public DisputeController(DisputeService disputeService) {
        this.disputeService = disputeService;
    }

    @PostMapping("/tasks/{requestId}/disputes")
    public ResponseEntity<DisputeResponse> raise(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID requestId,
            @Valid @RequestBody RaiseDisputeRequest request) {
        DisputeResponse response = disputeService.raiseDispute(requestId, principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/disputes/{id}")
    public ResponseEntity<DisputeResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(disputeService.getById(id));
    }

    @PostMapping(value = "/disputes/{id}/evidence", consumes = "multipart/form-data")
    public ResponseEntity<DisputeEvidenceResponse> addEvidence(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "description", required = false) String description) {
        DisputeEvidenceResponse response = disputeService.addEvidence(id, principal.getId(), file, description);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
