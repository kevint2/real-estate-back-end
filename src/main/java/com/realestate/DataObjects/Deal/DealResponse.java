package com.realestate.DataObjects.Deal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DealResponse {
    private Long id;
    private String source;
    private BigDecimal propertyPrice;
    private String currency;
    private String notes;
    private LocalDate createdAt;
    private Long clientId;
    private String clientName;
    private Long propertyId;
    private String propertyTitle;
    private Long agentId;
    private String agentName;
    private String listingType;
    private BigDecimal paidAmount;
    private BigDecimal remainingAmount;
    private LocalDate nextPaymentDate;
    private String paymentStatus;
    private String dealStatus;
    private String cancelAgentNote;
    private String cancelAdminNote;
    private String cancelRequestedAt;
    private boolean agentSeenResolution;

    public DealResponse(Long id, String source, BigDecimal propertyPrice, String currency,
                        String notes, LocalDate createdAt, Long clientId, String clientName,
                        Long propertyId, String propertyTitle, Long agentId, String agentName,
                        String listingType, BigDecimal paidAmount, LocalDate nextPaymentDate,
                        String dealStatus, String cancelAgentNote, String cancelAdminNote, String cancelRequestedAt, boolean agentSeenResolution) {
        this.id = id;
        this.source = source;
        this.propertyPrice = propertyPrice;
        this.currency = currency;
        this.notes = notes;
        this.createdAt = createdAt;
        this.clientId = clientId;
        this.clientName = clientName;
        this.propertyId = propertyId;
        this.propertyTitle = propertyTitle;
        this.agentId = agentId;
        this.agentName = agentName;
        this.listingType = listingType;
        this.paidAmount = paidAmount != null ? paidAmount : BigDecimal.ZERO;
        this.nextPaymentDate = nextPaymentDate;
        this.remainingAmount = propertyPrice != null ? propertyPrice.subtract(this.paidAmount) : BigDecimal.ZERO;
        this.paymentStatus = resolvePaymentStatus(propertyPrice, this.paidAmount, nextPaymentDate);
        this.dealStatus = dealStatus;
        this.cancelAgentNote = cancelAgentNote;
        this.cancelAdminNote = cancelAdminNote;
        this.cancelRequestedAt = cancelRequestedAt;
        this.agentSeenResolution = agentSeenResolution;
    }

    private static String resolvePaymentStatus(BigDecimal total, BigDecimal paid, LocalDate nextPaymentDate) {
        if (total == null) return "PARTIALLY_PAID";
        if (paid.compareTo(total) >= 0) return "FULLY_PAID";
        if (nextPaymentDate != null && nextPaymentDate.isBefore(LocalDate.now())) return "OVERDUE";
        return "PARTIALLY_PAID";
    }
}
