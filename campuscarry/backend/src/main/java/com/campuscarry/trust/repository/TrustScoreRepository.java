package com.campuscarry.trust.repository;

import com.campuscarry.trust.entity.TrustScore;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TrustScoreRepository extends JpaRepository<TrustScore, UUID> {

    Optional<TrustScore> findByUserId(UUID userId);

    /** Batch lookup used by the marketplace feed to avoid one query per card. */
    List<TrustScore> findAllByUserIdIn(Collection<UUID> userIds);
}
