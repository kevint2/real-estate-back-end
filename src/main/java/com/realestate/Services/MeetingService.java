package com.realestate.Services;

import com.realestate.DataObjects.Meeting.MeetingRequest;
import com.realestate.DataObjects.Meeting.MeetingResponse;
import com.realestate.Models.Client;
import com.realestate.Models.Meeting;
import com.realestate.Models.Property;
import com.realestate.Models.User;
import com.realestate.Repositories.ClientRepository;
import com.realestate.Repositories.MeetingRepository;
import com.realestate.Repositories.PropertyRepository;
import com.realestate.Repositories.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MeetingService {

    private final MeetingRepository meetingRepository;
    private final UserRepository userRepository;
    private final PropertyRepository propertyRepository;
    private final ClientRepository clientRepository;

    @Transactional
    public MeetingResponse create(MeetingRequest req, Long agencyId, Long userId, String role) {
        Long resolvedAgentId = isAdmin(role) && req.getAgentId() != null
                ? req.getAgentId()
                : userId;

        User agent = userRepository.findById(resolvedAgentId)
                .orElseThrow(() -> new EntityNotFoundException("Agent not found"));

        Property property = propertyRepository.findById(req.getPropertyId())
                .orElseThrow(() -> new EntityNotFoundException("Property not found"));

        Client client = clientRepository.findById(req.getClientId())
                .orElseThrow(() -> new EntityNotFoundException("Client not found"));
        Meeting meeting = new Meeting();
        meeting.setScheduledAt(req.getScheduledAt());
        meeting.setStatus("PLANNED");
        meeting.setAgent(agent);
        meeting.setProperty(property);
        meeting.setClient(client);

        Meeting saved = meetingRepository.save(meeting);
        return meetingRepository.findProjectedById(saved.getId())
                .orElseThrow(() -> new EntityNotFoundException("Meeting not found"));
    }

    private boolean isAdmin(String role) {
        return "ROLE_ADMIN".equals(role) || "ROLE_MASTER".equals(role);
    }

    public List<MeetingResponse> getAll(Long agencyId, Long userId, String role) {
        return isAdmin(role)
                ? meetingRepository.findAllByAgency(agencyId)
                : meetingRepository.findAllByAgencyAndAgent(agencyId, userId);
    }

    public List<MeetingResponse> getToday(Long agencyId, Long userId, String role) {
        LocalDateTime start = LocalDate.now().atStartOfDay();
        LocalDateTime end = start.plusDays(1);
        return isAdmin(role)
                ? meetingRepository.findTodayByAgency(agencyId, start, end)
                : meetingRepository.findTodayByAgencyAndAgent(agencyId, userId, start, end);
    }

    public List<MeetingResponse> getUpcoming(Long agencyId, Long userId, String role) {
        return isAdmin(role)
                ? meetingRepository.findUpcomingByAgency(agencyId, LocalDateTime.now())
                : meetingRepository.findUpcomingByAgencyAndAgent(agencyId, userId, LocalDateTime.now());
    }

    public List<MeetingResponse> getMonth(Long agencyId, Long userId, String role) {
        LocalDateTime start = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        LocalDateTime end = start.plusMonths(1);
        return isAdmin(role)
                ? meetingRepository.findMonthByAgency(agencyId, start, end)
                : meetingRepository.findMonthByAgencyAndAgent(agencyId, userId, start, end);
    }
    @Transactional
    public void delete(Long id, Long agencyId) {
        Meeting meeting = meetingRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Meeting not found"));
        if (!meeting.getProperty().getAgency().getId().equals(agencyId)) {
            throw new AccessDeniedException("Meeting does not belong to your agency");
        }
        meetingRepository.delete(meeting);
    }

    @Transactional
    public MeetingResponse updateStatus(Long id, String status, String notes, Long agencyId) {
        Meeting meeting = meetingRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Meeting not found"));

        meeting.setStatus(status);
        if (notes != null) meeting.setNotes(notes);
        meetingRepository.save(meeting);

        return meetingRepository.findProjectedById(id)
                .orElseThrow(() -> new EntityNotFoundException("Meeting not found"));
    }
}
