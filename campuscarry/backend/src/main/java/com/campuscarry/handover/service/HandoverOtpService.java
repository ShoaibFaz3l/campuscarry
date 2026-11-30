package com.campuscarry.handover.service;

import com.campuscarry.common.exception.ForbiddenException;
import com.campuscarry.common.exception.ResourceNotFoundException;
import com.campuscarry.handover.dto.GenerateOtpResponse;
import com.campuscarry.handover.entity.HandoverOtp;
import com.campuscarry.handover.entity.OtpStatus;
import com.campuscarry.handover.exception.InvalidOtpException;
import com.campuscarry.handover.exception.NoActiveOtpException;
import com.campuscarry.handover.exception.OtpAttemptsExceededException;
import com.campuscarry.handover.exception.OtpExpiredException;
import com.campuscarry.handover.repository.HandoverOtpRepository;
import com.campuscarry.notification.entity.NotificationType;
import com.campuscarry.notification.service.NotificationService;
import com.campuscarry.request.entity.Request;
import com.campuscarry.request.entity.RequestStatus;
import com.campuscarry.request.exception.InvalidRequestStateException;
import com.campuscarry.task.dto.TaskProgressResponse;
import com.campuscarry.task.entity.TaskAssignment;
import com.campuscarry.task.repository.TaskAssignmentRepository;
import com.campuscarry.task.service.TaskLifecycleService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class HandoverOtpService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Duration OTP_TTL = Duration.ofMinutes(30);
    private static final short MAX_ATTEMPTS = 3;

    private final HandoverOtpRepository handoverOtpRepository;
    private final TaskAssignmentRepository taskAssignmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final TaskLifecycleService taskLifecycleService;
    private final NotificationService notificationService;

    public HandoverOtpService(HandoverOtpRepository handoverOtpRepository,
                               TaskAssignmentRepository taskAssignmentRepository,
                               PasswordEncoder passwordEncoder,
                               TaskLifecycleService taskLifecycleService,
                               NotificationService notificationService) {
        this.handoverOtpRepository = handoverOtpRepository;
        this.taskAssignmentRepository = taskAssignmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.taskLifecycleService = taskLifecycleService;
        this.notificationService = notificationService;
    }

    /** Only the requester can call this, and only once the helper has marked READY_FOR_HANDOVER. */
    @Transactional
    public GenerateOtpResponse generateOtp(UUID requestId, UUID requesterId) {
        TaskAssignment assignment = getAssignment(requestId);
        Request request = assignment.getRequest();

        if (!request.isRequestedBy(requesterId)) {
            throw new ForbiddenException("Only the requester can generate a handover OTP.");
        }
        if (assignment.getStatus() != RequestStatus.READY_FOR_HANDOVER) {
            throw new InvalidRequestStateException(assignment.getStatus(), "issued a handover OTP");
        }

        // Invalidate any still-active prior OTP before issuing a fresh one.
        handoverOtpRepository
                .findFirstByTaskAssignmentIdAndStatusOrderByCreatedAtDesc(assignment.getId(), OtpStatus.ACTIVE)
                .ifPresent(existing -> {
                    existing.setStatus(OtpStatus.INVALIDATED);
                    handoverOtpRepository.save(existing);
                });

        String code = generateSixDigitCode();
        Instant expiresAt = Instant.now().plus(OTP_TTL);

        HandoverOtp otp = HandoverOtp.builder()
                .taskAssignment(assignment)
                .otpCodeHash(passwordEncoder.encode(code))
                .status(OtpStatus.ACTIVE)
                .attempts((short) 0)
                .maxAttempts(MAX_ATTEMPTS)
                .expiresAt(expiresAt)
                .build();
        HandoverOtp saved = handoverOtpRepository.save(otp);

        notificationService.notify(
                request.getRequester(),
                NotificationType.OTP_GENERATED,
                "Handover OTP generated",
                "Share this code with your helper only after inspecting the item. It expires in 30 minutes.",
                "REQUEST",
                requestId
        );

        return new GenerateOtpResponse(saved.getId(), code, expiresAt, MAX_ATTEMPTS);
    }

    /**
     * Only the assigned helper can call this. On a correct match: marks the
     * OTP VERIFIED, completes the handover (COMPLETED + escrow release via
     * {@link TaskLifecycleService#completeHandoverAfterOtpVerified}), and
     * notifies both parties that funds have settled.
     */
    @Transactional
    public TaskProgressResponse verifyOtp(UUID requestId, UUID helperId, String code) {
        TaskAssignment assignment = getAssignment(requestId);
        if (!assignment.isHelper(helperId)) {
            throw new ForbiddenException("Only the assigned helper can verify the handover OTP.");
        }

        HandoverOtp otp = handoverOtpRepository
                .findFirstByTaskAssignmentIdAndStatusOrderByCreatedAtDesc(assignment.getId(), OtpStatus.ACTIVE)
                .orElseThrow(NoActiveOtpException::new);

        if (otp.isExpired()) {
            otp.setStatus(OtpStatus.EXPIRED);
            handoverOtpRepository.save(otp);
            throw new OtpExpiredException();
        }
        if (otp.getAttempts() >= otp.getMaxAttempts()) {
            otp.setStatus(OtpStatus.INVALIDATED);
            handoverOtpRepository.save(otp);
            throw new OtpAttemptsExceededException();
        }

        if (!passwordEncoder.matches(code, otp.getOtpCodeHash())) {
            otp.setAttempts((short) (otp.getAttempts() + 1));
            if (otp.getAttempts() >= otp.getMaxAttempts()) {
                otp.setStatus(OtpStatus.INVALIDATED);
            }
            handoverOtpRepository.save(otp);
            throw new InvalidOtpException(otp.getMaxAttempts() - otp.getAttempts());
        }

        otp.setStatus(OtpStatus.VERIFIED);
        otp.setVerifiedAt(Instant.now());
        handoverOtpRepository.save(otp);

        TaskProgressResponse response = taskLifecycleService.completeHandoverAfterOtpVerified(requestId, helperId);

        Request request = assignment.getRequest();
        notificationService.notify(
                request.getRequester(),
                NotificationType.PAYOUT_RELEASED,
                "Payout released",
                "Handover confirmed — the full amount has been released to your helper.",
                "REQUEST",
                requestId
        );
        notificationService.notify(
                assignment.getHelper(),
                NotificationType.PAYOUT_RELEASED,
                "Payment received!",
                "Your payout of " + request.getCurrency() + " " + request.getTotalAmount()
                        + " has been credited to your wallet.",
                "REQUEST",
                requestId
        );

        return response;
    }

    private TaskAssignment getAssignment(UUID requestId) {
        return taskAssignmentRepository.findFirstByRequestIdOrderByCreatedAtDesc(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No task assignment found for request " + requestId + "."));
    }

    private String generateSixDigitCode() {
        int number = RANDOM.nextInt(1_000_000);
        return String.format("%06d", number);
    }
}
