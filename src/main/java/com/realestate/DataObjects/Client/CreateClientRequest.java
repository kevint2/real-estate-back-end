package com.realestate.DataObjects.Client;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class CreateClientRequest {

    @NotBlank(message = "First name is required")
    private String firstName;

    @NotBlank(message = "Last name is required")
    private String lastName;

    @Email(message = "Invalid email address")
    private String email;

    private String phone;
    private String notes;
    private String source;
    private List<PropertyAgentPair> propertyAgentPairs = new ArrayList<>();

    @Getter
    @Setter
    @NoArgsConstructor
    public static class PropertyAgentPair {
        private Long propertyId;
        private Long agentId;
    }
}