package com.realestate.DataObjects.Property;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AvailableForClient {
    private Long id;
    private String propertyTitle;
    private List<AgentInfo> agents;

    public AvailableForClient(Long id, String propertyTitle, List<AgentInfo> agents) {
        this.id = id;
        this.propertyTitle = propertyTitle;
        this.agents = agents;
    }



    @Data
    @AllArgsConstructor
    public static class AgentInfo {
        private Long agentId;
        private String agentName;
    }
}
