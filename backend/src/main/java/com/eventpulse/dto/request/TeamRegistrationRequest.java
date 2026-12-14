package com.eventpulse.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record TeamRegistrationRequest(
    @NotNull(message = "Event ID is required")
    Long eventId,

    @NotBlank(message = "Team name is required")
    @Size(min = 2, max = 120)
    String teamName,

    @NotEmpty(message = "Team members list cannot be empty")
    @Valid
    List<TeamMemberRequest> members,

    boolean joinWaitlist
) {
    public record TeamMemberRequest(
        @NotBlank(message = "Member full name is required")
        @Size(min = 2, max = 120)
        String fullName,

        @NotBlank(message = "Member email is required")
        @Email(message = "Valid email is required for each member")
        @Size(max = 180)
        String email
    ) {}
}
