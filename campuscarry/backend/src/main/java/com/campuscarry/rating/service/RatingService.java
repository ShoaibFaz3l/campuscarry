package com.campuscarry.rating.service;

import com.campuscarry.common.exception.ForbiddenException;
import com.campuscarry.common.exception.ResourceNotFoundException;
import com.campuscarry.rating.dto.RatingResponse;
import com.campuscarry.rating.dto.SubmitRatingRequest;
import com.campuscarry.rating.dto.TaskRatingStatus;
import com.campuscarry.rating.entity.Rating;
import com.campuscarry.rating.exception.AlreadyRatedException;
import com.campuscarry.rating.exception.TaskNotRatableException;
import com.campuscarry.rating.repository.RatingRepository;
import com.campuscarry.request.entity.RequestStatus;
import com.campuscarry.task.entity.TaskAssignment;
import com.campuscarry.task.repository.TaskAssignmentRepository;
import com.campuscarry.trust.service.TrustScoreService;
import com.campuscarry.user.entity.User;
import com.campuscarry.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
public class RatingService {

    private final RatingRepository ratingRepository;
    private final TaskAssignmentRepository taskAssignmentRepository;
    private final UserRepository userRepository;
    private final TrustScoreService trustScoreService;

    public RatingService(RatingRepository ratingRepository,
                          TaskAssignmentRepository taskAssignmentRepository,
                          UserRepository userRepository,
                          TrustScoreService trustScoreService) {
        this.ratingRepository = ratingRepository;
        this.taskAssignmentRepository = taskAssignmentRepository;
        this.userRepository = userRepository;
        this.trustScoreService = trustScoreService;
    }

    @Transactional
    public RatingResponse submitRating(UUID requestId, UUID raterId, SubmitRatingRequest request) {
        TaskAssignment assignment = getAssignment(requestId);

        if (assignment.getStatus() != RequestStatus.COMPLETED) {
            throw new TaskNotRatableException();
        }

        boolean raterIsRequester = assignment.getRequest().isRequestedBy(raterId);
        boolean raterIsHelper = assignment.isHelper(raterId);
        if (!raterIsRequester && !raterIsHelper) {
            throw new ForbiddenException("Only the requester or the helper on this task can leave a rating.");
        }

        if (ratingRepository.existsByTaskIdAndRaterId(assignment.getId(), raterId)) {
            throw new AlreadyRatedException();
        }

        UUID ratedUserId = raterIsRequester ? assignment.getHelper().getId() : assignment.getRequest().getRequester().getId();
        User rater = userRepository.findById(raterId).orElseThrow(() -> ResourceNotFoundException.of("User", raterId));
        User ratedUser = userRepository.findById(ratedUserId).orElseThrow(() -> ResourceNotFoundException.of("User", ratedUserId));

        Rating rating = Rating.builder()
                .task(assignment)
                .rater(rater)
                .ratedUser(ratedUser)
                .ratingStars(request.ratingStars().shortValue())
                .feedback(StringUtils.hasText(request.feedback()) ? request.feedback().trim() : null)
                .build();

        Rating saved = ratingRepository.save(rating);

        BigDecimal newAverage = computeAverage(ratedUserId);
        trustScoreService.recordNewRating(ratedUser, newAverage);

        return toResponse(saved, requestId);
    }

    @Transactional(readOnly = true)
    public TaskRatingStatus getRatingStatus(UUID requestId, UUID viewerId) {
        TaskAssignment assignment = getAssignment(requestId);

        boolean viewerIsRequester = assignment.getRequest().isRequestedBy(viewerId);
        boolean viewerIsHelper = assignment.isHelper(viewerId);
        if (!viewerIsRequester && !viewerIsHelper) {
            throw new ForbiddenException("You are not a participant on this task.");
        }

        boolean eligible = assignment.getStatus() == RequestStatus.COMPLETED;
        UUID counterpartId = viewerIsRequester ? assignment.getHelper().getId() : assignment.getRequest().getRequester().getId();

        boolean mine = ratingRepository.existsByTaskIdAndRaterId(assignment.getId(), viewerId);
        boolean theirs = ratingRepository.existsByTaskIdAndRaterId(assignment.getId(), counterpartId);

        return new TaskRatingStatus(eligible, mine, theirs);
    }

    private BigDecimal computeAverage(UUID ratedUserId) {
        List<Rating> ratings = ratingRepository.findAllByRatedUserId(ratedUserId);
        if (ratings.isEmpty()) {
            return BigDecimal.ZERO;
        }
        double avg = ratings.stream().mapToInt(Rating::getRatingStars).average().orElse(0.0);
        return BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP);
    }

    private TaskAssignment getAssignment(UUID requestId) {
        return taskAssignmentRepository.findFirstByRequestIdOrderByCreatedAtDesc(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No task assignment found for request " + requestId + "."));
    }

    private RatingResponse toResponse(Rating rating, UUID requestId) {
        return new RatingResponse(
                rating.getId(),
                requestId,
                rating.getRater().getId(),
                rating.getRater().getFullName(),
                rating.getRatedUser().getId(),
                rating.getRatingStars(),
                rating.getFeedback(),
                rating.getCreatedAt()
        );
    }
}
