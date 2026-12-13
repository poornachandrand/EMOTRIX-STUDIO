package com.emotrix.repository;

import com.emotrix.entity.StudentProblem;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentProblemRepository extends JpaRepository<StudentProblem, Long> {
    Page<StudentProblem> findByUserId(Long userId, Pageable pageable);
    List<StudentProblem> findByUserId(Long userId);
    void deleteByUserId(Long userId);
}
