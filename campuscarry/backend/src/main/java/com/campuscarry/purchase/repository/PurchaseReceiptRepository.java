package com.campuscarry.purchase.repository;

import com.campuscarry.purchase.entity.PurchaseReceipt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PurchaseReceiptRepository extends JpaRepository<PurchaseReceipt, UUID> {

    Optional<PurchaseReceipt> findFirstByTaskAssignmentIdOrderByUploadedAtDesc(UUID taskAssignmentId);
}
