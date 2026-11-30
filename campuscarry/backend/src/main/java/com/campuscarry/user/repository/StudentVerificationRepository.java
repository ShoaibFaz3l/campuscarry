package com.campuscarry.user.repository;

import com.campuscarry.user.entity.StudentVerification;
import com.campuscarry.user.entity.VerificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentVerificationRepository extends JpaRepository<StudentVerification, UUID> {

    List<StudentVerification> findAllByUserIdOrderBySubmittedAtDesc(UUID userId);

    Optional<StudentVerification> findFirstByUserIdOrderBySubmittedAtDesc(UUID userId);

    Page<StudentVerification> findAllByVerificationStatus(VerificationStatus status, Pageable pageable);

    boolean existsByUserIdAndVerificationStatus(UUID userId, VerificationStatus status);
}
