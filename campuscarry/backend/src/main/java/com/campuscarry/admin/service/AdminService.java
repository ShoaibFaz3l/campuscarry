package com.campuscarry.admin.service;

import com.campuscarry.admin.dto.AdminMetricsResponse;
import com.campuscarry.admin.dto.AdminUserSummaryResponse;
import com.campuscarry.common.exception.ResourceNotFoundException;
import com.campuscarry.dispute.entity.DisputeStatus;
import com.campuscarry.dispute.repository.DisputeRepository;
import com.campuscarry.request.entity.RequestStatus;
import com.campuscarry.request.repository.RequestRepository;
import com.campuscarry.trust.repository.TrustScoreRepository;
import com.campuscarry.user.entity.User;
import com.campuscarry.user.entity.VerificationStatus;
import com.campuscarry.user.repository.StudentVerificationRepository;
import com.campuscarry.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private static final Set<RequestStatus> ACTIVE_STATUSES = EnumSet.of(
            RequestStatus.OPEN, RequestStatus.ACCEPTED, RequestStatus.PURCHASED,
            RequestStatus.IN_TRANSIT, RequestStatus.READY_FOR_HANDOVER);

    private static final Set<DisputeStatus> OPEN_DISPUTE_STATUSES = EnumSet.of(
            DisputeStatus.OPEN, DisputeStatus.UNDER_REVIEW);

    private final UserRepository userRepository;
    private final RequestRepository requestRepository;
    private final DisputeRepository disputeRepository;
    private final TrustScoreRepository trustScoreRepository;
    private final StudentVerificationRepository verificationRepository;

    public AdminService(UserRepository userRepository,
                         RequestRepository requestRepository,
                         DisputeRepository disputeRepository,
                         TrustScoreRepository trustScoreRepository,
                         StudentVerificationRepository verificationRepository) {
        this.userRepository = userRepository;
        this.requestRepository = requestRepository;
        this.disputeRepository = disputeRepository;
        this.trustScoreRepository = trustScoreRepository;
        this.verificationRepository = verificationRepository;
    }

    @Transactional(readOnly = true)
    public AdminMetricsResponse getMetrics() {
        long totalUsers = userRepository.count();
        long activeRequests = requestRepository.countByStatusIn(ACTIVE_STATUSES);
        long completedTasksCount = requestRepository.countByStatus(RequestStatus.COMPLETED);
        BigDecimal completedVolume = requestRepository.sumTotalAmountForCompleted();
        long openDisputes = disputeRepository.countByStatusIn(OPEN_DISPUTE_STATUSES);
        long pendingVerifications = verificationRepository
                .findAllByVerificationStatus(VerificationStatus.PENDING, Pageable.unpaged())
                .getTotalElements();

        return new AdminMetricsResponse(
                totalUsers, activeRequests, completedTasksCount, completedVolume, openDisputes, pendingVerifications);
    }

    @Transactional(readOnly = true)
    public Page<AdminUserSummaryResponse> listUsers(Pageable pageable) {
        return userRepository.findAllByOrderByCreatedAtDesc(pageable).map(this::toSummary);
    }

    @Transactional
    public AdminUserSummaryResponse suspendUser(UUID userId) {
        User user = userRepository.findWithRolesById(userId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", userId));
        user.setActive(false);
        return toSummary(userRepository.save(user));
    }

    @Transactional
    public AdminUserSummaryResponse activateUser(UUID userId) {
        User user = userRepository.findWithRolesById(userId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", userId));
        user.setActive(true);
        return toSummary(userRepository.save(user));
    }

    private AdminUserSummaryResponse toSummary(User user) {
        BigDecimal trustScore = trustScoreRepository.findByUserId(user.getId())
                .map(ts -> ts.getScore())
                .orElse(BigDecimal.ZERO);

        Set<String> roleNames = user.getRoles().stream()
                .map(r -> r.getName().name())
                .collect(Collectors.toSet());

        return new AdminUserSummaryResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                roleNames,
                user.getAccountStatus(),
                user.isActive(),
                trustScore,
                user.getWalletBalance(),
                user.getCreatedAt()
        );
    }
}
