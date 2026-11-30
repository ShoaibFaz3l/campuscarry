package com.campuscarry.trust.service;

import com.campuscarry.trust.entity.TrustScore;
import com.campuscarry.trust.repository.TrustScoreRepository;
import com.campuscarry.user.entity.User;
import com.campuscarry.user.entity.VerificationStatus;
import com.campuscarry.user.repository.StudentVerificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/**
 * Recomputes a user's trust score from scratch on every call, rather than
 * accumulating deltas — this keeps the score a pure function of current
 * state (verification status, completed/cancelled task counts, average
 * rating, disputes lost) instead of drifting from event-ordering bugs.
 * <p>
 * Formula (clamped to [0, 100]):
 * <pre>
 *   30                                  baseline for having an account
 *   + 20                                if student-verified
 *   + 5  x completedTasks
 *   + 4  x averageRating (0 if no ratings yet — 5 stars maxes this term at 20)
 *   - 15 x disputesLost
 *   - 5  x cancellations
 * </pre>
 * A brand-new, unverified user with no history scores 30; a verified user
 * with a clean, well-reviewed track record climbs toward 100.
 */
@Service
public class TrustScoreService {

    private static final BigDecimal BASELINE = BigDecimal.valueOf(30);
    private static final BigDecimal VERIFIED_BONUS = BigDecimal.valueOf(20);
    private static final BigDecimal PER_COMPLETED_TASK = BigDecimal.valueOf(5);
    private static final BigDecimal PER_RATING_STAR = BigDecimal.valueOf(4);
    private static final BigDecimal PER_DISPUTE_LOST = BigDecimal.valueOf(15);
    private static final BigDecimal PER_CANCELLATION = BigDecimal.valueOf(5);
    private static final BigDecimal MIN_SCORE = BigDecimal.ZERO;
    private static final BigDecimal MAX_SCORE = BigDecimal.valueOf(100);

    private final TrustScoreRepository trustScoreRepository;
    private final StudentVerificationRepository verificationRepository;

    public TrustScoreService(TrustScoreRepository trustScoreRepository,
                              StudentVerificationRepository verificationRepository) {
        this.trustScoreRepository = trustScoreRepository;
        this.verificationRepository = verificationRepository;
    }

    /** Recalculates and persists {@code user}'s score from its current counters. Returns the new score. */
    @Transactional
    public BigDecimal recalculate(User user) {
        TrustScore trustScore = trustScoreRepository.findByUserId(user.getId())
                .orElseGet(() -> TrustScore.builder().user(user).build());

        boolean verified = verificationRepository.findFirstByUserIdOrderBySubmittedAtDesc(user.getId())
                .map(v -> v.getVerificationStatus() == VerificationStatus.VERIFIED)
                .orElse(false);

        BigDecimal score = BASELINE
                .add(verified ? VERIFIED_BONUS : BigDecimal.ZERO)
                .add(PER_COMPLETED_TASK.multiply(BigDecimal.valueOf(trustScore.getTotalTasksCompleted())))
                .add(ratingContribution(trustScore.getAverageRating()))
                .subtract(PER_DISPUTE_LOST.multiply(BigDecimal.valueOf(trustScore.getTotalDisputesLost())))
                .subtract(PER_CANCELLATION.multiply(BigDecimal.valueOf(trustScore.getTotalTasksCancelled())));

        score = score.max(MIN_SCORE).min(MAX_SCORE).setScale(2, RoundingMode.HALF_UP);

        trustScore.setScore(score);
        trustScore.setLastUpdatedAt(Instant.now());
        trustScoreRepository.save(trustScore);

        return score;
    }

    /** Increments the completed-task counter and recalculates. Called on OTP-verified handover. */
    @Transactional
    public void recordTaskCompleted(User user) {
        TrustScore trustScore = trustScoreRepository.findByUserId(user.getId())
                .orElseGet(() -> TrustScore.builder().user(user).build());
        trustScore.setTotalTasksCompleted(trustScore.getTotalTasksCompleted() + 1);
        trustScoreRepository.save(trustScore);
        recalculate(user);
    }

    /** Increments the cancellation counter and recalculates. Called when an already-accepted task is cancelled. */
    @Transactional
    public void recordTaskCancelled(User user) {
        TrustScore trustScore = trustScoreRepository.findByUserId(user.getId())
                .orElseGet(() -> TrustScore.builder().user(user).build());
        trustScore.setTotalTasksCancelled(trustScore.getTotalTasksCancelled() + 1);
        trustScoreRepository.save(trustScore);
        recalculate(user);
    }

    /** Increments the disputes-lost counter and recalculates. Called when an admin resolves a dispute against this user. */
    @Transactional
    public void recordDisputeLost(User user) {
        TrustScore trustScore = trustScoreRepository.findByUserId(user.getId())
                .orElseGet(() -> TrustScore.builder().user(user).build());
        trustScore.setTotalDisputesLost(trustScore.getTotalDisputesLost() + 1);
        trustScoreRepository.save(trustScore);
        recalculate(user);
    }

    /** Recomputes and stores the running average rating, then recalculates the trust score. */
    @Transactional
    public void recordNewRating(User ratedUser, BigDecimal newAverageRating) {
        TrustScore trustScore = trustScoreRepository.findByUserId(ratedUser.getId())
                .orElseGet(() -> TrustScore.builder().user(ratedUser).build());
        trustScore.setAverageRating(newAverageRating);
        trustScoreRepository.save(trustScore);
        recalculate(ratedUser);
    }

    private BigDecimal ratingContribution(BigDecimal averageRating) {
        if (averageRating == null) {
            return BigDecimal.ZERO;
        }
        return PER_RATING_STAR.multiply(averageRating);
    }
}
