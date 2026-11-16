package com.realestate.Services;

import com.realestate.DataObjects.Dashboard.AgentPerformanceDTO;
import com.realestate.DataObjects.Dashboard.DashboardStatsDTO;
import com.realestate.DataObjects.Dashboard.MonthlyDealsDTO;
import com.realestate.Repositories.ClientRepository;
import com.realestate.Repositories.DealRepository;
import com.realestate.Repositories.PropertyRepository;
import com.realestate.Repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.realestate.Models.Property.ListingType;
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final PropertyRepository propertyRepository;
    private final ClientRepository clientRepository;
    private final UserRepository userRepository;
    private final DealRepository dealRepository;

    @Cacheable(value = "dashboardStatsCache", key = "{#agencyId, #userId, #role}")
    public DashboardStatsDTO getStats(Long agencyId, Long userId, String role) {
        boolean isAdmin = "ROLE_ADMIN".equals(role) || "ROLE_MASTER".equals(role);

        List<String> inactiveTypes = List.of(ListingType.SOLD.name(), ListingType.RENTED.name());

        long activeProperties;
        long inactiveProperties;
        long activeClients;
        long totalDeals;

        if (isAdmin) {
            activeProperties   = propertyRepository.countByListingTypeNotInAndAgencyId(inactiveTypes, agencyId);
            inactiveProperties = propertyRepository.countByListingTypeInAndAgencyId(inactiveTypes, agencyId);
            activeClients      = clientRepository.countActiveByAgencyId(agencyId);
            totalDeals         = dealRepository.countDealsByAgency(agencyId);
        } else {
            activeProperties   = propertyRepository.countByListingTypeNotInAndAgencyIdAndAgentId(inactiveTypes, agencyId, userId);
            inactiveProperties = propertyRepository.countByListingTypeInAndAgencyIdAndAgentId(inactiveTypes, agencyId, userId);
            activeClients      = clientRepository.countActiveByAgentId(userId);
            totalDeals         = dealRepository.countDealsByAgencyAndAgent(agencyId, userId);
        }

        return new DashboardStatsDTO(
                activeProperties + inactiveProperties,
                activeProperties,
                inactiveProperties,
                activeClients,
                totalDeals
        );
    }

    public List<AgentPerformanceDTO> getAgentPerformance(Long agencyId, Long userId, String role) {
        boolean isAdmin = "ROLE_ADMIN".equals(role) || "ROLE_MASTER".equals(role);
        if (isAdmin) {
            return userRepository.findAgentPerformanceByAgency(agencyId);
        }
        return userRepository.findAgentPerformanceByAgencyAndUserId(agencyId, userId);
    }
    public List<MonthlyDealsDTO> getMonthlyDeals(Long agencyId, Long userId, String role) {
        LocalDate startDate = LocalDate.now()
                .minusMonths(5)
                .withDayOfMonth(1);

        boolean isAdmin = "ROLE_ADMIN".equals(role) || "ROLE_MASTER".equals(role);
        List<Object[]> results = isAdmin
                ? dealRepository.findMonthlyDealsByAgency(agencyId, startDate)
                : dealRepository.findMonthlyDealsByAgencyAndAgent(agencyId, userId, startDate);

        Map<String, Long> dealMap = new HashMap<>();
        for (Object[] row : results) {
            int year = ((Double) row[0]).intValue();
            int month = ((Double) row[1]).intValue();
            Long count = (Long) row[2];
            dealMap.put(year + "-" + month, count);
        }

        List<MonthlyDealsDTO> monthlyDeals = new ArrayList<>();
        String[] monthNames = {"Jan","Feb","Mar","Apr","May","Jun",
                "Jul","Aug","Sep","Oct","Nov","Dec"};
        LocalDate current = startDate;
        for (int i = 0; i < 6; i++) {
            int year = current.getYear();
            int month = current.getMonthValue();
            String key = year + "-" + month;
            monthlyDeals.add(new MonthlyDealsDTO(monthNames[month - 1],
                    dealMap.getOrDefault(key, 0L)));
            current = current.plusMonths(1);
        }

        return monthlyDeals;
    }
}
