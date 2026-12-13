package com.emotrix.service;

import com.emotrix.entity.AppUser;
import com.emotrix.entity.ConsentRecord;
import com.emotrix.entity.ConsentType;
import com.emotrix.exception.ConsentRequiredException;
import com.emotrix.repository.ConsentRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsentService {
    private final ConsentRecordRepository repo;
    private final AuditService audit;

    public ConsentService(ConsentRecordRepository repo, AuditService audit) { this.repo = repo; this.audit = audit; }

    @Transactional
    public void record(AppUser user, ConsentType type, boolean granted) {
        ConsentRecord c = new ConsentRecord();
        c.user = user; c.type = type; c.granted = granted;
        repo.save(c);
        audit.log(user.id, granted ? "CONSENT_GRANTED" : "CONSENT_WITHDRAWN", type.name());
    }

    /** Latest decision wins; no record means no consent. */
    @Transactional(readOnly = true)
    public boolean has(Long userId, ConsentType type) {
        return repo.findFirstByUserIdAndTypeOrderByCreatedAtDescIdDesc(userId, type).map(c -> c.granted).orElse(false);
    }

    public void require(Long userId, ConsentType type) {
        if (!has(userId, type)) throw new ConsentRequiredException("Consent for " + type + " has not been given");
    }
}
