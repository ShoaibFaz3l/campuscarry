package com.campuscarry.user.mapper;

import com.campuscarry.trust.entity.TrustScore;
import com.campuscarry.user.dto.PublicProfileResponse;
import com.campuscarry.user.dto.UserProfileResponse;
import com.campuscarry.user.entity.User;
import com.campuscarry.user.entity.VerificationStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Hand-written rather than MapStruct-generated: the target DTOs merge fields
 * from three independent sources (User, TrustScore, latest VerificationStatus)
 * with several nullability branches, which reads more clearly as plain code
 * than as a web of MapStruct expression strings.
 */
@Component
public class UserMapper {

    public UserProfileResponse toProfileResponse(User user, TrustScore trustScore, VerificationStatus verificationStatus) {
        return new UserProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getPhone(),
                user.getFullName(),
                user.getCampusId(),
                user.getStudentIdNumber(),
                user.getAvatarUrl(),
                user.isEmailVerified(),
                user.isPhoneVerified(),
                user.getAccountStatus(),
                verificationStatus,
                toRoleNames(user),
                trustScore != null ? trustScore.getScore() : BigDecimal.ZERO,
                trustScore != null ? trustScore.getTotalTasksCompleted() : 0,
                trustScore != null ? trustScore.getTotalTasksCancelled() : 0,
                trustScore != null ? trustScore.getAverageRating() : null,
                user.getWalletBalance() != null ? user.getWalletBalance() : BigDecimal.ZERO,
                user.getUpiId(),
                user.getBankAccountNumber(),
                user.getBankIfsc(),
                user.getAccountHolderName(),
                user.isAutoPayoutEnabled(),
                user.getCreatedAt()
        );
    }

    public PublicProfileResponse toPublicProfileResponse(User user, TrustScore trustScore, VerificationStatus verificationStatus) {
        return new PublicProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getAvatarUrl(),
                user.getCampusId(),
                verificationStatus,
                trustScore != null ? trustScore.getScore() : BigDecimal.ZERO,
                trustScore != null ? trustScore.getTotalTasksCompleted() : 0,
                trustScore != null ? trustScore.getAverageRating() : null,
                user.getCreatedAt()
        );
    }

    private Set<String> toRoleNames(User user) {
        return user.getRoles().stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toSet());
    }
}
