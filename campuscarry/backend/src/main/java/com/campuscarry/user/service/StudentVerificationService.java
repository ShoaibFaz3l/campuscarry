package com.campuscarry.user.service;

import com.campuscarry.common.exception.BadRequestException;
import com.campuscarry.common.exception.ConflictException;
import com.campuscarry.common.exception.ResourceNotFoundException;
import com.campuscarry.common.storage.FileStorageService;
import com.campuscarry.config.AppProperties;
import com.campuscarry.trust.service.TrustScoreService;
import com.campuscarry.user.dto.StudentVerificationRequest;
import com.campuscarry.user.dto.StudentVerificationResponse;
import com.campuscarry.user.dto.VerificationDecisionRequest;
import com.campuscarry.user.entity.StudentVerification;
import com.campuscarry.user.entity.User;
import com.campuscarry.user.entity.VerificationStatus;
import com.campuscarry.user.mapper.StudentVerificationMapper;
import com.campuscarry.user.repository.StudentVerificationRepository;
import com.campuscarry.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class StudentVerificationService {

    private final StudentVerificationRepository verificationRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final StudentVerificationMapper verificationMapper;
    private final AppProperties.Storage storageProperties;
    private final TrustScoreService trustScoreService;

    public StudentVerificationService(StudentVerificationRepository verificationRepository,
                                       UserRepository userRepository,
                                       FileStorageService fileStorageService,
                                       StudentVerificationMapper verificationMapper,
                                       AppProperties.Storage storageProperties,
                                       TrustScoreService trustScoreService) {
        this.verificationRepository = verificationRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.verificationMapper = verificationMapper;
        this.storageProperties = storageProperties;
        this.trustScoreService = trustScoreService;
    }

    /**
     * Submits a new verification request with a freshly uploaded student ID
     * photo. Rejects a new submission while one is already PENDING, since
     * that would just orphan the earlier upload.
     */
    @Transactional
    public StudentVerificationResponse submit(UUID userId, StudentVerificationRequest request, MultipartFile idPhoto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", userId));

        if (verificationRepository.existsByUserIdAndVerificationStatus(userId, VerificationStatus.PENDING)) {
            throw new ConflictException("VERIFICATION_ALREADY_PENDING",
                    "You already have a verification request pending review.");
        }
        if (idPhoto == null || idPhoto.isEmpty()) {
            throw new BadRequestException("A photo of your student ID is required.");
        }

        String photoUrl = fileStorageService.storeImage(
                idPhoto,
                storageProperties.getStudentIdDir(),
                storageProperties.getPublicBaseUrl() + "/student-ids");

        StudentVerification verification = StudentVerification.builder()
                .user(user)
                .campusName(request.campusName().trim())
                .studentIdDocumentUrl(photoUrl)
                .verificationStatus(VerificationStatus.PENDING)
                .build();

        StudentVerification saved = verificationRepository.save(verification);
        return verificationMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<StudentVerificationResponse> getMyHistory(UUID userId) {
        return verificationRepository.findAllByUserIdOrderBySubmittedAtDesc(userId).stream()
                .map(verificationMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<StudentVerificationResponse> listByStatus(VerificationStatus status, Pageable pageable) {
        return verificationRepository.findAllByVerificationStatus(status, pageable)
                .map(verificationMapper::toResponse);
    }

    /** Admin decision: VERIFIED, REJECTED, or SUSPENDED (pulling back a prior approval). */
    @Transactional
    public StudentVerificationResponse decide(UUID verificationId, UUID adminId, VerificationDecisionRequest request) {
        StudentVerification verification = verificationRepository.findById(verificationId)
                .orElseThrow(() -> ResourceNotFoundException.of("StudentVerification", verificationId));

        if (request.decision() == VerificationStatus.REJECTED
                && !org.springframework.util.StringUtils.hasText(request.rejectionReason())) {
            throw new BadRequestException("A rejection reason is required when rejecting a verification.");
        }

        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", adminId));

        verification.setVerificationStatus(request.decision());
        verification.setVerifiedBy(admin);
        verification.setVerifiedAt(Instant.now());
        verification.setRejectionReason(
                request.decision() == VerificationStatus.REJECTED ? request.rejectionReason() : null);

        StudentVerification saved = verificationRepository.save(verification);
        trustScoreService.recalculate(verification.getUser());
        return verificationMapper.toResponse(saved);
    }
}
