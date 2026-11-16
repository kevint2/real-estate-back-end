package com.realestate.Services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CacheEvictionService {

    private final RedisTemplate<String, Object> redisTemplate;

    public void evictPropertyCacheForAgency(Long agencyId) {
        evictByPattern("realestate:responseAgencyCache:\\[" + agencyId + ", *");
        evictByPattern("realestate:availableForClient:\\[" + agencyId + ", *");
    }

    public void evictPropertyCacheForAgent(Long agencyId, Long userId) {
        evictByPattern("realestate:responseAgencyCache:\\[" + agencyId + ", " + userId + "]");
        evictByPattern("realestate:responseAgencyCache:\\[" + agencyId + ", admin]");
        evictByPattern("realestate:availableForClient:\\[" + agencyId + ", *");
    }

    public void evictDashboardForAgency(Long agencyId) {
        evictByPattern("realestate:dashboardStatsCache:*" + agencyId + "*");
    }

    public void evictDashboardForAgent(Long agencyId, Long userId) {
        evictByPattern("realestate:dashboardStatsCache:*" + agencyId + "," + userId + "*");
        evictByPattern("realestate:dashboardStatsCache:*" + agencyId + "*ROLE_ADMIN*");
    }

    public void evictPublicCacheForAgency(Long agencyId) {
        evictByPattern("realestate:publicSiteData:" + agencyId);
        evictByPattern("realestate:publicProperties:" + agencyId);
        evictByPattern("realestate:publicProperties:" + agencyId + "_*");
        evictByPattern("realestate:publicProperty:" + agencyId + "_*");
        evictByPattern("realestate:publicAgents:" + agencyId);
        evictByPattern("realestate:publicAgent:" + agencyId + "_*");
    }

    private void evictByPattern(String pattern) {
        try (var cursor = redisTemplate.scan(
                org.springframework.data.redis.core.ScanOptions.scanOptions()
                        .match(pattern).count(100).build())) {
            cursor.forEachRemaining(key -> {
                redisTemplate.delete(key);
                log.debug("Evicted key: {}", key);
            });
        } catch (Exception e) {
            log.warn("Cache eviction failed for pattern {}: {}", pattern, e.getMessage());
        }
    }
}
