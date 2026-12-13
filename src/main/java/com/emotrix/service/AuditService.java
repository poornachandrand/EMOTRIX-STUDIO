package com.emotrix.service;

import com.emotrix.entity.AuditLog;
import com.emotrix.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final AuditLogRepository repo;
    public AuditService(AuditLogRepository repo) { this.repo = repo; }

    public void log(Long actorId, String action, String detail) {
        AuditLog a = new AuditLog();
        a.actorId = actorId;
        a.action = action;
        a.detail = detail != null && detail.length() > 500 ? detail.substring(0, 500) : detail;
        repo.save(a);
    }
}
