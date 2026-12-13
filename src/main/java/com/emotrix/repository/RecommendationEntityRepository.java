package com.emotrix.repository;

import com.emotrix.entity.RecommendationEntity;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecommendationEntityRepository extends JpaRepository<RecommendationEntity, Long> {
    Page<RecommendationEntity> findByUserId(Long userId, Pageable pageable);
    List<RecommendationEntity> findByUserId(Long userId);
    void deleteByUserId(Long userId);
}
