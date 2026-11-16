package com.realestate.DataObjects.Auth;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;


@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuthResponse {

    private String  token;
    private Boolean requires2FA;
    private Boolean requiresAgencyRegistration;
    private String  setupToken;

    private Long   userId;
    private String email;
    private String firstName;
    private String lastName;
    private String role;
    private Long   agencyId;

    public boolean isRequires2FA() {
        return Boolean.TRUE.equals(requires2FA);
    }

    public boolean isRequiresAgencyRegistration() {
        return Boolean.TRUE.equals(requiresAgencyRegistration);
    }
}
