package com.campuscarry.payment.repository;

import com.campuscarry.payment.entity.WalletWithdrawal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface WalletWithdrawalRepository extends JpaRepository<WalletWithdrawal, UUID> {
    List<WalletWithdrawal> findByUserIdOrderByCreatedAtDesc(UUID userId);
}
