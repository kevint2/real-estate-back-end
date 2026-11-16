package com.realestate.Security;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AgentPrincipal {
    private final String email;
    private final Long agencyId;
    private final Long userId;
    private final String role;
}