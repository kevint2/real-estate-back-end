package com.realestate.DataObjects.User;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AgentSetupRequest {

    @NotBlank
    private String setupToken;

    @NotBlank
    @Size(min = 8)
    private String password;
}