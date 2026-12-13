package com.emotrix.repository;

import com.emotrix.entity.JournalEntry;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, Long> {
    Page<JournalEntry> findByUserId(Long userId, Pageable pageable);
    List<JournalEntry> findByUserId(Long userId);
    void deleteByUserId(Long userId);
}
