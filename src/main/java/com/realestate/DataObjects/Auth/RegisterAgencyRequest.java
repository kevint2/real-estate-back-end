package com.realestate.DataObjects.Auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterAgencyRequest {

    @NotBlank
    private String setupToken;

    @NotBlank
    private String agencyName;

    @NotBlank(message = "Email is required")
    @Email(regexp = "^[A-Za-z0-9]+([._%+\\-][A-Za-z0-9]+)*@[A-Za-z0-9\\-]+(\\.[A-Za-z0-9\\-]+)+$", message = "Invalid email format")
    private String agencyEmail;

    @NotBlank
    private String agencyPhone;

    @NotBlank
    private String agencyAddress;

    private String agencyNipt;
}