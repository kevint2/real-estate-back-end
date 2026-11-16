package com.realestate.Services;

import com.realestate.Repositories.PropertyRepository;
import com.realestate.Security.AgentPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service("permissionService")
@RequiredArgsConstructor
public class PermissionService {

    private final PropertyRepository propertyRepository;

    public boolean belongsToAgency(Long agencyId) {
        return getPrincipal().getAgencyId().equals(agencyId);
    }

    public boolean canAccessProperty(Long propertyId) {
        AgentPrincipal principal = getPrincipal();
        String role = principal.getRole();
        if ("ROLE_ADMIN".equals(role) || "ROLE_MASTER".equals(role)) {
            return true;
        }
        return propertyRepository.existsByIdAndAgentId(propertyId, principal.getUserId());
    }

    private AgentPrincipal getPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (AgentPrincipal) auth.getPrincipal();
    }
}
