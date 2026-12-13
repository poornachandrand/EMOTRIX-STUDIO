package com.emotrix.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

/** Request/response records for the REST API. */
public final class Dtos {
    private Dtos() { }

    public record RegisterRequest(@Email @NotBlank String email, @NotBlank @Size(min = 8, max = 100) String password,
                                  @NotBlank @Size(max = 120) String fullName) { }
    public record PasswordResetRequest(@Email @NotBlank String email) { }
    public record PasswordResetConfirm(@NotBlank String token, @NotBlank @Size(min = 8, max = 100) String newPassword) { }

    public record MoodRequest(@NotBlank String mood, @Min(1) @Max(10) Integer intensity,
                              @Size(max = 500) String reason, @Size(max = 100) String duration) { }
    public record MoodResponse(Long id, String mood, Integer intensity, String reason, String duration, String createdAt) { }

    public record BehaviorRequest(LocalDate date, @DecimalMin("0") @DecimalMax("24") Double sleepHours,
                                  @DecimalMin("0") @DecimalMax("24") Double studyHours, Boolean procrastinated,
                                  @Min(0) @Max(50) Integer breaks, Boolean exercised,
                                  @DecimalMin("1") @DecimalMax("10") Double mood,
                                  @DecimalMin("1") @DecimalMax("10") Double motivation) { }

    public record JournalRequest(@NotBlank @Size(max = 4000) String text) { }
    public record JournalResponse(Long id, double polarity, double confidence, String hint, String method,
                                  String caveat, boolean safetyConcern, String safetyMessage, List<String> resources) { }

    public record ConsentRequest(@NotBlank String type, boolean granted) { }

    public record CompanionMessage(@NotBlank @Size(max = 2000) String text) { }
    public record CompanionResponse(String text, boolean safetyTriggered, List<String> resources, boolean finished,
                                    String engine) { }

    public record FeedbackRequest(String status, @Min(1) @Max(5) Integer rating, @Size(max = 1000) String note) { }

    public record StudyStart(@NotBlank @Size(max = 120) String subject, @Min(0) Integer plannedTasks) { }
    public record StudyStop(@Min(0) Integer completedTasks, @Min(0) Integer breaksTaken) { }

    public record FaceResultRequest(@NotBlank String label, @DecimalMin("0") @DecimalMax("1") Double confidence,
                                    String studentCorrection) { }
    public record VoiceResultRequest(@DecimalMin("0") Double durationSec, Double meanDb, Double voicedFraction,
                                     Integer pauseCount, Double medianPitchHz) { }

    public record FusionRequest(String selfReportedMood, String text, String faceLabel, Double faceConfidence,
                                String voiceNote, String studentCorrection) { }

    public record AppointmentRequest(@NotNull Long counselorId, java.time.Instant requestedFor, @Size(max = 1000) String note) { }
    public record AppointmentUpdate(@NotBlank String status, @Size(max = 1000) String counselorNote) { }
}
