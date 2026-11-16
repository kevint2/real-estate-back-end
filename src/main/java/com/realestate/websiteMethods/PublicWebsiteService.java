package com.realestate.websiteMethods;

import com.realestate.DataObjects.Property.PropertyInquiryProjection;
import com.realestate.Models.*;
import com.realestate.Models.Property.ListingType;
import com.realestate.DataObjects.User.SpecialtyDto;
import com.realestate.Repositories.*;
import com.realestate.Services.MailService;
import com.realestate.websiteMethods.PublicWebsiteDto.*;
import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PublicWebsiteService {

    private final MailService mailService;
    private final AgencyRepository agencyRepository;
    private final PropertyRepository propertyRepository;
    private final PropertyPhotoRepository propertyPhotoRepository;
    private final UserRepository userRepository;
    private final AgentProfileRepository agentProfileRepository;
    private final ClientRepository clientRepository;
    private final SpecialtyRepository specialtyRepository;
    private final UserPropertyRepository userPropertyRepository;

    @Cacheable(value = "publicSiteData", key = "#agencyId")
    public PublicSiteDataResponse getSiteData(Long agencyId) {
        ensureAgencyExists(agencyId);

        // Only load promoted properties for featured section
        List<PublicPropertyRow> featuredRows = propertyRepository.findFeaturedByAgencyId(agencyId);

        List<Long> featuredIds = featuredRows.stream().map(PublicPropertyRow::getId).toList();
        if (!featuredIds.isEmpty()) {
            Map<Long, String> photoByPropId = new HashMap<>();
            for (PropertyPhotoRepository.PrimaryPhotoRow r : propertyPhotoRepository.findPrimaryPhotosByPropertyIds(featuredIds)) {
                photoByPropId.put(r.getPropertyId(), r.getFileName());
            }
            Map<Long, Long> agentByPropId = new LinkedHashMap<>();
            for (Object[] r : userPropertyRepository.findAgentIdsByPropertyIds(featuredIds)) {
                agentByPropId.putIfAbsent(((Number) r[0]).longValue(), ((Number) r[1]).longValue());
            }
            featuredRows.forEach(row -> {
                row.setPhotoFileName(photoByPropId.get(row.getId()));
                row.setAgentId(agentByPropId.get(row.getId()));
            });
        }

        List<PublicPropertyDto> featuredProperties = featuredRows.stream()
                .limit(8)
                .map(row -> rowsToPublicProperty(List.of(row)))
                .collect(Collectors.toList());

        Map<Long, AgentProfile> profileByUserId = agentProfileRepository.findPublicByAgencyId(agencyId).stream()
                .collect(Collectors.toMap(ap -> ap.getUser().getId(), ap -> ap));

        List<User> activeAgents = userRepository.findActiveAgentsByAgencyId(agencyId);

        List<Long> agentIds = activeAgents.stream().map(User::getId).toList();
        Map<Long, Long> soldByAgent = new HashMap<>();
        if (!agentIds.isEmpty()) {
            for (Object[] r : propertyRepository.countSoldByAgentIds(agencyId, agentIds)) {
                soldByAgent.put(((Number) r[0]).longValue(), ((Number) r[1]).longValue());
            }
        }

        List<PublicAgentDto> topAgents = activeAgents.stream()
                .map(user -> {
                    PublicAgentDto dto = toPublicAgentSummary(user, profileByUserId.get(user.getId()), List.of());
                    dto.setSold(soldByAgent.getOrDefault(user.getId(), 0L));
                    return dto;
                })
                .sorted(Comparator.comparingLong((PublicAgentDto dto) ->
                        dto.getSold() != null ? dto.getSold() : 0L).reversed())
                .limit(4)
                .collect(Collectors.toList());

        // Lightweight aggregate queries â€” no bulk row loading
        Set<String> citySet = new TreeSet<>();
        Map<String, Set<String>> zonesByCityMap = new LinkedHashMap<>();
        for (Object[] pair : propertyRepository.findCityZonePairsByAgencyId(agencyId)) {
            String city = (String) pair[0];
            String zone = (String) pair[1];
            if (city != null) {
                citySet.add(city);
                zonesByCityMap.computeIfAbsent(city, k -> new TreeSet<>()).add(zone);
            }
        }

        List<PropertyTypeCountDto> propertyTypes = propertyRepository.countByPropertyTypeAndAgencyId(agencyId).stream()
                .map(r -> new PropertyTypeCountDto((String) r[0], (Long) r[1], iconForPropertyType((String) r[0])))
                .collect(Collectors.toList());

        long totalProperties = propertyRepository.countByListingTypeNotInAndAgencyId(List.of("SOLD", "RENTED"), agencyId);

        PublicSiteDataResponse res = new PublicSiteDataResponse();
        res.setFeaturedProperties(featuredProperties);
        res.setTopAgents(topAgents);
        res.setCities(new ArrayList<>(citySet));
        res.setPropertyTypes(propertyTypes);
        res.setZonesByCity(zonesByCityMap.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> new ArrayList<>(e.getValue()))));
        res.setStats(List.of(
                new SiteStatDto(String.valueOf(totalProperties), "Properties Listed"),
                new SiteStatDto(String.valueOf(activeAgents.size()), "Expert Agents"),
                new SiteStatDto(String.valueOf(citySet.size()), "Cities Covered"),
                new SiteStatDto(String.valueOf(featuredProperties.size()), "Featured Listings")
        ));
        return res;
    }

    @Cacheable(value = "publicProperties", key = "#agencyId + (#agentId != null ? '_agent_' + #agentId : '')")
    public List<PublicPropertyDto> getProperties(Long agencyId, Long agentId) {
        ensureAgencyExists(agencyId);

        List<PublicPropertyRow> rows = agentId != null
                ? propertyRepository.findPublishedByAgencyIdAndAgentId(agencyId, agentId)
                : propertyRepository.findPublishedWithDetailsByAgencyId(agencyId);

        if (rows.isEmpty()) return List.of();

        List<Long> ids = rows.stream().map(PublicPropertyRow::getId).toList();

        Map<Long, String> photoByPropId = new HashMap<>();
        for (PropertyPhotoRepository.PrimaryPhotoRow r : propertyPhotoRepository.findPrimaryPhotosByPropertyIds(ids)) {
            photoByPropId.put(r.getPropertyId(), r.getFileName());
        }

        Map<Long, List<Long>> agentsByPropId = new LinkedHashMap<>();
        for (Object[] r : userPropertyRepository.findAgentIdsByPropertyIds(ids)) {
            agentsByPropId.computeIfAbsent(((Number) r[0]).longValue(), k -> new ArrayList<>())
                    .add(((Number) r[1]).longValue());
        }

        rows.forEach(row -> row.setPhotoFileName(photoByPropId.get(row.getId())));

        return rows.stream()
                .map(row -> rowsToPublicProperty(List.of(row), agentsByPropId.getOrDefault(row.getId(), List.of())))
                .collect(Collectors.toList());
    }

    @Cacheable(value = "publicProperty", key = "#agencyId + '_' + #id")
    public PublicPropertyDto getProperty(Long agencyId, Long id) {
        ensureAgencyExists(agencyId);

        List<PublicPropertyRow> rows = propertyRepository.findPublicDetailByIdAndAgencyId(id, agencyId);

        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found");
        }

        List<Long> agentIds = propertyRepository.findAgentsByPropertyId(id).stream()
                .map(row -> ((Number) row[0]).longValue())
                .collect(Collectors.toList());

        return rowsToPublicProperty(rows, agentIds);
    }

    @Cacheable(value = "publicAgents", key = "#agencyId")
    public List<PublicAgentDto> getAgents(Long agencyId) {
        ensureAgencyExists(agencyId);

        Map<Long, AgentProfile> profileByUserId = agentProfileRepository.findPublicByAgencyId(agencyId).stream()
                .collect(Collectors.toMap(ap -> ap.getUser().getId(), ap -> ap));

        return userRepository.findActiveAgentsByAgencyId(agencyId).stream()
                .map(user -> {
                    List<PublicPropertyRow> agentProps = propertyRepository.findPublishedByAgencyIdAndAgentId(agencyId, user.getId());
                    return toPublicAgentSummary(user, profileByUserId.get(user.getId()), agentProps);
                })
                .collect(Collectors.toList());
    }

    @Cacheable(value = "publicAgent", key = "#agencyId + '_' + #id")
    public PublicAgentDto getAgent(Long agencyId, Long id) {
        ensureAgencyExists(agencyId);

        User user = userRepository.findActiveAgentByIdAndAgencyId(id, agencyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agent not found"));

        AgentProfile profile = agentProfileRepository.findPublicByUserIdAndAgencyId(id, agencyId).orElse(null);

        List<PublicPropertyRow> rows = propertyRepository.findPublishedByAgencyIdAndAgentId(agencyId, id);

        long soldCount = propertyRepository.countSoldByAgentAndAgency(id, agencyId);

        return toPublicAgent(user, profile, rows, soldCount);
    }

    @Cacheable(value = "publicSpecialties", key = "'all'")
    public List<SpecialtyDto> getSpecialties() {
        return specialtyRepository.findAll().stream()
                .map(s -> new SpecialtyDto(s.getId(), s.getName()))
                .collect(Collectors.toList());
    }

    @Transactional
    @CacheEvict(value = "dashboardStatsCache", allEntries = true)
    public void submitPropertyInquiry(Long agencyId, PropertyInquiryRequest req) {
        List<PropertyInquiryProjection> projections = propertyRepository
                .findInquiryProjectionByIdAndAgencyId(req.getPropertyId(), agencyId);

        if (projections.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found");
        }

        PropertyInquiryProjection first = projections.get(0);
        Property property = propertyRepository.getReferenceById(first.getId());

        List<UserProperty> assignments = userPropertyRepository.findAllByPropertyId(first.getId());
        User agent = assignments.stream()
                .filter(a -> req.getAgentId() != null && req.getAgentId().equals(a.getUser().getId()))
                .map(UserProperty::getUser)
                .findFirst()
                .orElse(null);

        clientRepository.save(buildWebsiteClient(req, property, agent));

        String agentEmail = projections.stream()
                .filter(p -> req.getAgentId() != null && req.getAgentId().equals(p.getAgentId()))
                .map(PropertyInquiryProjection::getAgentEmail)
                .filter(e -> e != null && !e.isBlank())
                .findFirst()
                .orElse(null);

        if (agentEmail != null) {
            try {
                mailService.sendPropertyInquiryEmail(req, first.getTitle(), agentEmail.trim());
            } catch (Exception ignored) {
            }
        }
    }

    private Client buildWebsiteClient(PropertyInquiryRequest req, Property property, User agent) {
        Client client = new Client();
        client.setFirstName(req.getFirstName());
        client.setLastName(req.getLastName());
        client.setEmail(req.getEmail());
        client.setPhone(req.getPhone());
        client.setNotes(req.getMessage());
        client.setSource("Website");
        client.setStatus(ClientStatus.POTENTIAL);
        client.setActive(true);
        client.setProperty(property);
        client.setAgent(agent);
        return client;
    }

    @Transactional
    public void sendContactEmail(Long agencyId, ContactRequest req) throws MessagingException {
        Agency agency = agencyRepository.findById(agencyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agency not found"));
        mailService.sendContactEmail(req, agency.getEmail());
    }

    @Transactional
    public void sendCareerEmail(Long agencyId, CareerRequest req) throws MessagingException {
        Agency agency = agencyRepository.findById(agencyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agency not found"));
        mailService.sendCareerEmail(req, agency.getEmail());
    }

    private void ensureAgencyExists(Long agencyId) {
        if (!agencyRepository.existsById(agencyId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Agency not found");
        }
    }

    // Used for featured cards in getSiteData (single primary agent from the row)
    private PublicPropertyDto rowsToPublicProperty(List<PublicPropertyRow> rows) {
        Long agentId = rows.get(0).getAgentId();
        List<Long> agentIds = agentId != null ? List.of(agentId) : new ArrayList<>();
        return rowsToPublicProperty(rows, agentIds);
    }

    // Used by getProperty (all assigned agents fetched separately)
    private PublicPropertyDto rowsToPublicProperty(List<PublicPropertyRow> rows, List<Long> agentIds) {
        PublicPropertyRow r = rows.get(0);
        PublicPropertyDto dto = new PublicPropertyDto();
        dto.setId(r.getId());
        dto.setTitle(r.getTitle());
        dto.setType(r.getPropTypeName());
        dto.setTransaction(mapTransaction(r.getListingType()));
        dto.setPrice(r.getPrice());
        dto.setPriceALL(toAllPrice(r.getPrice(), r.getCurrencyCode()));
        dto.setAddress(r.getAddressLine());
        dto.setCity(r.getCityName());
        dto.setNeighborhood(r.getZoneName());
        dto.setBeds(r.getBeds());
        dto.setBaths(r.getBaths());
        dto.setArea(r.getAreaSqm());
        dto.setFloor(r.getFloor() != null && r.getTotalFloors() != null ? r.getFloor() + " of " + r.getTotalFloors() : null);
        dto.setYear(r.getYearBuilt());
        dto.setParking(r.getParkingSpaces() != null && r.getParkingSpaces() > 0 ? "Yes" : "No");
        dto.setFeatured(Boolean.TRUE.equals(r.getPromotion()));
        dto.setAgentIds(agentIds);
        dto.setDescription(r.getDescription());
        dto.setAmenities(new ArrayList<>());
        dto.setLat(r.getLatitude());
        dto.setLng(r.getLongitude());
        dto.setCurrency(r.getCurrencySymbol());
        dto.setPhotos(
                rows.stream()
                        .filter(row -> row.getPhotoFileName() != null)
                        .sorted(Comparator.comparing(PublicPropertyRow::getImagePosition, Comparator.nullsLast(Integer::compareTo)))
                        .map(row -> "/realestate/PropertyPhotos/" + row.getPhotoFileName())
                        .collect(Collectors.toList())
        );
        return dto;
    }

    private PublicAgentDto toPublicAgentSummary(User user, AgentProfile profile, List<PublicPropertyRow> agentProps) {
        PublicAgentDto dto = new PublicAgentDto();
        dto.setId(user.getId());
        dto.setName(buildFullName(user));
        dto.setTitle(profile != null && profile.getPublicTitle() != null ? profile.getPublicTitle() : "Property Consultant");
        dto.setSpecialty(profile != null && profile.getSpecialty() != null ? profile.getSpecialty().getName() : "Residential");
        dto.setPhoto(profile != null ? nullToEmpty(profile.getPhotoUrl()) : "");
        dto.setBio(profile != null ? nullToEmpty(profile.getBio()) : "");
        dto.setLicenseNumber(profile != null ? profile.getLicenseNumber() : null);
        dto.setLinkedinUrl(profile != null ? profile.getLinkedinUrl() : null);
        dto.setInstagramUrl(profile != null ? profile.getInstagramUrl() : null);
        dto.setFacebookUrl(profile != null ? profile.getFacebookUrl() : null);
        dto.setLanguages(profile != null ? parseCsv(profile.getLanguagesCsv()) : new ArrayList<>());
        dto.setAreas(profile != null ? parseCsv(profile.getAreasCsv()) : new ArrayList<>());
        dto.setExperience(profile != null && profile.getYearsExperience() != null ? profile.getYearsExperience() : 0);
        dto.setListings((long) agentProps.size());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        List<String> cityList = agentProps.stream()
                .map(PublicPropertyRow::getCityName)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
        dto.setCityList(cityList);
        dto.setCity(cityList.isEmpty() ? "" : cityList.get(0));
        return dto;
    }

    private PublicAgentDto toPublicAgent(User user, AgentProfile profile, List<PublicPropertyRow> agentProps, long soldCount) {
        PublicAgentDto dto = new PublicAgentDto();
        dto.setId(user.getId());
        dto.setName(buildFullName(user));
        dto.setTitle(profile != null && profile.getPublicTitle() != null ? profile.getPublicTitle() : "Property Consultant");
        dto.setSpecialty(profile != null && profile.getSpecialty() != null ? profile.getSpecialty().getName() : "Residential");
        List<String> cityList = agentProps.stream()
                .map(PublicPropertyRow::getCityName)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
        dto.setCityList(cityList);
        dto.setCity(cityList.isEmpty() ? "" : cityList.get(0));
        dto.setPhoto(profile != null ? nullToEmpty(profile.getPhotoUrl()) : "");
        dto.setBio(profile != null ? nullToEmpty(profile.getBio()) : "");
        dto.setLicenseNumber(profile != null ? profile.getLicenseNumber() : null);
        dto.setLinkedinUrl(profile != null ? profile.getLinkedinUrl() : null);
        dto.setInstagramUrl(profile != null ? profile.getInstagramUrl() : null);
        dto.setFacebookUrl(profile != null ? profile.getFacebookUrl() : null);
        dto.setLanguages(profile != null ? parseCsv(profile.getLanguagesCsv()) : new ArrayList<>());
        dto.setAreas(
                profile != null && profile.getAreasCsv() != null && !profile.getAreasCsv().isBlank()
                        ? parseCsv(profile.getAreasCsv())
                        : agentProps.stream()
                        .map(PublicPropertyRow::getZoneName)
                        .filter(Objects::nonNull)
                        .distinct()
                        .sorted()
                        .collect(Collectors.toList())
        );
        dto.setListings(agentProps.stream()
                .filter(r -> r.getListingType() != ListingType.SOLD)
                .count());
        dto.setSold(soldCount);
        dto.setExperience(profile != null && profile.getYearsExperience() != null ? profile.getYearsExperience() : 0);
        dto.setCities((int) agentProps.stream()
                .map(PublicPropertyRow::getCityName)
                .filter(Objects::nonNull)
                .distinct()
                .count());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        return dto;
    }

    private String buildFullName(User user) {
        String first = user.getFirstName() == null ? "" : user.getFirstName();
        String last = user.getLastName() == null ? "" : user.getLastName();
        return (first + " " + last).trim();
    }

    private List<String> parseCsv(String raw) {
        if (raw == null || raw.isBlank()) return new ArrayList<>();
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .distinct()
                .collect(Collectors.toList());
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private String mapTransaction(ListingType listingType) {
        if (listingType == ListingType.RENT) return "Rent";
        if (listingType == ListingType.SOLD) return "Sale";
        return "Sale";
    }

    private BigDecimal toAllPrice(BigDecimal price, String currencyCode) {
        if (price == null) return null;
        if ("ALL".equalsIgnoreCase(currencyCode)) return price;
        if ("EUR".equalsIgnoreCase(currencyCode)) return price.multiply(BigDecimal.valueOf(100));
        return price;
    }

    private String iconForPropertyType(String type) {
        if (type == null) return "building-2";
        return switch (type.toLowerCase()) {
            case "villa" -> "home";
            case "commercial", "office" -> "briefcase";
            case "land" -> "map";
            default -> "building-2";
        };
    }

}
