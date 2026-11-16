package com.realestate.DataObjects.Client;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientResponse {
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String notes;
    private String source;
    private List<ClientPropertySummary> propertyAssignments;
    private boolean active;
    private LocalDateTime createdAt;
    private String status;

    // JPQL projection constructor â€” flat fields, builds propertyAssignments internally
    public ClientResponse(Long id, String firstName, String lastName, String email, String phone,
                          String notes, String source, boolean active, LocalDateTime createdAt,
                          String status, Long propertyId, String propertyTitle,
                          Long agentId, String agentName) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.notes = notes;
        this.source = source;
        this.active = active;
        this.createdAt = createdAt;
        this.status = status;
        this.propertyAssignments = propertyId != null
                ? List.of(new ClientPropertySummary(propertyId, propertyTitle, agentId, agentName))
                : List.of();
    }
}