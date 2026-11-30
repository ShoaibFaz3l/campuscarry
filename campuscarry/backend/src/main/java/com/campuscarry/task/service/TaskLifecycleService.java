package com.campuscarry.task.service;

import com.campuscarry.chat.service.ChatService;
import com.campuscarry.common.exception.ForbiddenException;
import com.campuscarry.common.exception.ResourceNotFoundException;
import com.campuscarry.payment.entity.EscrowStatus;
import com.campuscarry.payment.repository.PaymentTransactionRepository;
import com.campuscarry.payment.service.PaymentService;
import com.campuscarry.request.dto.RequestDetailResponse;
import com.campuscarry.request.entity.Request;
import com.campuscarry.request.entity.RequestStatus;
import com.campuscarry.request.exception.InvalidRequestStateException;
import com.campuscarry.request.mapper.RequestMapper;
import com.campuscarry.request.repository.RequestRepository;
import com.campuscarry.task.dto.TaskProgressResponse;
import com.campuscarry.task.dto.TaskStatusHistoryEntry;
import com.campuscarry.task.entity.TaskAssignment;
import com.campuscarry.task.entity.TaskStatusHistory;
import com.campuscarry.task.repository.TaskAssignmentRepository;
import com.campuscarry.task.repository.TaskStatusHistoryRepository;
import com.campuscarry.trust.entity.TrustScore;
import com.campuscarry.trust.repository.TrustScoreRepository;
import com.campuscarry.trust.service.TrustScoreService;
import com.campuscarry.user.entity.User;
import com.campuscarry.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Owns the post-acceptance state machine:
 * {@code ACCEPTED -> PURCHASED -> IN_TRANSIT -> READY_FOR_HANDOVER -> COMPLETED}
 * (or {@code CANCELLED} from any non-terminal point), keeping
 * {@link Request#getStatus()} and the corresponding {@link TaskAssignment#getStatus()}
 * identical at every step and logging each move to {@link TaskStatusHistory}.
 * Escrow release/refund are triggered as side effects at exactly the two
 * points the business rules call for: COMPLETED releases to the helper,
 * CANCELLED (and, via the expiration scheduler, EXPIRED) refunds the requester.
 */
@Service
public class TaskLifecycleService {

    private final TaskAssignmentRepository taskAssignmentRepository;
    private final TaskStatusHistoryRepository taskStatusHistoryRepository;
    private final RequestRepository requestRepository;
    private final UserRepository userRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final PaymentService paymentService;
    private final TrustScoreRepository trustScoreRepository;
    private final RequestMapper requestMapper;
    private final ChatService chatService;
    private final TrustScoreService trustScoreService;

    public TaskLifecycleService(TaskAssignmentRepository taskAssignmentRepository,
                                 TaskStatusHistoryRepository taskStatusHistoryRepository,
                                 RequestRepository requestRepository,
                                 UserRepository userRepository,
                                 PaymentTransactionRepository paymentTransactionRepository,
                                 PaymentService paymentService,
                                 TrustScoreRepository trustScoreRepository,
                                 RequestMapper requestMapper,
                                 ChatService chatService,
                                 TrustScoreService trustScoreService) {
        this.taskAssignmentRepository = taskAssignmentRepository;
        this.taskStatusHistoryRepository = taskStatusHistoryRepository;
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.paymentService = paymentService;
        this.trustScoreRepository = trustScoreRepository;
        this.requestMapper = requestMapper;
        this.chatService = chatService;
        this.trustScoreService = trustScoreService;
    }

    /** Called by RequestService immediately after a helper's atomic claim succeeds. */
    @Transactional
    public void createAssignment(Request request) {
        TaskAssignment assignment = TaskAssignment.builder()
                .request(request)
                .helper(request.getHelper())
                .status(RequestStatus.ACCEPTED)
                .itemBudgetAmount(request.getMaxItemBudget())
                .acceptedAt(Instant.now())
                .build();

        TaskAssignment saved = taskAssignmentRepository.save(assignment);
        chatService.createConversation(request, saved);
        recordHistory(saved, null, RequestStatus.ACCEPTED, request.getHelper(), "Helper accepted the request.");
    }

    @Transactional
    public TaskProgressResponse markPurchased(UUID requestId, UUID actingUserId) {
        return helperTransition(requestId, actingUserId, RequestStatus.ACCEPTED, RequestStatus.PURCHASED,
                "Item purchased.");
    }

    @Transactional
    public TaskProgressResponse markInTransit(UUID requestId, UUID actingUserId) {
        return helperTransition(requestId, actingUserId, RequestStatus.PURCHASED, RequestStatus.IN_TRANSIT,
                "Helper is en route to campus.");
    }

    @Transactional
    public TaskProgressResponse markReadyForHandover(UUID requestId, UUID actingUserId) {
        TaskProgressResponse response = helperTransition(requestId, actingUserId,
                RequestStatus.IN_TRANSIT, RequestStatus.READY_FOR_HANDOVER,
                "Helper has arrived at the handover point.");
        chatService.postSystemMessage(requestId, actingUserId,
                "Ready for handover — the helper has arrived at the pickup spot.");
        return response;
    }

    /**
     * Called only by {@code HandoverOtpService} after a 6-digit OTP has been
     * verified — this is the sole path to COMPLETED as of Phase 4. Requires
     * the assignment to be READY_FOR_HANDOVER; releases escrow and posts the
     * "Payout released" system message on success.
     */
    @Transactional
    public TaskProgressResponse completeHandoverAfterOtpVerified(UUID requestId, UUID verifyingHelperId) {
        TaskAssignment assignment = getLiveAssignment(requestId);
        Request request = assignment.getRequest();

        if (assignment.getStatus() != RequestStatus.READY_FOR_HANDOVER) {
            throw new InvalidRequestStateException(assignment.getStatus(), "marked as complete");
        }

        applyTransition(assignment, request, RequestStatus.COMPLETED, verifyingHelperId,
                "Handover OTP verified; funds released.");
        assignment.setActualHandoverAt(Instant.now());
        taskAssignmentRepository.save(assignment);

        if (!"CASH_ON_HANDOVER".equalsIgnoreCase(request.getPaymentMethod())) {
            paymentService.releaseEscrowToHelper(requestId);
            chatService.postSystemMessage(requestId, verifyingHelperId,
                    "Payout released — the handover is complete. 🎉");
        } else {
            chatService.postSystemMessage(requestId, verifyingHelperId,
                    "Handover confirmed — in-person cash/UPI payment settled directly. 🎉");
        }
        trustScoreService.recordTaskCompleted(assignment.getHelper());

        return toProgressResponse(assignment, verifyingHelperId);
    }

    /**
     * Cancellable by the requester, the assigned helper (backing out), or an
     * admin, while the request hasn't yet reached READY_FOR_HANDOVER. Always
     * triggers a refund attempt — {@link PaymentService#refundEscrowToRequester}
     * is itself a no-op if nothing was ever held.
     */
    @Transactional
    public RequestDetailResponse cancelTask(UUID requestId, UUID actingUserId, boolean isAdmin, String reason) {
        Request request = requestRepository.findWithAssociationsById(requestId)
                .orElseThrow(() -> ResourceNotFoundException.of("Request", requestId));

        var maybeAssignment = taskAssignmentRepository.findFirstByRequestIdOrderByCreatedAtDesc(requestId);

        boolean isRequester = request.isRequestedBy(actingUserId);
        boolean isHelper = maybeAssignment.map(a -> a.isHelper(actingUserId)).orElse(false);
        if (!isAdmin && !isRequester && !isHelper) {
            throw new ForbiddenException("Only the requester, the assigned helper, or an admin can cancel this request.");
        }

        RequestStatus currentStatus = request.getStatus();
        if (!currentStatus.isCancellable()) {
            throw new InvalidRequestStateException(currentStatus, "cancelled");
        }

        // Post-purchase protection: If helper already purchased the item, requester cannot unilaterally cancel
        if (isRequester && !isAdmin && (currentStatus == RequestStatus.PURCHASED || currentStatus == RequestStatus.IN_TRANSIT)) {
            throw new InvalidRequestStateException(currentStatus,
                    "cancelled directly because the helper has already purchased the item. Please use Raise Dispute if there is an issue.");
        }

        String trimmedReason = StringUtils.hasText(reason) ? reason.trim() : null;

        request.setStatus(RequestStatus.CANCELLED);
        request.setCancellationReason(trimmedReason);
        Request savedRequest = requestRepository.save(request);

        User actingUser = userRepository.findById(actingUserId).orElse(null);
        maybeAssignment.ifPresent(assignment -> {
            RequestStatus from = assignment.getStatus();
            assignment.setStatus(RequestStatus.CANCELLED);
            assignment.setCancellationReason(trimmedReason);
            taskAssignmentRepository.save(assignment);
            recordHistory(assignment, from, RequestStatus.CANCELLED, actingUser, trimmedReason);
            // If the helper backed out, penalize the helper's trust score.
            // If the requester cancelled pre-purchase, do not penalize the innocent helper.
            if (isHelper) {
                trustScoreService.recordTaskCancelled(assignment.getHelper());
            }
        });

        paymentService.refundEscrowToRequester(requestId, trimmedReason != null ? trimmedReason : "Request cancelled.");

        TrustScore requesterTrust = trustScoreRepository.findByUserId(savedRequest.getRequester().getId()).orElse(null);
        return requestMapper.toDetailResponse(savedRequest, requesterTrust);
    }

    @Transactional(readOnly = true)
    public TaskProgressResponse getProgress(UUID requestId, UUID viewerId) {
        return taskAssignmentRepository.findFirstByRequestIdOrderByCreatedAtDesc(requestId)
                .map(assignment -> toProgressResponse(assignment, viewerId))
                .orElseGet(() -> {
                    Request request = requestRepository.findWithAssociationsById(requestId)
                            .orElseThrow(() -> ResourceNotFoundException.of("Request", requestId));
                    return toProgressResponseWithoutAssignment(request);
                });
    }

    @Transactional(readOnly = true)
    public List<TaskProgressResponse> getMyTasksAsHelper(UUID helperId) {
        return taskAssignmentRepository.findAllByHelperIdOrderByCreatedAtDesc(helperId).stream()
                .map(assignment -> toProgressResponse(assignment, helperId))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskProgressResponse> getMyTasksAsRequester(UUID requesterId) {
        return requestRepository.findAllByRequesterIdOrderByCreatedAtDesc(requesterId).stream()
                .map(request -> taskAssignmentRepository.findFirstByRequestIdOrderByCreatedAtDesc(request.getId())
                        .map(assignment -> toProgressResponse(assignment, requesterId))
                        .orElseGet(() -> toProgressResponseWithoutAssignment(request)))
                .toList();
    }

    // --- internals ---

    private TaskProgressResponse helperTransition(UUID requestId, UUID actingUserId,
                                                   RequestStatus expectedCurrent, RequestStatus next, String note) {
        TaskAssignment assignment = getLiveAssignment(requestId);
        if (!assignment.isHelper(actingUserId)) {
            throw new ForbiddenException("Only the assigned helper can update this task's progress.");
        }
        if (assignment.getStatus() != expectedCurrent) {
            throw new InvalidRequestStateException(assignment.getStatus(), "advanced to " + next);
        }
        applyTransition(assignment, assignment.getRequest(), next, actingUserId, note);
        return toProgressResponse(assignment, actingUserId);
    }

    private void applyTransition(TaskAssignment assignment, Request request, RequestStatus next,
                                  UUID actingUserId, String note) {
        RequestStatus from = assignment.getStatus();
        assignment.setStatus(next);
        taskAssignmentRepository.save(assignment);

        request.setStatus(next);
        requestRepository.save(request);

        recordHistory(assignment, from, next, userRepository.findById(actingUserId).orElse(null), note);
    }

    private void recordHistory(TaskAssignment assignment, RequestStatus from, RequestStatus to,
                                User changedBy, String note) {
        taskStatusHistoryRepository.save(TaskStatusHistory.builder()
                .taskAssignment(assignment)
                .fromStatus(from)
                .toStatus(to)
                .changedBy(changedBy)
                .note(note)
                .build());
    }

    private TaskAssignment getLiveAssignment(UUID requestId) {
        return taskAssignmentRepository.findFirstByRequestIdOrderByCreatedAtDesc(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No task assignment found for request " + requestId + "."));
    }

    private TaskProgressResponse toProgressResponse(TaskAssignment assignment, UUID viewerId) {
        Request request = assignment.getRequest();
        User helper = assignment.getHelper();
        String role = assignment.isHelper(viewerId) ? "HELPER" : "REQUESTER";

        EscrowStatus escrowStatus = paymentTransactionRepository
                .findFirstByRequestIdAndEscrowStatusNot(request.getId(), EscrowStatus.FAILED)
                .map(txn -> txn.getEscrowStatus())
                .orElse(null);

        List<TaskStatusHistoryEntry> history = taskStatusHistoryRepository
                .findAllByTaskAssignmentIdOrderByCreatedAtAsc(assignment.getId()).stream()
                .map(h -> new TaskStatusHistoryEntry(
                        h.getFromStatus(),
                        h.getToStatus(),
                        h.getChangedBy() != null ? h.getChangedBy().getFullName() : null,
                        h.getNote(),
                        h.getCreatedAt()))
                .toList();

        return new TaskProgressResponse(
                request.getId(),
                request.getTitle(),
                request.getCampusHandoverLocation(),
                request.getDeadline(),
                request.getStatus(),
                role,
                request.getMaxItemBudget(),
                request.getHelperReward(),
                request.getTotalAmount(),
                request.getCurrency(),
                escrowStatus,
                request.getRequester().getId(),
                request.getRequester().getFullName(),
                helper.getId(),
                helper.getFullName(),
                request.getCancellationReason(),
                history,
                assignment.getCreatedAt(),
                assignment.getUpdatedAt()
        );
    }

    /** For requester-owned requests that haven't been accepted yet (no TaskAssignment exists). */
    private TaskProgressResponse toProgressResponseWithoutAssignment(Request request) {
        EscrowStatus escrowStatus = paymentTransactionRepository
                .findFirstByRequestIdAndEscrowStatusNot(request.getId(), EscrowStatus.FAILED)
                .map(txn -> txn.getEscrowStatus())
                .orElse(null);

        return new TaskProgressResponse(
                request.getId(),
                request.getTitle(),
                request.getCampusHandoverLocation(),
                request.getDeadline(),
                request.getStatus(),
                "REQUESTER",
                request.getMaxItemBudget(),
                request.getHelperReward(),
                request.getTotalAmount(),
                request.getCurrency(),
                escrowStatus,
                request.getRequester().getId(),
                request.getRequester().getFullName(),
                null,
                null,
                request.getCancellationReason(),
                List.of(),
                request.getCreatedAt(),
                request.getUpdatedAt()
        );
    }
}
