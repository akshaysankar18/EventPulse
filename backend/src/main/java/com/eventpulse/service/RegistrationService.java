package com.eventpulse.service;

import com.eventpulse.dto.request.IndividualRegistrationRequest;
import com.eventpulse.dto.request.TeamRegistrationRequest;
import com.eventpulse.dto.response.ParticipantOverviewResponse;
import com.eventpulse.dto.response.RegistrationResponse;
import com.eventpulse.dto.response.WaitlistStatusResponse;
import java.util.List;

public interface RegistrationService {
    RegistrationResponse registerIndividual(Long userId, IndividualRegistrationRequest request);
    RegistrationResponse registerTeam(Long userId, TeamRegistrationRequest request);
    RegistrationResponse cancelRegistration(Long userId, Long registrationId);
    List<RegistrationResponse> getMyRegistrations(Long userId);
    RegistrationResponse getRegistrationById(Long userId, Long registrationId);
    ParticipantOverviewResponse getParticipantOverview(Long userId);

    WaitlistStatusResponse getWaitlistStatus(Long eventId, Long currentUserIdOrNull);
    List<RegistrationResponse> getOrganizerEventRegistrations(Long organizerId, Long eventId, String status, String type, String search);
    List<RegistrationResponse> getOrganizerWaitlist(Long organizerId, Long eventId);
    String exportRegistrationsCsv(Long organizerId, Long eventId);
}
