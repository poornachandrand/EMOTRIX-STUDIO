package com.emotrix.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.emotrix.entity.*;
import com.emotrix.exception.ConsentRequiredException;
import com.emotrix.repository.ConsentRecordRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ConsentServiceTest {
    private final ConsentRecordRepository repo = mock(ConsentRecordRepository.class);
    private final AuditService audit = mock(AuditService.class);
    private final ConsentService service = new ConsentService(repo, audit);

    private ConsentRecord rec(boolean granted) { ConsentRecord c = new ConsentRecord(); c.granted = granted; return c; }

    @Test void noRecordMeansNoConsent() {
        when(repo.findFirstByUserIdAndTypeOrderByCreatedAtDescIdDesc(1L, ConsentType.CAMERA)).thenReturn(Optional.empty());
        assertFalse(service.has(1L, ConsentType.CAMERA));
        assertThrows(ConsentRequiredException.class, () -> service.require(1L, ConsentType.CAMERA));
    }
    @Test void latestDecisionWins() {
        when(repo.findFirstByUserIdAndTypeOrderByCreatedAtDescIdDesc(1L, ConsentType.MICROPHONE)).thenReturn(Optional.of(rec(false)));
        assertFalse(service.has(1L, ConsentType.MICROPHONE));
        when(repo.findFirstByUserIdAndTypeOrderByCreatedAtDescIdDesc(1L, ConsentType.MICROPHONE)).thenReturn(Optional.of(rec(true)));
        assertTrue(service.has(1L, ConsentType.MICROPHONE));
    }
    @Test void recordingConsentIsAudited() {
        AppUser u = new AppUser(); u.id = 7L;
        service.record(u, ConsentType.CAMERA, true);
        verify(repo).save(any(ConsentRecord.class));
        verify(audit).log(eq(7L), eq("CONSENT_GRANTED"), eq("CAMERA"));
    }
}
