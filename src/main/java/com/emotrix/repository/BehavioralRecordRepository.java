package com.emotrix.repository;

import com.emotrix.entity.BehavioralRecord;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BehavioralRecordRepository extends JpaRepository<BehavioralRecord, Long> {
    Optional<BehavioralRecord> findByUserIdAndRecordDate(Long userId, LocalDate date);
    List<BehavioralRecord> findByUserIdAndRecordDateGreaterThanEqualOrderByRecordDateAsc(Long userId, LocalDate from);
    List<BehavioralRecord> findByUserId(Long userId);
    Page<BehavioralRecord> findByUserId(Long userId, Pageable pageable);
    void deleteByUserId(Long userId);
}
