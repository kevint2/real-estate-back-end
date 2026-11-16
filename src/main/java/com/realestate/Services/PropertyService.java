package com.realestate.Services;

import com.realestate.DataObjects.Property.AvailableForClient;
import com.realestate.DataObjects.Property.CreatePropertyRequest;
import com.realestate.DataObjects.Property.PhotoDto;
import com.realestate.DataObjects.Property.PropertyResponse;
import com.realestate.DataObjects.Property.PropertySummaryResponse;
import com.realestate.DataObjects.Property.UpdatePropertyRequest;
import com.realestate.Models.*;
import com.realestate.Models.UserProperty;
import com.realestate.Repositories.*;
import com.realestate.Security.AgentPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PropertyService {

    private final PropertyRepository propertyRepository;
    private final PropertyPhotoRepository propertyPhotoRepository;
    private final AgencyRepository agencyRepository;
    private final PropertyTypeRepository propertyTypeRepository;
    private final ZoneRepository zoneRepository;
    private final CurrencyRepository currencyRepository;
    private final UserRepository userRepository;
    private final UserPropertyRepository userPropertyRepository;
    private final MeetingRepository meetingRepository;
    private final ClientRepository clientRepository;
    private final CacheEvictionService cacheEviction;


    public List<PropertySummaryResponse> getPropertiesByAgency(Long agencyId) {
        AgentPrincipal principal = getPrincipal();
        if ("ROLE_ADMIN".equals(principal.getRole()) || "ROLE_MASTER".equals(principal.getRole())) {
            return this.summaryByAgencyAdmin(agencyId);
        }
        return this.summaryByAgencyAndAgent(agencyId, principal.getUserId());
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "responseAgencyCache", key = "{#agencyId, #userId}")
    public List<PropertySummaryResponse> summaryByAgencyAndAgent(Long agencyId, Long userId) {
        List<PropertySummaryResponse> items = propertyRepository.findSummaryByAgencyIdAndAgentId(agencyId, userId);
        attachPhotos(items);
        attachAgentNames(items);
        return items;
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "responseAgencyCache", key = "{#agencyId, 'admin'}")
    public List<PropertySummaryResponse> summaryByAgencyAdmin(Long agencyId) {
        List<PropertySummaryResponse> items = propertyRepository.findSummaryByAgencyId(agencyId);
        attachPhotos(items);
        attachAgentNames(items);
        return items;
    }

    private static final int PHOTO_BATCH_SIZE = 1000;

    private void attachPhotos(List<PropertySummaryResponse> items) {
        if (items.isEmpty()) return;
        List<Long> ids = items.stream().map(PropertySummaryResponse::getId).collect(Collectors.toList());
        Map<Long, String> primaryPhotoByPropertyId = new java.util.HashMap<>();
        for (int i = 0; i < ids.size(); i += PHOTO_BATCH_SIZE) {
            List<Long> batch = ids.subList(i, Math.min(i + PHOTO_BATCH_SIZE, ids.size()));
            for (PropertyPhotoRepository.PrimaryPhotoRow row : propertyPhotoRepository.findPrimaryPhotosByPropertyIds(batch)) {
                primaryPhotoByPropertyId.put(row.getPropertyId(), "/realestate/PropertyPhotos/" + row.getFileName());
            }
        }
        items.forEach(item -> {
            String photo = primaryPhotoByPropertyId.get(item.getId());
            item.setPhotoPaths(photo != null ? List.of(photo) : new ArrayList<>());
        });
    }

    private void attachAgentNames(List<PropertySummaryResponse> items) {
        if (items.isEmpty()) return;
        List<Long> ids = items.stream().map(PropertySummaryResponse::getId).collect(Collectors.toList());
        Map<Long, List<String>> namesByPropertyId = new java.util.HashMap<>();
        for (int i = 0; i < ids.size(); i += PHOTO_BATCH_SIZE) {
            List<Long> batch = ids.subList(i, Math.min(i + PHOTO_BATCH_SIZE, ids.size()));
            for (Object[] row : userPropertyRepository.findAgentNamesByPropertyIds(batch)) {
                Long propId = ((Number) row[0]).longValue();
                String name = ((row[1] != null ? row[1] : "") + " " + (row[2] != null ? row[2] : "")).trim();
                namesByPropertyId.computeIfAbsent(propId, k -> new ArrayList<>()).add(name);
            }
        }
        items.forEach(item -> item.setAgentNames(
                namesByPropertyId.getOrDefault(item.getId(), new ArrayList<>())
        ));
    }

    private AgentPrincipal getPrincipal() {
        return (AgentPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    @Transactional
    public PropertyResponse createProperty(CreatePropertyRequest req, Long agencyId, Long createdByUserId) {
        Agency agency = agencyRepository.findById(agencyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agency not found"));

        PropertyType propType = propertyTypeRepository.findById(req.getPropTypeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property type not found"));

        Zone zone = zoneRepository.findById(req.getZoneId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Zone not found"));

        Currency currency = currencyRepository.findById(req.getCurrencyId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Currency not found"));

        List<Long> resolvedAgentIds = (req.getAgentIds() != null && !req.getAgentIds().isEmpty())
                ? req.getAgentIds()
                : List.of(createdByUserId);

        List<User> agents = new ArrayList<>();
        for (Long agentId : resolvedAgentIds) {
            User agent = userRepository.findById(agentId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agent not found"));
            if (agent.getAgency() == null || !agent.getAgency().getId().equals(agencyId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agent does not belong to this agency");
            }
            agents.add(agent);
        }

        Property property = new Property();
        property.setTitle(req.getTitle());
        property.setDescription(req.getDescription());
        property.setPrice(req.getPrice());
        property.setListingType(req.getListingType());
        property.setAddressLine(req.getAddressLine());
        property.setLatitude(req.getLatitude());
        property.setLongitude(req.getLongitude());
        property.setBedrooms(req.getBedrooms());
        property.setBathrooms(req.getBathrooms());
        property.setParkingSpaces(req.getParkingSpaces());
        property.setAreaSqm(req.getAreaSqm());
        property.setPlotSqm(req.getPlotSqm());
        property.setYearBuilt(req.getYearBuilt());
        property.setFloor(req.getFloor());
        property.setTotalFloors(req.getTotalFloors());
        property.setPromotion(req.isPromotion());
        property.setAgency(agency);
        property.setPropType(propType);
        property.setZone(zone);
        property.setCurrency(currency);

        if (req.getPhotoFileNames() != null) {
            for (int i = 0; i < req.getPhotoFileNames().size(); i++) {
                PropertyPhoto photo = new PropertyPhoto();
                photo.setFileName(req.getPhotoFileNames().get(i));
                photo.setImagePosition(i);
                photo.setPrimary(i == 0);
                photo.setProperty(property);
                property.getPhotos().add(photo);
            }
        }

        User createdBy = userRepository.findById(createdByUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        PropertyLog log = new PropertyLog();
        log.setProperty(property);
        log.setChangedBy(createdBy);
        log.setFieldName("created");
        log.setOldValue(null);
        log.setNewValue("Property created");
        property.getLogs().add(log);

        Property saved = propertyRepository.save(property);

        for (User agent : agents) {
            UserProperty up = new UserProperty();
            up.setProperty(saved);
            up.setUser(agent);
            userPropertyRepository.save(up);
        }

        agents.forEach(a -> {
            cacheEviction.evictPropertyCacheForAgent(agencyId, a.getId());
            cacheEviction.evictDashboardForAgent(agencyId, a.getId());
        });
        cacheEviction.evictPublicCacheForAgency(agencyId);

        Property created = propertyRepository.findByIdWithDetails(saved.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));
        return toResponse(created);
    }

    @Transactional
    public PropertyResponse updateProperty(Long propertyId, UpdatePropertyRequest req) {

        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));

        String role = getPrincipal().getRole();
        boolean isAdmin = "ROLE_ADMIN".equals(role) || "ROLE_MASTER".equals(role);
        if (!isAdmin && (property.getListingType() == Property.ListingType.SOLD
                || property.getListingType() == Property.ListingType.RENTED)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only admins can edit a property that is sold or rented");
        }

        Long agencyId = property.getAgency().getId();

        PropertyType propType = propertyTypeRepository.findById(req.getPropTypeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property type not found"));

        Zone zone = zoneRepository.findById(req.getZoneId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Zone not found"));

        Currency currency = currencyRepository.findById(req.getCurrencyId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Currency not found"));

        if (req.getListingType() == Property.ListingType.SOLD
                && property.getListingType() != Property.ListingType.SOLD) {

            List<Client> linkedClients = clientRepository.findActiveByPropertyId(propertyId);

            if (linkedClients.size() > 1) {
                String names = linkedClients.stream()
                        .map(c -> c.getFirstName() + " " + c.getLastName())
                        .collect(java.util.stream.Collectors.joining(", "));

                throw new IllegalStateException(
                        "This property is linked to multiple clients: " + names +
                                ". To mark it as SOLD, keep at most one client assigned to it.");
            }
        }

        property.setTitle(req.getTitle());
        property.setDescription(req.getDescription());
        property.setPrice(req.getPrice());
        property.setListingType(req.getListingType());
        property.setAddressLine(req.getAddressLine());
        property.setLatitude(req.getLatitude());
        property.setLongitude(req.getLongitude());
        property.setBedrooms(req.getBedrooms());
        property.setBathrooms(req.getBathrooms());
        property.setParkingSpaces(req.getParkingSpaces());
        property.setAreaSqm(req.getAreaSqm());
        property.setPlotSqm(req.getPlotSqm());
        property.setYearBuilt(req.getYearBuilt());
        property.setFloor(req.getFloor());
        property.setTotalFloors(req.getTotalFloors());
        property.setPromotion(req.isPromotion());
        property.setPropType(propType);
        property.setZone(zone);
        property.setCurrency(currency);

        propertyRepository.saveAndFlush(property);

        if (req.getAgentIds() != null && !req.getAgentIds().isEmpty()) {
            List<User> newAgents = new ArrayList<>();
            for (Long agentId : req.getAgentIds()) {
                newAgents.add(userRepository.findById(agentId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agent not found")));
            }
            User primaryAgent = newAgents.get(0);
            clientRepository.findActiveByPropertyId(propertyId)
                    .forEach(client -> {
                        client.setAgent(primaryAgent);
                        clientRepository.save(client);
                    });
            userPropertyRepository.deleteByPropertyId(propertyId);
            Property ref = propertyRepository.getReferenceById(propertyId);
            for (User agent : newAgents) {
                UserProperty up = new UserProperty();
                up.setProperty(ref);
                up.setUser(agent);
                userPropertyRepository.save(up);
            }
        }

        Property refreshed = propertyRepository.findByIdWithDetails(propertyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));

        List<Long> agentUserIds = refreshed.getAssignments().stream()
                .map(up -> up.getUser().getId())
                .collect(Collectors.toList());

        if (!agentUserIds.isEmpty()) {
            agentUserIds.forEach(uid -> {
                cacheEviction.evictPropertyCacheForAgent(agencyId, uid);
                cacheEviction.evictDashboardForAgent(agencyId, uid);
            });
        } else {
            cacheEviction.evictPropertyCacheForAgency(agencyId);
            cacheEviction.evictDashboardForAgency(agencyId);
        }

        cacheEviction.evictPublicCacheForAgency(agencyId);

        return toResponse(refreshed);
    }

    @Transactional
    public void deleteProperty(Long propertyId) {
        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));


        Long agencyId = property.getAgency().getId();

        meetingRepository.deleteByPropertyId(propertyId);
        clientRepository.unlinkPropertyFromClients(propertyId);
        userPropertyRepository.deleteByPropertyId(propertyId);
        propertyRepository.delete(property);
        cacheEviction.evictPropertyCacheForAgency(agencyId);
        cacheEviction.evictDashboardForAgency(agencyId);
        cacheEviction.evictPublicCacheForAgency(agencyId);
    }

    public PropertyResponse getPropertyById(Long propertyId) {
        Property property = propertyRepository.findByIdWithDetails(propertyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));
        return toResponse(property);
    }

    public List<AvailableForClient> getPropertiesAvailableForClient(Long agencyId, String role, Long userId) {
        boolean isAdmin = "ROLE_ADMIN".equals(role) || "ROLE_MASTER".equals(role);
        List<Object[]> rows = isAdmin
                ? propertyRepository.findAvailableForClientAssignment(agencyId)
                : propertyRepository.findAvailableForClientAssignmentByAgent(agencyId, userId);

        Map<Long, AvailableForClient> byId = new LinkedHashMap<>();
        for (Object[] r : rows) {
            Long propId = ((Number) r[0]).longValue();
            String propTitle = (String) r[1];
            Long agentId = r[2] != null ? ((Number) r[2]).longValue() : null;
            String firstName = r[3] != null ? (String) r[3] : "";
            String lastName = r[4] != null ? (String) r[4] : "";

            AvailableForClient entry = byId.computeIfAbsent(propId, id ->
                    new AvailableForClient(id, propTitle, new ArrayList<>())
            );
            if (agentId != null) {
                entry.getAgents().add(new AvailableForClient.AgentInfo(agentId, (firstName + " " + lastName).trim()));
            }
        }
        return new ArrayList<>(byId.values());
    }

    private PropertyResponse toResponse(Property p) {
        PropertyResponse res = new PropertyResponse();
        res.setId(p.getId());
        res.setTitle(p.getTitle());
        res.setDescription(p.getDescription());
        res.setPrice(p.getPrice());
        res.setListingType(p.getListingType());
        res.setPropTypeId(p.getPropType().getId());
        res.setPropType(p.getPropType().getName());
        res.setCityId(p.getZone().getCity().getId());
        res.setCity(p.getZone().getCity().getName());
        res.setZoneId(p.getZone().getId());
        res.setZone(p.getZone().getName());
        res.setCurrencyId(p.getCurrency().getId());
        res.setCurrency(p.getCurrency().getCode());
        res.setAddressLine(p.getAddressLine());
        res.setLatitude(p.getLatitude());
        res.setLongitude(p.getLongitude());
        res.setBedrooms(p.getBedrooms());
        res.setBathrooms(p.getBathrooms());
        res.setParkingSpaces(p.getParkingSpaces());
        res.setAreaSqm(p.getAreaSqm());
        res.setPlotSqm(p.getPlotSqm());
        res.setYearBuilt(p.getYearBuilt());
        res.setFloor(p.getFloor());
        res.setTotalFloors(p.getTotalFloors());
        res.setPromotion(Boolean.TRUE.equals(p.getPromotion()));
        res.setAgencyId(p.getAgency().getId());

        List<Long> agentIds = p.getAssignments().stream()
                .map(up -> up.getUser().getId())
                .collect(Collectors.toList());
        List<String> agentNames = p.getAssignments().stream()
                .map(up -> up.getUser().getFirstName() + " " + up.getUser().getLastName())
                .collect(Collectors.toList());
        res.setAgentIds(agentIds);
        res.setAgentNames(agentNames);


        List<String> paths = p.getPhotos().stream()
                .map(PropertyPhoto::getPropertyPhotoPath)
                .collect(java.util.stream.Collectors.toList());
        res.setPhotoPaths(paths);

        List<PhotoDto> photos = p.getPhotos().stream()
                .map(ph -> new PhotoDto(ph.getId(), ph.getPropertyPhotoPath(), ph.isPrimary()))
                .collect(java.util.stream.Collectors.toList());
        res.setPhotos(photos);
        return res;
    }
}
