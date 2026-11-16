package com.realestate.DataObjects.User;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserResponse {
    private Long id;
    private String firstName;
    private String lastName;
    private String username;
    private String email;
    private String phone;
    private String role;
    private Long agencyId;
    private String agencyName;
    private boolean active;
    private boolean twoFaEnabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private AgentProfileDTO agentProfile;
}
