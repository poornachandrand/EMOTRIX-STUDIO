package com.emotrix.repository;

import com.emotrix.entity.StudySession;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudySessionRepository extends JpaRepository<StudySession, Long> {
    Page<StudySession> findByUserId(Long userId, Pageable pageable);
    List<StudySession> findByUserId(Long userId);
    void deleteByUserId(Long userId);
}
