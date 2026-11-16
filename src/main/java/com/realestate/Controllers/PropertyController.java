package com.realestate.Controllers;

import com.realestate.DataObjects.Property.AddPropertyPageResponse;
import com.realestate.DataObjects.Property.AddPropertyPageResponse.*;
import com.realestate.DataObjects.Property.AddZoneRequest;
import com.realestate.DataObjects.Property.AvailableForClient;
import com.realestate.DataObjects.Property.CreatePropertyRequest;
import com.realestate.DataObjects.Property.PropertyResponse;
import com.realestate.DataObjects.Property.PropertySummaryResponse;
import com.realestate.DataObjects.Property.UpdatePropertyRequest;
import com.realestate.DataObjects.User.AgentSummary;
import com.realestate.Models.Agency;
import com.realestate.Models.City;
import com.realestate.Models.Property.ListingType;
import com.realestate.Models.Zone;
import com.realestate.Repositories.*;
import com.realestate.Security.AgentPrincipal;
import com.realestate.Services.PermissionService;
import com.realestate.Services.PropertyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/property")
@RequiredArgsConstructor
public class PropertyController {

    private final PropertyService propertyService;
    private final PermissionService permissionService;
    private final PropertyTypeRepository propertyTypeRepository;
    private final CurrencyRepository currencyRepository;
    private final ZoneRepository zoneRepository;
    private final CityRepository cityRepository;
    private final AgencyRepository agencyRepository;
    private final UserRepository userRepository;

    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    @GetMapping("/list/{agencyId}")
    public ResponseEntity<List<PropertySummaryResponse>> list(@PathVariable Long agencyId) {
        if (!permissionService.belongsToAgency(agencyId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(propertyService.getPropertiesByAgency(agencyId));
    }

    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    @GetMapping("/addPropertyPage/{agencyId}")
    public ResponseEntity<AddPropertyPageResponse> addPropertyPage(@PathVariable Long agencyId) {
        if (!permissionService.belongsToAgency(agencyId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        List<DropdownItem> propertyTypes = propertyTypeRepository.findAll().stream()
                .map(pt -> new DropdownItem(pt.getId(), pt.getName()))
                .collect(Collectors.toList());

        List<CurrencyItem> currencies = currencyRepository.findAll().stream()
                .map(c -> new CurrencyItem(c.getId(), c.getCode(), c.getName()))
                .collect(Collectors.toList());

        List<CityItem> cities = cityRepository.findAll().stream()
                .map(c -> new CityItem(c.getId(), c.getName()))
                .collect(Collectors.toList());

        List<ZoneItem> zones = zoneRepository.findAllForAgency(agencyId).stream()
                .map(z -> new ZoneItem(z.getId(), z.getName(), z.getCity().getId(), z.getCity().getName()))
                .collect(Collectors.toList());

        List<AgentItem> agents = userRepository.findActiveByAgency(agencyId).stream()
                .map(u -> new AgentItem(u.getId(), u.getFirstName(), u.getLastName()))
                .collect(Collectors.toList());

        List<String> listingTypes = Arrays.stream(ListingType.values())
                .filter(t -> t != ListingType.SOLD && t != ListingType.RENTED)
                .map(Enum::name)
                .collect(Collectors.toList());

        return ResponseEntity.ok(new AddPropertyPageResponse(propertyTypes, currencies, cities, zones, agents, listingTypes));
    }

    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    @PostMapping("/add/{agencyId}")
    public ResponseEntity<PropertyResponse> create(
            @PathVariable Long agencyId,
            @Valid @RequestBody CreatePropertyRequest req,
            @AuthenticationPrincipal AgentPrincipal principal) {
        try {
            if (!permissionService.belongsToAgency(agencyId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
            if ("ROLE_AGENT".equals(principal.getRole())) {
                req.getAgentIds().add(principal.getUserId());
            }
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(propertyService.createProperty(req, agencyId, principal.getUserId()));
        } catch (Exception e) {
            log.error("Error in create property for agencyId={}: {}", agencyId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    @GetMapping("/{propertyId}")
    public ResponseEntity<PropertyResponse> getById(@PathVariable Long propertyId) {
        if (!permissionService.canAccessProperty(propertyId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(propertyService.getPropertyById(propertyId));
    }

    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    @PutMapping("/edit/{propertyId}")
    public ResponseEntity<PropertyResponse> edit(
            @PathVariable Long propertyId,
            @Valid @RequestBody UpdatePropertyRequest req) {
        if (!permissionService.canAccessProperty(propertyId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(propertyService.updateProperty(propertyId, req));
    }

    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_MASTER')")
    @DeleteMapping("/delete/{propertyId}")
    public ResponseEntity<Void> delete(@PathVariable Long propertyId) {
        if (!permissionService.canAccessProperty(propertyId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        propertyService.deleteProperty(propertyId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/agent")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<AgentSummary> getPropertyAgent(
            @PathVariable Long id,
            @AuthenticationPrincipal AgentPrincipal principal) {
        PropertyResponse property = propertyService.getPropertyById(id);
        if (property.getAgentIds() == null || property.getAgentIds().isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(new AgentSummary(property.getAgentIds().get(0), property.getAgentNames().get(0)));
    }

    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    @PostMapping("/zone/add/{agencyId}")
    public ResponseEntity<ZoneItem> addZone(
            @PathVariable Long agencyId,
            @Valid @RequestBody AddZoneRequest req) {
        try {
            if (!permissionService.belongsToAgency(agencyId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }

            City city = cityRepository.findById(req.getCityId())
                    .orElseThrow(() -> new RuntimeException("City not found"));

            Agency agency = agencyRepository.findById(agencyId)
                    .orElseThrow(() -> new RuntimeException("Agency not found"));

            Zone zone = new Zone();
            zone.setName(req.getName());
            zone.setCity(city);
            zone.setAgency(agency);
            Zone saved = zoneRepository.save(zone);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(new ZoneItem(saved.getId(), saved.getName(), city.getId(), city.getName()));
        } catch (Exception e) {
            log.error("Error in addZone for agencyId={}: {}", agencyId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/available-for-client")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<List<AvailableForClient>> getAvailableForClient(
            @RequestParam(defaultValue = "0") Long excludeClientId,
            @AuthenticationPrincipal AgentPrincipal principal) {
        if (!permissionService.belongsToAgency(principal.getAgencyId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(propertyService.getPropertiesAvailableForClient(
                principal.getAgencyId(), principal.getRole(), principal.getUserId()));
    }
}