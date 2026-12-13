package com.emotrix.repository;

import com.emotrix.entity.MoodEntry;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MoodEntryRepository extends JpaRepository<MoodEntry, Long> {
    Page<MoodEntry> findByUserId(Long userId, Pageable pageable);
    List<MoodEntry> findByUserId(Long userId);
    void deleteByUserId(Long userId);
}
