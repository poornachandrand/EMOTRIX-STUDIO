package com.emotrix.repository;

import com.emotrix.entity.VoiceAnalysis;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VoiceAnalysisRepository extends JpaRepository<VoiceAnalysis, Long> {
    Page<VoiceAnalysis> findByUserId(Long userId, Pageable pageable);
    List<VoiceAnalysis> findByUserId(Long userId);
    void deleteByUserId(Long userId);
}
