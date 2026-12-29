package com.lumora.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public final class LumusDTO {
    private LumusDTO() {}

    public enum Priority { BALANCED, GROWTH, INVENTORY, TARGET }
    public enum Risk { CAUTIOUS, BALANCED, BOLD }

    public record Profile(@NotNull Priority priority, @NotNull Risk risk,
                          @NotNull @Size(max = 500) String strategy) {}

    public record Question(@NotBlank @Size(max = 600) String question,
                           @NotNull LocalDate from, @NotNull LocalDate to) {}

    public record Evidence(String label, String value, String source) {}

    public record Answer(String mode, String title, String answer,
                         List<String> actions, List<Evidence> evidence,
                         String period, String limitation) {}

    public record Overview(Profile profile, boolean localConfigured, String mode,
                           String company, String executive) {}
}
