package com.lumora.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public final class LumusDTO {
    private LumusDTO() {}

    public enum Priority { BALANCED, GROWTH, INVENTORY, TARGET }
    public enum Risk { CAUTIOUS, BALANCED, BOLD }

    public record Directive(@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{1,60}") String id,
                            @NotBlank @Size(max = 500) String text) {}

    // strategy is retained as a legacy input/output for clients from v0.2.
    public record Profile(@NotNull Priority priority, @NotNull Risk risk,
                          @Size(max = 500) String strategy,
                          @Size(max = 20) List<@NotNull @Valid Directive> directives) {}

    public record Question(@NotBlank @Size(max = 600) String question,
                           @NotNull LocalDate from, @NotNull LocalDate to,
                           @Size(max = 4) List<@NotBlank @Size(max = 600) String> recentQuestions) {}

    public record Evidence(String label, String value, String source) {}

    public record Answer(String mode, String title, String answer,
                         List<String> actions, List<Evidence> evidence,
                         String period, String limitation) {}

    public record Overview(Profile profile, boolean localConfigured, String mode,
                           String company, String executive) {}
}
