package com.campuscarry.request.service;

import com.campuscarry.common.exception.BadRequestException;
import com.campuscarry.common.exception.ResourceNotFoundException;
import com.campuscarry.payment.service.PaymentTransactionService;
import com.campuscarry.request.dto.CreateRequestRequest;
import com.campuscarry.request.dto.RequestDetailResponse;
import com.campuscarry.request.dto.RequestSummaryResponse;
import com.campuscarry.request.dto.RequestUrgency;
import com.campuscarry.request.entity.Category;
import com.campuscarry.request.entity.Request;
import com.campuscarry.request.entity.RequestStatus;
import com.campuscarry.request.exception.CannotAcceptOwnRequestException;
import com.campuscarry.request.exception.HelperNotVerifiedException;
import com.campuscarry.request.exception.InsufficientTrustScoreException;
import com.campuscarry.request.exception.RequestAlreadyAcceptedException;
import com.campuscarry.request.mapper.RequestMapper;
import com.campuscarry.request.repository.CategoryRepository;
import com.campuscarry.request.repository.RequestRepository;
import com.campuscarry.request.specification.RequestSpecifications;
import com.campuscarry.task.service.TaskLifecycleService;
import com.campuscarry.trust.entity.TrustScore;
import com.campuscarry.trust.repository.TrustScoreRepository;
import com.campuscarry.user.entity.User;
import com.campuscarry.user.entity.VerificationStatus;
import com.campuscarry.user.repository.StudentVerificationRepository;
import com.campuscarry.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class RequestService {

    private final RequestRepository requestRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final TrustScoreRepository trustScoreRepository;
    private final StudentVerificationRepository verificationRepository;
    private final RequestMapper requestMapper;
    private final TaskLifecycleService taskLifecycleService;
    private final PaymentTransactionService paymentTransactionService;

    public RequestService(RequestRepository requestRepository,
                           CategoryRepository categoryRepository,
                           UserRepository userRepository,
                           TrustScoreRepository trustScoreRepository,
                           StudentVerificationRepository verificationRepository,
                           RequestMapper requestMapper,
                           TaskLifecycleService taskLifecycleService,
                           PaymentTransactionService paymentTransactionService) {
        this.requestRepository = requestRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.trustScoreRepository = trustScoreRepository;
        this.verificationRepository = verificationRepository;
        this.requestMapper = requestMapper;
        this.taskLifecycleService = taskLifecycleService;
        this.paymentTransactionService = paymentTransactionService;
    }

    /**
     * Creates the request in PENDING_PAYMENT — it only becomes OPEN (and
     * therefore visible in the feed) once the requester completes checkout
     * and the escrow hold is confirmed; see
     * {@link PaymentTransactionService#checkout} and
     * {@link PaymentTransactionService#verifyPayment}.
     */
    @Transactional
    public RequestDetailResponse createRequest(UUID requesterId, CreateRequestRequest req) {
        User requester = userRepository.findById(requesterId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", requesterId));

        Category category = categoryRepository.findByIdAndActiveTrue(req.categoryId())
                .orElseThrow(() -> new BadRequestException("INVALID_CATEGORY",
                        "Selected category does not exist or is no longer accepting requests."));

        BigDecimal maxItemBudget = req.maxItemBudget();
        BigDecimal helperReward = req.helperReward();
        BigDecimal totalAmount = maxItemBudget.add(helperReward);

        String paymentMethod = StringUtils.hasText(req.paymentMethod()) ? req.paymentMethod().trim().toUpperCase() : "ONLINE_ESCROW";
        boolean receiptRequired = req.receiptRequired() != null ? req.receiptRequired() : true;
        RequestStatus initialStatus = "CASH_ON_HANDOVER".equals(paymentMethod) ? RequestStatus.OPEN : RequestStatus.PENDING_PAYMENT;

        Request request = Request.builder()
                .requester(requester)
                .category(category)
                .title(req.title().trim())
                .description(req.description().trim())
                .brandModel(trimToNull(req.brandModel()))
                .maxItemBudget(maxItemBudget)
                .helperReward(helperReward)
                .totalAmount(totalAmount)
                .currency(StringUtils.hasText(req.currency()) ? req.currency().toUpperCase() : "INR")
                .preferredShop(trimToNull(req.preferredShop()))
                .campusHandoverLocation(req.campusHandoverLocation().trim())
                .deadline(req.deadline())
                .status(initialStatus)
                .paymentMethod(paymentMethod)
                .receiptRequired(receiptRequired)
                .build();

        Request saved = requestRepository.save(request);
        TrustScore requesterTrust = trustScoreRepository.findByUserId(requesterId).orElse(null);
        return requestMapper.toDetailResponse(saved, requesterTrust);
    }

    @Transactional(readOnly = true)
    public Page<RequestSummaryResponse> getFeed(String keyword,
                                                 Integer categoryId,
                                                 BigDecimal minReward,
                                                 BigDecimal maxTotal,
                                                 RequestUrgency urgency,
                                                 Pageable pageable) {
        Instant now = Instant.now();

        Specification<Request> spec = Specification
                .where(RequestSpecifications.hasStatus(RequestStatus.OPEN))
                .and(RequestSpecifications.matchesKeyword(keyword))
                .and(RequestSpecifications.hasCategory(categoryId))
                .and(RequestSpecifications.totalAmountGte(minReward))
                .and(RequestSpecifications.totalAmountLte(maxTotal))
                .and(RequestSpecifications.deadlineAfter(now))
                .and(RequestSpecifications.deadlineBefore(urgency != null ? urgency.cutoffFrom(now) : null));

        Page<Request> page = requestRepository.findAll(spec, pageable);

        var requesterIds = page.getContent().stream()
                .map(r -> r.getRequester().getId())
                .collect(Collectors.toSet());
        Map<UUID, TrustScore> trustScoresByUserId = trustScoreRepository.findAllByUserIdIn(requesterIds).stream()
                .collect(Collectors.toMap(ts -> ts.getUser().getId(), ts -> ts));

        return page.map(r -> requestMapper.toSummaryResponse(r, trustScoresByUserId.get(r.getRequester().getId())));
    }

    @Transactional(readOnly = true)
    public RequestDetailResponse getById(UUID requestId) {
        Request request = requestRepository.findWithAssociationsById(requestId)
                .orElseThrow(() -> ResourceNotFoundException.of("Request", requestId));
        TrustScore requesterTrust = trustScoreRepository.findByUserId(request.getRequester().getId()).orElse(null);
        return requestMapper.toDetailResponse(request, requesterTrust);
    }

    /**
     * Concurrency-safe acceptance. Validation (self-accept, verification
     * status) happens before the atomic claim; the claim itself
     * ({@link RequestRepository#acceptIfOpen}) is what actually decides who
     * wins a race between two helpers tapping "Accept" at the same instant.
     */
    @Transactional
    public RequestDetailResponse acceptRequest(UUID requestId, UUID helperId) {
        Request request = requestRepository.findWithAssociationsById(requestId)
                .orElseThrow(() -> ResourceNotFoundException.of("Request", requestId));

        if (request.isRequestedBy(helperId)) {
            throw new CannotAcceptOwnRequestException();
        }

        VerificationStatus helperVerification = verificationRepository
                .findFirstByUserIdOrderBySubmittedAtDesc(helperId)
                .map(v -> v.getVerificationStatus())
                .orElse(null);
        if (helperVerification != VerificationStatus.VERIFIED) {
            throw new HelperNotVerifiedException();
        }

        // High-value gating: budget > ₹1000 requires the helper to already
        // have a trust score of at least 70 before they can claim it.
        BigDecimal highValueThreshold = BigDecimal.valueOf(1000);
        if (request.getMaxItemBudget().compareTo(highValueThreshold) > 0) {
            BigDecimal minRequiredScore = BigDecimal.valueOf(70);
            BigDecimal helperScore = trustScoreRepository.findByUserId(helperId)
                    .map(TrustScore::getScore)
                    .orElse(BigDecimal.ZERO);
            if (helperScore.compareTo(minRequiredScore) < 0) {
                throw new InsufficientTrustScoreException(minRequiredScore, helperScore);
            }
        }

        int updated = requestRepository.acceptIfOpen(requestId, helperId);
        if (updated == 0) {
            throw new RequestAlreadyAcceptedException(requestId);
        }

        Request accepted = requestRepository.findWithAssociationsById(requestId)
                .orElseThrow(() -> ResourceNotFoundException.of("Request", requestId));

        taskLifecycleService.createAssignment(accepted);
        paymentTransactionService.attachHelperToEscrow(requestId, accepted.getHelper());

        TrustScore requesterTrust = trustScoreRepository.findByUserId(accepted.getRequester().getId()).orElse(null);
        return requestMapper.toDetailResponse(accepted, requesterTrust);
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
