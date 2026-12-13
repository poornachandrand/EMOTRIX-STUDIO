package com.emotrix.repository;

import com.emotrix.entity.FacialAnalysis;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FacialAnalysisRepository extends JpaRepository<FacialAnalysis, Long> {
    Page<FacialAnalysis> findByUserId(Long userId, Pageable pageable);
    List<FacialAnalysis> findByUserId(Long userId);
    void deleteByUserId(Long userId);
}
