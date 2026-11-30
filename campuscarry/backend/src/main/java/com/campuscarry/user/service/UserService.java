package com.campuscarry.user.service;

import com.campuscarry.common.exception.ResourceNotFoundException;
import com.campuscarry.trust.entity.TrustScore;
import com.campuscarry.trust.repository.TrustScoreRepository;
import com.campuscarry.user.dto.PublicProfileResponse;
import com.campuscarry.user.dto.UpdateProfileRequest;
import com.campuscarry.user.dto.UserProfileResponse;
import com.campuscarry.user.entity.User;
import com.campuscarry.user.entity.VerificationStatus;
import com.campuscarry.user.mapper.UserMapper;
import com.campuscarry.user.repository.StudentVerificationRepository;
import com.campuscarry.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final TrustScoreRepository trustScoreRepository;
    private final StudentVerificationRepository studentVerificationRepository;
    private final UserMapper userMapper;

    public UserService(UserRepository userRepository,
                        TrustScoreRepository trustScoreRepository,
                        StudentVerificationRepository studentVerificationRepository,
                        UserMapper userMapper) {
        this.userRepository = userRepository;
        this.trustScoreRepository = trustScoreRepository;
        this.studentVerificationRepository = studentVerificationRepository;
        this.userMapper = userMapper;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getMyProfile(UUID userId) {
        User user = userRepository.findWithRolesById(userId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", userId));
        return buildProfileResponse(user);
    }

    @Transactional(readOnly = true)
    public PublicProfileResponse getPublicProfile(UUID userId) {
        User user = userRepository.findWithRolesById(userId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", userId));

        TrustScore trustScore = trustScoreRepository.findByUserId(userId).orElse(null);
        VerificationStatus latestStatus = studentVerificationRepository
                .findFirstByUserIdOrderBySubmittedAtDesc(userId)
                .map(v -> v.getVerificationStatus())
                .orElse(null);

        return userMapper.toPublicProfileResponse(user, trustScore, latestStatus);
    }

    @Transactional
    public UserProfileResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = userRepository.findWithRolesById(userId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", userId));

        if (StringUtils.hasText(request.fullName())) {
            user.setFullName(request.fullName().trim());
        }
        if (StringUtils.hasText(request.phone())) {
            user.setPhone(request.phone().trim());
            user.setPhoneVerified(false); // changing phone invalidates prior verification
        }
        if (StringUtils.hasText(request.campusId())) {
            user.setCampusId(request.campusId().trim());
        }
        if (StringUtils.hasText(request.avatarUrl())) {
            user.setAvatarUrl(request.avatarUrl().trim());
        }
        if (request.upiId() != null) {
            user.setUpiId(request.upiId().trim());
        }
        if (request.bankAccountNumber() != null) {
            user.setBankAccountNumber(request.bankAccountNumber().trim());
        }
        if (request.bankIfsc() != null) {
            user.setBankIfsc(request.bankIfsc().trim().toUpperCase());
        }
        if (request.accountHolderName() != null) {
            user.setAccountHolderName(request.accountHolderName().trim());
        }
        if (request.autoPayoutEnabled() != null) {
            user.setAutoPayoutEnabled(request.autoPayoutEnabled());
        }

        User saved = userRepository.save(user);
        return buildProfileResponse(saved);
    }

    /** Shared by {@link com.campuscarry.auth.service.AuthService} to avoid a duplicate lookup after login/register. */
    @Transactional(readOnly = true)
    public UserProfileResponse buildProfileResponse(User user) {
        TrustScore trustScore = trustScoreRepository.findByUserId(user.getId()).orElse(null);
        VerificationStatus latestStatus = studentVerificationRepository
                .findFirstByUserIdOrderBySubmittedAtDesc(user.getId())
                .map(v -> v.getVerificationStatus())
                .orElse(null);

        return userMapper.toProfileResponse(user, trustScore, latestStatus);
    }
}
