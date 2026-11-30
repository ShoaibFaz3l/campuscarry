package com.campuscarry.purchase.service;

import com.campuscarry.chat.service.ChatService;
import com.campuscarry.common.exception.BadRequestException;
import com.campuscarry.common.exception.ForbiddenException;
import com.campuscarry.common.exception.ResourceNotFoundException;
import com.campuscarry.common.storage.FileStorageService;
import com.campuscarry.config.AppProperties;
import com.campuscarry.notification.entity.NotificationType;
import com.campuscarry.notification.service.NotificationService;
import com.campuscarry.purchase.dto.PurchaseReceiptResponse;
import com.campuscarry.purchase.entity.PurchaseReceipt;
import com.campuscarry.purchase.repository.PurchaseReceiptRepository;
import com.campuscarry.request.entity.Request;
import com.campuscarry.request.entity.RequestStatus;
import com.campuscarry.request.exception.InvalidRequestStateException;
import com.campuscarry.task.entity.TaskAssignment;
import com.campuscarry.task.repository.TaskAssignmentRepository;
import com.campuscarry.task.service.TaskLifecycleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
public class PurchaseReceiptService {

    private final PurchaseReceiptRepository purchaseReceiptRepository;
    private final TaskAssignmentRepository taskAssignmentRepository;
    private final FileStorageService fileStorageService;
    private final AppProperties.Storage storageProperties;
    private final TaskLifecycleService taskLifecycleService;
    private final ChatService chatService;
    private final NotificationService notificationService;

    public PurchaseReceiptService(PurchaseReceiptRepository purchaseReceiptRepository,
                                   TaskAssignmentRepository taskAssignmentRepository,
                                   FileStorageService fileStorageService,
                                   AppProperties.Storage storageProperties,
                                   TaskLifecycleService taskLifecycleService,
                                   ChatService chatService,
                                   NotificationService notificationService) {
        this.purchaseReceiptRepository = purchaseReceiptRepository;
        this.taskAssignmentRepository = taskAssignmentRepository;
        this.fileStorageService = fileStorageService;
        this.storageProperties = storageProperties;
        this.taskLifecycleService = taskLifecycleService;
        this.chatService = chatService;
        this.notificationService = notificationService;
    }

    @Transactional
    public PurchaseReceiptResponse uploadReceipt(UUID requestId,
                                                  UUID helperId,
                                                  BigDecimal actualAmount,
                                                  String shopName,
                                                  Instant purchasedAt,
                                                  MultipartFile receiptImage,
                                                  MultipartFile productPhoto) {
        TaskAssignment assignment = taskAssignmentRepository.findFirstByRequestIdOrderByCreatedAtDesc(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No task assignment found for request " + requestId + "."));

        if (!assignment.isHelper(helperId)) {
            throw new ForbiddenException("Only the assigned helper can upload a purchase receipt.");
        }

        RequestStatus status = assignment.getStatus();
        if (status != RequestStatus.ACCEPTED && status != RequestStatus.PURCHASED) {
            throw new InvalidRequestStateException(status, "have a receipt uploaded");
        }

        Request request = assignment.getRequest();
        if (actualAmount.compareTo(request.getMaxItemBudget()) > 0) {
            throw new BadRequestException("RECEIPT_EXCEEDS_BUDGET",
                    "The receipt amount (" + actualAmount + ") exceeds the max item budget ("
                            + request.getMaxItemBudget() + ").");
        }

        String receiptUrl = fileStorageService.storeImage(
                receiptImage, storageProperties.getReceiptsDir(), storageProperties.getPublicBaseUrl() + "/receipts");
        String productPhotoUrl = (productPhoto != null && !productPhoto.isEmpty())
                ? fileStorageService.storeImage(
                        productPhoto, storageProperties.getReceiptsDir(), storageProperties.getPublicBaseUrl() + "/receipts")
                : null;

        PurchaseReceipt receipt = PurchaseReceipt.builder()
                .taskAssignment(assignment)
                .helper(assignment.getHelper())
                .receiptImageUrl(receiptUrl)
                .productPhotoUrl(productPhotoUrl)
                .actualAmount(actualAmount)
                .shopName(StringUtils.hasText(shopName) ? shopName.trim() : null)
                .purchasedAt(purchasedAt != null ? purchasedAt : Instant.now())
                .build();

        PurchaseReceipt saved = purchaseReceiptRepository.save(receipt);

        if (status == RequestStatus.ACCEPTED) {
            taskLifecycleService.markPurchased(requestId, helperId);
        }

        chatService.postSystemMessage(requestId, helperId,
                "Receipt uploaded — the helper bought the item and uploaded the bill.");

        notificationService.notify(
                request.getRequester(),
                NotificationType.RECEIPT_UPLOADED,
                "Receipt uploaded",
                assignment.getHelper().getFullName() + " bought your item and uploaded the receipt.",
                "REQUEST",
                requestId
        );

        return toResponse(saved, request.getMaxItemBudget());
    }

    @Transactional(readOnly = true)
    public PurchaseReceiptResponse getLatestReceipt(UUID requestId) {
        TaskAssignment assignment = taskAssignmentRepository.findFirstByRequestIdOrderByCreatedAtDesc(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No task assignment found for request " + requestId + "."));
        PurchaseReceipt receipt = purchaseReceiptRepository
                .findFirstByTaskAssignmentIdOrderByUploadedAtDesc(assignment.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No receipt has been uploaded for this task yet."));
        return toResponse(receipt, assignment.getRequest().getMaxItemBudget());
    }

    private PurchaseReceiptResponse toResponse(PurchaseReceipt receipt, BigDecimal maxItemBudget) {
        return new PurchaseReceiptResponse(
                receipt.getId(),
                receipt.getTaskAssignment().getRequest().getId(),
                receipt.getReceiptImageUrl(),
                receipt.getProductPhotoUrl(),
                receipt.getActualAmount(),
                maxItemBudget,
                receipt.getShopName(),
                receipt.getPurchasedAt(),
                receipt.getUploadedAt()
        );
    }
}
