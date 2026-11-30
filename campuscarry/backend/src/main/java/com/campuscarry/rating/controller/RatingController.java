package com.campuscarry.rating.controller;

import com.campuscarry.auth.security.CustomUserDetails;
import com.campuscarry.rating.dto.RatingResponse;
import com.campuscarry.rating.dto.SubmitRatingRequest;
import com.campuscarry.rating.dto.TaskRatingStatus;
import com.campuscarry.rating.service.RatingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/tasks/{requestId}/ratings")
public class RatingController {

    private final RatingService ratingService;

    public RatingController(RatingService ratingService) {
        this.ratingService = ratingService;
    }

    @GetMapping("/status")
    public ResponseEntity<TaskRatingStatus> status(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID requestId) {
        return ResponseEntity.ok(ratingService.getRatingStatus(requestId, principal.getId()));
    }

    @PostMapping
    public ResponseEntity<RatingResponse> submit(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID requestId,
            @Valid @RequestBody SubmitRatingRequest request) {
        RatingResponse response = ratingService.submitRating(requestId, principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
