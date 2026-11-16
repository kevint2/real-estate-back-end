package com.realestate.Services;

import com.realestate.DataObjects.Client.ClientPropertySummary;
import com.realestate.DataObjects.Client.ClientResponse;
import com.realestate.DataObjects.Client.CreateClientRequest;
import com.realestate.DataObjects.Client.UpdateClientRequest;
import com.realestate.Models.*;
import com.realestate.Repositories.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ClientService {

    private final ClientRepository clientRepository;
    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;
    private final MeetingRepository meetingRepository;
    private final CacheEvictionService cacheEviction;
    private final DealRepository dealRepository;


    public List<ClientResponse> getAllByAgency(Long agencyId, Long userId, String role) {
        if ("ROLE_ADMIN".equals(role) || "ROLE_MASTER".equals(role)) {
            return clientRepository.findByAgencyId(agencyId);
        } else {
            return clientRepository.findByAgencyIdAndAgentId(agencyId, userId);
        }
    }

    public ClientResponse getById(Long id, Long agencyId) {
        Client c = findOrThrow(id);
        assertBelongsToAgency(c, agencyId);
        return toResponse(c);
    }


    @Transactional
    public List<ClientResponse> create(CreateClientRequest req, Long agencyId) {
        List<Long> propertyIds = req.getPropertyAgentPairs().stream()
                .map(CreateClientRequest.PropertyAgentPair::getPropertyId)
                .toList();

        List<Long> alreadyAssigned = req.getEmail() != null
                ? clientRepository.findAssignedPropertyIds(req.getEmail(), propertyIds)
                : List.of();

        List<ClientResponse> results = new ArrayList<>();

        for (CreateClientRequest.PropertyAgentPair pair : req.getPropertyAgentPairs()) {
            if (alreadyAssigned.contains(pair.getPropertyId())) continue;

            User agent = userRepository.findById(pair.getAgentId())
                    .orElseThrow(() -> new EntityNotFoundException("Agent not found: " + pair.getAgentId()));

            Client client = buildClient(req, agent);
            applyProperty(client, pair.getPropertyId(), agencyId);
            results.add(toResponse(clientRepository.save(client)));
        }

        if (results.isEmpty()) {
            throw new IllegalStateException(
                    "All selected properties already have a client with this email assigned.");
        }

        cacheEviction.evictDashboardForAgency(agencyId);
        return results;
    }

    @Transactional
    public List<ClientResponse> update(Long id, UpdateClientRequest req, Long agencyId) {
        Client client = findOrThrow(id);
        assertBelongsToAgency(client, agencyId);
        applyPersonalDetails(client, req);

        if (req.getPropertyId() != null) {
            Property property = propertyRepository.findById(req.getPropertyId())
                    .orElseThrow(() -> new EntityNotFoundException("Property not found: " + req.getPropertyId()));
            if (!property.getAgency().getId().equals(agencyId)) {
                throw new EntityNotFoundException("Property not found: " + req.getPropertyId());
            }
            client.setProperty(property);

            if (req.getAgentId() != null) {
                User agent = userRepository.findById(req.getAgentId())
                        .orElseThrow(() -> new EntityNotFoundException("Agent not found: " + req.getAgentId()));
                client.setAgent(agent);
            }
        }

        ClientResponse res = toResponse(clientRepository.save(client));
        Long agentId = client.getAgent() != null ? client.getAgent().getId() : null;
        if (agentId != null) {
            cacheEviction.evictDashboardForAgent(agencyId, agentId);
        } else {
            cacheEviction.evictDashboardForAgency(agencyId);
        }
        return List.of(res);
    }

    @Transactional
    public void delete(Long id, Long agencyId) {
        Client client = findOrThrow(id);
        assertBelongsToAgency(client, agencyId);

        if (dealRepository.existsByClientId(id)) {
            throw new IllegalStateException(
                    "Cannot delete client with active deals. Close or delete the deal first."
            );
        }

        Long agentId = client.getAgent() != null ? client.getAgent().getId() : null;
        meetingRepository.deleteByClientId(id);
        clientRepository.delete(client);

        if (agentId != null) {
            cacheEviction.evictDashboardForAgent(agencyId, agentId);
        } else {
            cacheEviction.evictDashboardForAgency(agencyId);
        }
    }

    private void applyProperty(Client client, Long propertyId, Long agencyId) {
        if (propertyId != null) {
            Property property = propertyRepository.findById(propertyId)
                    .orElseThrow(() -> new EntityNotFoundException("Property not found: " + propertyId));
            if (!property.getAgency().getId().equals(agencyId)) {
                throw new EntityNotFoundException("Property not found: " + propertyId);
            }
            boolean isClosedListing = property.getListingType() == Property.ListingType.SOLD
                    || property.getListingType() == Property.ListingType.RENTED;

            if (isClosedListing) {
                boolean takenByOther = clientRepository.findActiveByPropertyId(propertyId)
                        .stream()
                        .anyMatch(c -> !c.getId().equals(client.getId()));
                if (takenByOther) {
                    throw new IllegalStateException(
                            "This property is already assigned to another client.");
                }
            }
            client.setProperty(property);
            if (isClosedListing) {
                client.setActive(true);
                client.setStatus(ClientStatus.ACTIVE);
            }
        }
    }

    private Client findOrThrow(Long id) {
        return clientRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Client not found: " + id));
    }

    private void assertBelongsToAgency(Client c, Long agencyId) {
        if (!clientRepository.existsByIdAndAgencyId(c.getId(), agencyId)) {
            throw new EntityNotFoundException("Client not found: " + c.getId());
        }
    }

    private Client buildClient(CreateClientRequest req, User agent) {
        Client client = new Client();
        client.setFirstName(req.getFirstName());
        client.setLastName(req.getLastName());
        client.setEmail(req.getEmail());
        client.setPhone(req.getPhone());
        client.setNotes(req.getNotes());
        client.setSource(req.getSource() != null ? req.getSource() : "Manual");
        client.setActive(true);
        client.setAgent(agent);
        client.setStatus(ClientStatus.POTENTIAL);
        return client;
    }

    private void applyPersonalDetails(Client client, UpdateClientRequest req) {
        client.setFirstName(req.getFirstName());
        client.setLastName(req.getLastName());
        client.setEmail(req.getEmail());
        client.setPhone(req.getPhone());
        client.setNotes(req.getNotes());
        client.setSource(req.getSource());
        client.setActive(req.isActive());
        if (req.getStatus() != null) {
            try {
                ClientStatus status = ClientStatus.valueOf(req.getStatus());
                client.setStatus(status);
                if (status == ClientStatus.INACTIVE) {
                    client.setActive(false);
                } else if (status == ClientStatus.ACTIVE) {
                    client.setActive(true);
                }
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid status value: " + req.getStatus());
            }
        }
    }

    private ClientResponse toResponse(Client c) {
        return ClientResponse.builder()
                .id(c.getId())
                .firstName(c.getFirstName())
                .lastName(c.getLastName())
                .email(c.getEmail())
                .phone(c.getPhone())
                .notes(c.getNotes())
                .source(c.getSource())
                .active(c.isActive())
                .createdAt(c.getCreatedAt())
                .status(c.getStatus() != null ? c.getStatus().name() : null)
                .propertyAssignments(c.getProperty() != null
                        ? List.of(toPropertySummary(c.getProperty(), c.getAgent()))
                        : List.of())
                .build();
    }

    private ClientPropertySummary toPropertySummary(Property p, User agent) {
        String agentName = agent != null
                ? agent.getFirstName() + " " + agent.getLastName()
                : null;
        return new ClientPropertySummary(
                p.getId(),
                p.getTitle(),
                agent != null ? agent.getId() : null,
                agentName
        );
    }
}
