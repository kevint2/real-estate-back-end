package com.realestate.Services;

import com.realestate.DataObjects.Deal.CreateDealRequest;
import com.realestate.DataObjects.Deal.DealResponse;
import com.realestate.Models.Client;
import com.realestate.Models.ClientStatus;
import com.realestate.Models.Deal;
import com.realestate.Models.Property;
import com.realestate.Repositories.ClientRepository;
import com.realestate.Repositories.DealRepository;
import com.realestate.Repositories.PropertyRepository;
import com.realestate.Repositories.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DealService {

    private final DealRepository dealRepository;
    private final ClientRepository clientRepository;
    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;
    private final CacheEvictionService cacheEviction;

    public List<DealResponse> getAllByAgency(Long agencyId, Long userId, String role) {
        return "ROLE_AGENT".equals(role)
                ? dealRepository.findAllByAgencyAndAgent(agencyId, userId)
                : dealRepository.findAllByAgency(agencyId);
    }

    public DealResponse getById(Long id, Long agencyId) {
        Deal deal = dealRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Deal not found"));
        if (!deal.getProperty().getAgency().getId().equals(agencyId)) {
            throw new AccessDeniedException("Deal does not belong to your agency");
        }
        return toResponse(deal);
    }

    @Transactional
    public DealResponse updatePayment(Long id, BigDecimal paidAmount, LocalDate nextPaymentDate, Long agencyId, Long userId, String role) {
        Deal deal = dealRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Deal not found"));

        if (!deal.getProperty().getAgency().getId().equals(agencyId)) {
            throw new AccessDeniedException("Deal does not belong to your agency");
        }

        if ("ROLE_AGENT".equals(role)) {
            boolean isAssigned = deal.getProperty().getAssignments().stream()
                    .anyMatch(up -> up.getUser().getId().equals(userId));
            if (!isAssigned) {
                throw new AccessDeniedException("You are not authorized to modify payments on this asset.");
            }
        }

        BigDecimal current = deal.getPaidAmount() != null ? deal.getPaidAmount() : BigDecimal.ZERO;
        deal.setPaidAmount(current.add(paidAmount));
        deal.setNextPaymentDate(nextPaymentDate);

        evictForProperty(deal.getProperty(), agencyId);
        cacheEviction.evictPublicCacheForAgency(agencyId);
        return toResponse(dealRepository.save(deal));
    }


    @Transactional
    public DealResponse create(CreateDealRequest req, Long agencyId) {
        Client client = clientRepository.findById(req.getClientId())
                .orElseThrow(() -> new EntityNotFoundException("Client not found"));

        Property property = propertyRepository.findById(req.getPropertyId())
                .orElseThrow(() -> new EntityNotFoundException("Property not found"));

        if (!property.getAgency().getId().equals(agencyId)) {
            throw new AccessDeniedException("Unauthorized cross-agency target allocation attempt.");
        }

        if (req.getPaidAmount() != null && req.getPaidAmount().compareTo(property.getPrice()) > 0) {
            throw new IllegalArgumentException("Paid amount cannot exceed property price");
        }

        String dealType = deriveDealType(property.getListingType());
        updatePropertyListingType(property, dealType);
        client.setStatus(ClientStatus.ACTIVE);

        Deal deal = new Deal();
        deal.setClient(client);
        deal.setProperty(property);
        deal.setNotes(req.getNotes());
        deal.setSource(dealType);
        deal.setPaidAmount(req.getPaidAmount());
        deal.setNextPaymentDate(req.getNextPaymentDate());
        deal.setStatus(Deal.DealStatus.ACTIVE);

        evictForProperty(property, agencyId);
        cacheEviction.evictPublicCacheForAgency(agencyId);

        return toResponse(dealRepository.save(deal));
    }


    @Transactional
    public DealResponse requestCancellation(Long id, String agentNote, Long agencyId) {
        Deal deal = dealRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Deal not found"));
        if (!deal.getProperty().getAgency().getId().equals(agencyId)) {
            throw new AccessDeniedException("Deal does not belong to your agency");
        }
        if (!deal.getStatus().equals(Deal.DealStatus.ACTIVE)) {
            throw new AccessDeniedException("Only active deals can be requested for cancellation.");
        }

        deal.setStatus(Deal.DealStatus.CANCEL_REQUESTED);
        deal.setCancelAgentNote(agentNote);
        deal.setCancelRequestedAt(LocalDateTime.now());
        deal.setAgentSeenResolution(true);

        evictForProperty(deal.getProperty(), agencyId);
        return toResponse(dealRepository.save(deal));
    }


    @Transactional
    public DealResponse resolveCancellation(Long id, String adminNote, String action, Long agencyId) {
        Deal deal = dealRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Deal not found"));
        if (!deal.getProperty().getAgency().getId().equals(agencyId)) {
            throw new AccessDeniedException("Deal does not belong to your agency");
        }
        if (!deal.getStatus().equals(Deal.DealStatus.CANCEL_REQUESTED)) {
            throw new IllegalArgumentException("This deal is not awaiting cancellation review.");
        }

        deal.setCancelAdminNote(adminNote);
        deal.setAgentSeenResolution(false);

        if ("APPROVE".equalsIgnoreCase(action)) {
            deal.setStatus(Deal.DealStatus.INACTIVE);
            Property property = deal.getProperty();
            if ("SALE".equals(deal.getSource())) {
                property.setListingType(Property.ListingType.SALE);
            } else if ("RENT".equals(deal.getSource())) {
                property.setListingType(Property.ListingType.RENT);
            }
            if (deal.getClient() != null) {
                deal.getClient().setStatus(ClientStatus.INACTIVE);
            }
        } else if ("REJECT".equalsIgnoreCase(action)) {
            deal.setStatus(Deal.DealStatus.ACTIVE);
        } else {
            throw new IllegalArgumentException("Invalid action. Must be APPROVE or REJECT.");
        }

        Long finalAgencyId = deal.getProperty().getAgency().getId();
        evictForProperty(deal.getProperty(), finalAgencyId);
        cacheEviction.evictPublicCacheForAgency(finalAgencyId);
        return toResponse(dealRepository.save(deal));
    }

    private String deriveDealType(Property.ListingType listingType) {
        return switch (listingType) {
            case SALE -> "SALE";
            case RENT -> "RENT";
            default ->
                    throw new IllegalStateException("Cannot create deal for property with listing type: " + listingType);
        };
    }

    public long countPendingCancellations(Long agencyId) {
        return dealRepository.countPendingCancellations(agencyId);
    }

    public long countResolvedForAgent(Long agencyId, Long agentId) {
        return dealRepository.countResolvedForAgent(agencyId, agentId);
    }

    @Transactional
    public void acknowledgeDealResolution(Long dealId, Long agencyId) {
        Deal deal = dealRepository.findById(dealId)
                .orElseThrow(() -> new EntityNotFoundException("Deal not found"));
        if (!deal.getProperty().getAgency().getId().equals(agencyId)) {
            throw new AccessDeniedException("Deal does not belong to your agency");
        }
        deal.setAgentSeenResolution(true);
        dealRepository.save(deal);
    }


    private void updatePropertyListingType(Property property, String dealType) {
        if ("SALE".equals(dealType)) {
            property.setListingType(Property.ListingType.SOLD);
        } else if ("RENT".equals(dealType)) {
            property.setListingType(Property.ListingType.RENTED);
        }
    }

    private String computePaymentStatus(Deal d) {
        BigDecimal total = d.getProperty().getPrice();
        BigDecimal paid = d.getPaidAmount() != null ? d.getPaidAmount() : BigDecimal.ZERO;

        if (paid.compareTo(total) >= 0) return "FULLY_PAID";
        if (d.getNextPaymentDate() != null && d.getNextPaymentDate().isBefore(LocalDate.now())) return "OVERDUE";
        return "PARTIALLY_PAID";
    }


    @Transactional
    public DealResponse toggleStatus(Long id, Long agencyId) {
        Deal deal = dealRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Deal not found"));
        if (!deal.getProperty().getAgency().getId().equals(agencyId)) {
            throw new AccessDeniedException("Deal does not belong to your agency");
        }
        if (deal.getStatus() == Deal.DealStatus.CANCEL_REQUESTED) {
            throw new IllegalArgumentException("Cannot toggle status of a deal pending cancellation.");
        }

        Property property = propertyRepository.findById(deal.getProperty().getId())
                .orElseThrow(() -> new EntityNotFoundException("Property not found"));

        if (deal.getStatus() == Deal.DealStatus.ACTIVE) {
            deal.setStatus(Deal.DealStatus.INACTIVE);
            if (property.getListingType() == Property.ListingType.SOLD) property.setListingType(Property.ListingType.SALE);
            else if (property.getListingType() == Property.ListingType.RENTED) property.setListingType(Property.ListingType.RENT);
            if (deal.getClient() != null) deal.getClient().setStatus(ClientStatus.INACTIVE);
        } else {
            if (dealRepository.existsActiveDealForProperty(property.getId(), id)) {
                throw new IllegalArgumentException("This property already has an active deal.");
            }
            deal.setStatus(Deal.DealStatus.ACTIVE);
            if (property.getListingType() == Property.ListingType.SALE) property.setListingType(Property.ListingType.SOLD);
            else if (property.getListingType() == Property.ListingType.RENT) property.setListingType(Property.ListingType.RENTED);
            if (deal.getClient() != null) deal.getClient().setStatus(ClientStatus.ACTIVE);
        }

        propertyRepository.saveAndFlush(property);
        evictForProperty(property, agencyId);
        cacheEviction.evictPublicCacheForAgency(agencyId);
        return toResponse(dealRepository.save(deal));
    }

    @Transactional
    public void delete(Long id, Long agencyId) {
        Deal deal = dealRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Deal not found"));
        if (!deal.getProperty().getAgency().getId().equals(agencyId)) {
            throw new AccessDeniedException("Access denied: Target record context mismatch.");
        }

        Long finalAgencyId = deal.getProperty().getAgency().getId();
        Property property = deal.getProperty();
        Client client = deal.getClient();

        if ("SALE".equals(deal.getSource())) {
            property.setListingType(Property.ListingType.SALE);
        } else if ("RENT".equals(deal.getSource())) {
            property.setListingType(Property.ListingType.RENT);
        }

        if (client != null) {
            client.setStatus(ClientStatus.INACTIVE);
        }

        dealRepository.delete(deal);
        evictForProperty(property, finalAgencyId);
        cacheEviction.evictPublicCacheForAgency(finalAgencyId);
    }

    private void evictForProperty(Property property, Long agencyId) {
        var assignments = property.getAssignments();
        if (assignments != null && !assignments.isEmpty()) {
            assignments.forEach(up -> {
                cacheEviction.evictPropertyCacheForAgent(agencyId, up.getUser().getId());
                cacheEviction.evictDashboardForAgent(agencyId, up.getUser().getId());
            });
        } else {
            cacheEviction.evictPropertyCacheForAgency(agencyId);
            cacheEviction.evictDashboardForAgency(agencyId);
        }
    }

    private DealResponse toResponse(Deal d) {
        String paymentStatus = computePaymentStatus(d);
        BigDecimal paid = d.getPaidAmount() != null ? d.getPaidAmount() : BigDecimal.ZERO;
        BigDecimal total = d.getProperty().getPrice();

        return DealResponse.builder()
                .id(d.getId())
                .source(d.getSource())
                .propertyPrice(total)
                .currency(d.getProperty().getCurrency().getCode())
                .notes(d.getNotes())
                .createdAt(d.getCreatedAt())
                .clientId(d.getClient().getId())
                .clientName(d.getClient().getFirstName() + " " + d.getClient().getLastName())
                .propertyId(d.getProperty().getId())
                .propertyTitle(d.getProperty().getTitle())
                .listingType(d.getProperty().getListingType().name())
                .agentId(d.getClient().getAgent() != null ? d.getClient().getAgent().getId() : null)
                .agentName(d.getClient().getAgent() != null
                        ? d.getClient().getAgent().getFirstName() + " " + d.getClient().getAgent().getLastName()
                        : null)
                .paidAmount(paid)
                .remainingAmount(total.subtract(paid))
                .nextPaymentDate(d.getNextPaymentDate())
                .paymentStatus(paymentStatus)
                .dealStatus(d.getStatus().name())
                .cancelAgentNote(d.getCancelAgentNote())
                .cancelAdminNote(d.getCancelAdminNote())
                .cancelRequestedAt(d.getCancelRequestedAt() != null ? d.getCancelRequestedAt().toString() : null)
                .agentSeenResolution(d.isAgentSeenResolution())
                .build();
    }
}
