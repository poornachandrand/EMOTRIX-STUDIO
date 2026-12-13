package com.emotrix.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.emotrix.entity.*;
import com.emotrix.exception.ConflictException;
import com.emotrix.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class AccountServiceTest {
    private final AppUserRepository users = mock(AppUserRepository.class);
    private final AccountService service = new AccountService(users, new BCryptPasswordEncoder(),
            mock(ConsentRecordRepository.class), mock(MoodEntryRepository.class), mock(BehavioralRecordRepository.class),
            mock(JournalEntryRepository.class), mock(StudySessionRepository.class), mock(StudentProblemRepository.class),
            mock(RecommendationEntityRepository.class), mock(FacialAnalysisRepository.class), mock(VoiceAnalysisRepository.class),
            mock(AppointmentRepository.class), mock(AuditService.class));

    @Test void registersWithBCryptHash() {
        when(users.existsByEmailIgnoreCase(any())).thenReturn(false);
        when(users.save(any(AppUser.class))).thenAnswer(i -> i.getArgument(0));
        AppUser u = service.register("Stu@Example.com", "password123", "Stu", Role.STUDENT);
        assertEquals("stu@example.com", u.email);
        assertNotEquals("password123", u.passwordHash);
        assertTrue(new BCryptPasswordEncoder().matches("password123", u.passwordHash));
    }
    @Test void rejectsInvalidEmailShortPasswordAndDuplicates() {
        assertThrows(IllegalArgumentException.class, () -> service.register("nope", "password123", "A", Role.STUDENT));
        assertThrows(IllegalArgumentException.class, () -> service.register("a@b.co", "short", "A", Role.STUDENT));
        when(users.existsByEmailIgnoreCase("a@b.co")).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.register("a@b.co", "password123", "A", Role.STUDENT));
    }
    @Test void deletionRemovesUserAfterChildData() {
        AppUser u = new AppUser(); u.id = 3L;
        when(users.findById(3L)).thenReturn(java.util.Optional.of(u));
        service.deleteAccount(3L);
        verify(users).delete(u);
    }
}
