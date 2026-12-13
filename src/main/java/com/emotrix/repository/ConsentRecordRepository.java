package com.emotrix.repository;

import com.emotrix.entity.ConsentRecord;
import com.emotrix.entity.ConsentType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsentRecordRepository extends JpaRepository<ConsentRecord, Long> {
    Optional<ConsentRecord> findFirstByUserIdAndTypeOrderByCreatedAtDescIdDesc(Long userId, ConsentType type);
    List<ConsentRecord> findByUserIdOrderByCreatedAtAsc(Long userId);
    void deleteByUserId(Long userId);
}
