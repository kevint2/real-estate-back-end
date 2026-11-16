package com.realestate.DataObjects.User;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateUserRequest {

    @NotBlank
    private String firstName;

    @NotBlank
    private String lastName;

    private String phone;
    private String photoUrl;
    private boolean active;
    private String username;

    @Email
    private String email;

    @Size(min = 8, message = "Password must be at least 8 characters")
    private String newPassword;

    // Agent profile fields (only applied when user has ROLE_AGENT)
    private String publicTitle;
    private String specialty;
    private String bio;
    private Integer yearsExperience;
    private String languagesCsv;
    private String areasCsv;
    private String licenseNumber;
    private String linkedinUrl;
    private String instagramUrl;
    private String facebookUrl;
}
