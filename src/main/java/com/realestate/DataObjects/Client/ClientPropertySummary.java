package com.realestate.DataObjects.Client;

public record ClientPropertySummary(
        Long propertyId,
        String propertyTitle,
        Long agentId,
        String agentName
) {
}