package com.emotrix.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.emotrix.entity.*;
import com.emotrix.exception.ConsentRequiredException;
import com.emotrix.repository.AppUserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CounselorAccessServiceTest {
    private final AppUserRepository users = mock(AppUserRepository.class);
    private final ConsentService consent = mock(ConsentService.class);
    private final StudentDataService data = mock(StudentDataService.class);
    private final AuditService audit = mock(AuditService.class);
    private final CounselorAccessService service = new CounselorAccessService(users, consent, data, audit);

    @Test void deniedWithoutStudentConsentAndAudited() {
        AppUser counselor = new AppUser(); counselor.id = 1L; counselor.role = Role.COUNSELOR;
        AppUser student = new AppUser(); student.id = 2L; student.role = Role.STUDENT; student.fullName = "S";
        when(users.findById(2L)).thenReturn(Optional.of(student));
        when(consent.has(2L, ConsentType.COUNSELOR_SHARING)).thenReturn(false);
        assertThrows(ConsentRequiredException.class, () -> service.studentSummary(counselor, 2L));
        verify(audit).log(eq(1L), eq("COUNSELOR_ACCESS_DENIED"), any());
        verifyNoInteractions(data);
    }
}
