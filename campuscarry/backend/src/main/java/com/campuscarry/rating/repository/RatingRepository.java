package com.campuscarry.rating.repository;

import com.campuscarry.rating.entity.Rating;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RatingRepository extends JpaRepository<Rating, UUID> {

    boolean existsByTaskIdAndRaterId(UUID taskId, UUID raterId);

    List<Rating> findAllByTaskId(UUID taskId);

    List<Rating> findAllByRatedUserId(UUID ratedUserId);

    Optional<Rating> findByTaskIdAndRaterId(UUID taskId, UUID raterId);
}
