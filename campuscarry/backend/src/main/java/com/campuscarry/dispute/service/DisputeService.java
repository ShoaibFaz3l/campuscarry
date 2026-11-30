package com.campuscarry.dispute.service;

import com.campuscarry.chat.service.ChatService;
import com.campuscarry.common.exception.ForbiddenException;
import com.campuscarry.common.exception.ResourceNotFoundException;
import com.campuscarry.common.storage.FileStorageService;
import com.campuscarry.config.AppProperties;
import com.campuscarry.dispute.dto.DisputeEvidenceResponse;
import com.campuscarry.dispute.dto.DisputeResponse;
import com.campuscarry.dispute.dto.RaiseDisputeRequest;
import com.campuscarry.dispute.dto.ResolveDisputeRequest;
import com.campuscarry.dispute.entity.Dispute;
import com.campuscarry.dispute.entity.DisputeEvidence;
import com.campuscarry.dispute.entity.DisputeStatus;
import com.campuscarry.dispute.exception.DisputeAlreadyOpenException;
import com.campuscarry.dispute.exception.DisputeNotResolvableException;
import com.campuscarry.dispute.exception.InvalidSplitAmountsException;
import com.campuscarry.dispute.repository.DisputeEvidenceRepository;
import com.campuscarry.dispute.repository.DisputeRepository;
import com.campuscarry.notification.entity.NotificationType;
import com.campuscarry.notification.service.NotificationService;
import com.campuscarry.payment.service.PaymentService;
import com.campuscarry.purchase.repository.PurchaseReceiptRepository;
import com.campuscarry.request.entity.Request;
import com.campuscarry.request.entity.RequestStatus;
import com.campuscarry.request.exception.InvalidRequestStateException;
import com.campuscarry.request.repository.RequestRepository;
import com.campuscarry.task.entity.TaskAssignment;
import com.campuscarry.task.repository.TaskAssignmentRepository;
import com.campuscarry.trust.service.TrustScoreService;
import com.campuscarry.user.entity.User;
import com.campuscarry.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class DisputeService {

    private static final Set<RequestStatus> DISPUTABLE_STATUSES = Set.of(
            RequestStatus.ACCEPTED, RequestStatus.PURCHASED, RequestStatus.IN_TRANSIT, RequestStatus.READY_FOR_HANDOVER);

    private final DisputeRepository disputeRepository;
    private final DisputeEvidenceRepository disputeEvidenceRepository;
    private final TaskAssignmentRepository taskAssignmentRepository;
    private final RequestRepository requestRepository;
    private final UserRepository userRepository;
    private final PurchaseReceiptRepository purchaseReceiptRepository;
    private final FileStorageService fileStorageService;
    private final AppProperties.Storage storageProperties;
    private final PaymentService paymentService;
    private final TrustScoreService trustScoreService;
    private final ChatService chatService;
    private final NotificationService notificationService;

    public DisputeService(DisputeRepository disputeRepository,
                           DisputeEvidenceRepository disputeEvidenceRepository,
                           TaskAssignmentRepository taskAssignmentRepository,
                           RequestRepository requestRepository,
                           UserRepository userRepository,
                           PurchaseReceiptRepository purchaseReceiptRepository,
                           FileStorageService fileStorageService,
                           AppProperties.Storage storageProperties,
                           PaymentService paymentService,
                           TrustScoreService trustScoreService,
                           ChatService chatService,
                           NotificationService notificationService) {
        this.disputeRepository = disputeRepository;
        this.disputeEvidenceRepository = disputeEvidenceRepository;
        this.taskAssignmentRepository = taskAssignmentRepository;
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
        this.purchaseReceiptRepository = purchaseReceiptRepository;
        this.fileStorageService = fileStorageService;
        this.storageProperties = storageProperties;
        this.paymentService = paymentService;
        this.trustScoreService = trustScoreService;
        this.chatService = chatService;
        this.notificationService = notificationService;
    }

    @Transactional
    public DisputeResponse raiseDispute(UUID requestId, UUID raiserId, RaiseDisputeRequest request) {
        TaskAssignment assignment = getAssignment(requestId);
        Request req = assignment.getRequest();

        boolean raiserIsRequester = req.isRequestedBy(raiserId);
        boolean raiserIsHelper = assignment.isHelper(raiserId);
        if (!raiserIsRequester && !raiserIsHelper) {
            throw new ForbiddenException("Only the requester or the assigned helper can raise a dispute.");
        }
        if (!DISPUTABLE_STATUSES.contains(assignment.getStatus())) {
            throw new InvalidRequestStateException(assignment.getStatus(), "disputed");
        }
        if (disputeRepository.existsByTaskIdAndStatusIn(assignment.getId(),
                Set.of(DisputeStatus.OPEN, DisputeStatus.UNDER_REVIEW))) {
            throw new DisputeAlreadyOpenException();
        }

        User raiser = userRepository.findById(raiserId).orElseThrow(() -> ResourceNotFoundException.of("User", raiserId));
        User against = raiserIsRequester ? assignment.getHelper() : req.getRequester();

        Dispute dispute = Dispute.builder()
                .task(assignment)
                .raisedBy(raiser)
                .againstUser(against)
                .reason(request.reason())
                .description(request.description().trim())
                .status(DisputeStatus.OPEN)
                .build();
        Dispute saved = disputeRepository.save(dispute);

        assignment.setStatus(RequestStatus.DISPUTED);
        taskAssignmentRepository.save(assignment);
        req.setStatus(RequestStatus.DISPUTED);
        requestRepository.save(req);

        paymentService.freezeEscrowForDispute(requestId);

        chatService.postSystemMessage(requestId, raiserId,
                "A dispute has been raised (" + request.reason() + "). Funds are on hold pending admin review.");
        notificationService.notify(against, NotificationType.GENERAL, "Dispute raised against you",
                raiser.getFullName() + " raised a dispute on \"" + req.getTitle() + "\".", "REQUEST", requestId);

        return toResponse(saved);
    }

    @Transactional
    public DisputeEvidenceResponse addEvidence(UUID disputeId, UUID uploaderId, MultipartFile file, String description) {
        Dispute dispute = disputeRepository.findWithAssociationsById(disputeId)
                .orElseThrow(() -> ResourceNotFoundException.of("Dispute", disputeId));

        boolean isParticipant = dispute.getRaisedBy().getId().equals(uploaderId)
                || dispute.getAgainstUser().getId().equals(uploaderId);
        if (!isParticipant) {
            throw new ForbiddenException("Only the two parties to this dispute can upload evidence.");
        }
        if (!dispute.isOpenForResolution()) {
            throw new DisputeNotResolvableException(dispute.getStatus());
        }

        String url = fileStorageService.storeImage(
                file, storageProperties.getDisputeEvidenceDir(), storageProperties.getPublicBaseUrl() + "/dispute-evidence");

        User uploader = userRepository.findById(uploaderId).orElseThrow(() -> ResourceNotFoundException.of("User", uploaderId));
        DisputeEvidence evidence = DisputeEvidence.builder()
                .dispute(dispute)
                .uploadedBy(uploader)
                .evidenceUrl(url)
                .description(description)
                .build();
        DisputeEvidence saved = disputeEvidenceRepository.save(evidence);

        return new DisputeEvidenceResponse(saved.getId(), uploader.getId(), uploader.getFullName(),
                saved.getEvidenceUrl(), saved.getDescription(), saved.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public DisputeResponse getById(UUID disputeId) {
        Dispute dispute = disputeRepository.findWithAssociationsById(disputeId)
                .orElseThrow(() -> ResourceNotFoundException.of("Dispute", disputeId));
        return toResponse(dispute);
    }

    @Transactional(readOnly = true)
    public Page<DisputeResponse> listByStatus(DisputeStatus status, Pageable pageable) {
        return disputeRepository.findAllByStatus(status, pageable).map(this::toResponse);
    }

    @Transactional
    public DisputeResponse resolve(UUID disputeId, UUID adminId, ResolveDisputeRequest request) {
        Dispute dispute = disputeRepository.findWithAssociationsById(disputeId)
                .orElseThrow(() -> ResourceNotFoundException.of("Dispute", disputeId));

        if (!dispute.isOpenForResolution()) {
            throw new DisputeNotResolvableException(dispute.getStatus());
        }

        TaskAssignment assignment = dispute.getTask();
        Request req = assignment.getRequest();
        User admin = userRepository.findById(adminId).orElseThrow(() -> ResourceNotFoundException.of("User", adminId));

        RequestStatus resultingStatus;
        String chatMessage;

        switch (request.resolution()) {
            case REFUND_REQUESTER -> {
                paymentService.refundEscrowToRequester(req.getId(),
                        "Dispute resolved in requester's favor: " + orDefault(request.notes()));
                trustScoreService.recordDisputeLost(assignment.getHelper());
                resultingStatus = RequestStatus.CANCELLED;
                chatMessage = "Dispute resolved: full refund issued to the requester.";
            }
            case PAY_HELPER -> {
                paymentService.releaseEscrowToHelper(req.getId());
                trustScoreService.recordDisputeLost(req.getRequester());
                resultingStatus = RequestStatus.COMPLETED;
                chatMessage = "Dispute resolved: full payout released to the helper.";
            }
            case SPLIT -> {
                BigDecimal helperAmount = request.splitHelperAmount();
                BigDecimal requesterAmount = request.splitRequesterAmount();
                if (helperAmount == null || requesterAmount == null) {
                    throw new InvalidSplitAmountsException(
                            "Both splitHelperAmount and splitRequesterAmount are required for a SPLIT resolution.");
                }
                BigDecimal sum = helperAmount.add(requesterAmount);
                if (sum.compareTo(req.getTotalAmount()) != 0) {
                    throw new InvalidSplitAmountsException(
                            "splitHelperAmount + splitRequesterAmount (" + sum + ") must equal the task total (" + req.getTotalAmount() + ").");
                }
                paymentService.splitEscrow(req.getId(), helperAmount, requesterAmount,
                        "Dispute split: " + orDefault(request.notes()));
                dispute.setSplitHelperAmount(helperAmount);
                dispute.setSplitRequesterAmount(requesterAmount);
                resultingStatus = RequestStatus.COMPLETED;
                chatMessage = "Dispute resolved: settlement split between requester and helper.";
            }
            default -> throw new IllegalStateException("Unhandled resolution: " + request.resolution());
        }

        dispute.setStatus(DisputeStatus.RESOLVED);
        dispute.setResolution(request.resolution());
        dispute.setResolutionNotes(request.notes());
        dispute.setResolvedBy(admin);
        dispute.setResolvedAt(Instant.now());
        Dispute savedDispute = disputeRepository.save(dispute);

        assignment.setStatus(resultingStatus);
        taskAssignmentRepository.save(assignment);
        req.setStatus(resultingStatus);
        requestRepository.save(req);

        chatService.postSystemMessage(req.getId(), adminId, chatMessage);
        notificationService.notify(req.getRequester(), NotificationType.GENERAL, "Dispute resolved", chatMessage, "REQUEST", req.getId());
        notificationService.notify(assignment.getHelper(), NotificationType.GENERAL, "Dispute resolved", chatMessage, "REQUEST", req.getId());

        return toResponse(savedDispute);
    }

    private TaskAssignment getAssignment(UUID requestId) {
        return taskAssignmentRepository.findFirstByRequestIdOrderByCreatedAtDesc(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No task assignment found for request " + requestId + "."));
    }

    private String orDefault(String value) {
        return value != null ? value : "no additional notes";
    }

    private DisputeResponse toResponse(Dispute dispute) {
        TaskAssignment assignment = dispute.getTask();
        Request req = assignment.getRequest();

        List<DisputeEvidenceResponse> evidence = disputeEvidenceRepository
                .findAllByDisputeIdOrderByCreatedAtAsc(dispute.getId()).stream()
                .map(e -> new DisputeEvidenceResponse(
                        e.getId(), e.getUploadedBy().getId(), e.getUploadedBy().getFullName(),
                        e.getEvidenceUrl(), e.getDescription(), e.getCreatedAt()))
                .toList();

        String receiptUrl = purchaseReceiptRepository.findFirstByTaskAssignmentIdOrderByUploadedAtDesc(assignment.getId())
                .map(r -> r.getReceiptImageUrl())
                .orElse(null);

        return new DisputeResponse(
                dispute.getId(),
                req.getId(),
                req.getTitle(),
                dispute.getRaisedBy().getId(),
                dispute.getRaisedBy().getFullName(),
                dispute.getAgainstUser().getId(),
                dispute.getAgainstUser().getFullName(),
                dispute.getReason(),
                dispute.getDescription(),
                dispute.getStatus(),
                dispute.getResolution(),
                dispute.getResolutionNotes(),
                dispute.getSplitHelperAmount(),
                dispute.getSplitRequesterAmount(),
                req.getTotalAmount(),
                req.getCurrency(),
                receiptUrl,
                evidence,
                dispute.getResolvedAt(),
                dispute.getCreatedAt()
        );
    }
}
