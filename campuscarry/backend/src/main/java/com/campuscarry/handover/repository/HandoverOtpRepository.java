package com.campuscarry.handover.repository;

import com.campuscarry.handover.entity.HandoverOtp;
import com.campuscarry.handover.entity.OtpStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface HandoverOtpRepository extends JpaRepository<HandoverOtp, UUID> {

    Optional<HandoverOtp> findFirstByTaskAssignmentIdAndStatusOrderByCreatedAtDesc(
            UUID taskAssignmentId, OtpStatus status);
}
