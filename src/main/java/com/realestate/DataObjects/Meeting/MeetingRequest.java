package com.realestate.DataObjects.Meeting;
import lombok.Getter;
import org.springframework.cglib.core.Local;

import java.time.LocalDateTime;
@Getter
public class MeetingRequest {
    private LocalDateTime scheduledAt;
    private Long agentId;
    private Long propertyId;
    private Long clientId;
}
