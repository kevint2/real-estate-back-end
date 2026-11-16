package com.realestate.DataObjects.Meeting;

import java.time.LocalDateTime;

public record MeetingResponse(
        Long id,
        String clientName,
        String propertyTitle,
        String agentName,
        LocalDateTime scheduledAt,
        String status
) {}
