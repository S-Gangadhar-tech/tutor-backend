package com.tutor.tutor_backend.service;

import com.tutor.tutor_backend.dto.PlatformSettingsDto;
import com.tutor.tutor_backend.entity.PlatformSetting;
import com.tutor.tutor_backend.repository.PlatformSettingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminSettingsService {

    private final PlatformSettingRepository platformSettingRepository;

    private String getSettingValue(String key, String defaultValue) {
        return platformSettingRepository.findBySettingKey(key)
                .map(PlatformSetting::getSettingValue)
                .orElse(defaultValue);
    }

    private void saveSettingValue(String key, String value, String description) {
        PlatformSetting setting = platformSettingRepository.findBySettingKey(key)
                .orElse(PlatformSetting.builder().settingKey(key).description(description).build());
        setting.setSettingValue(value);
        platformSettingRepository.save(setting);
    }

    @Transactional(readOnly = true)
    public PlatformSettingsDto getSettings() {
        return PlatformSettingsDto.builder()
                .platformName(getSettingValue("PLATFORM_NAME", "Tutor Platform"))
                .supportEmail(getSettingValue("SUPPORT_EMAIL", "support@example.com"))
                .commissionRate(getSettingValue("COMMISSION_RATE", "10"))
                .maintenanceMode(getSettingValue("MAINTENANCE_MODE", "false"))
                .build();
    }

    // ── Enforcement helpers ───────────────────────────────────────
    // MAINTENANCE_MODE is consulted on every inbound request, so the value is
    // cached briefly rather than re-read from the database each time.

    private static final long CACHE_TTL_MS = 10_000;

    private volatile boolean cachedMaintenanceMode;
    private volatile long maintenanceModeReadAt;

    @Transactional(readOnly = true)
    public boolean isMaintenanceMode() {
        long now = System.currentTimeMillis();
        if (now - maintenanceModeReadAt > CACHE_TTL_MS) {
            cachedMaintenanceMode = Boolean.parseBoolean(getSettingValue("MAINTENANCE_MODE", "false"));
            maintenanceModeReadAt = now;
        }
        return cachedMaintenanceMode;
    }

    /** Platform commission as a percentage, e.g. {@code 10} for 10%. Clamped to 0–100. */
    @Transactional(readOnly = true)
    public BigDecimal getCommissionRate() {
        try {
            BigDecimal rate = new BigDecimal(getSettingValue("COMMISSION_RATE", "10").trim());
            return rate.max(BigDecimal.ZERO).min(BigDecimal.valueOf(100));
        } catch (NumberFormatException e) {
            log.warn("COMMISSION_RATE is not a valid number; falling back to 0%");
            return BigDecimal.ZERO;
        }
    }

    /** Fraction of gross the tutor keeps, e.g. 0.9000 when commission is 10%. */
    @Transactional(readOnly = true)
    public BigDecimal getTutorShareMultiplier() {
        return BigDecimal.ONE.subtract(
                getCommissionRate().divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
    }

    @Transactional
    public PlatformSettingsDto updateSettings(PlatformSettingsDto request) {
        if (request.getPlatformName() != null) {
            saveSettingValue("PLATFORM_NAME", request.getPlatformName(), "Global name of the platform");
        }
        if (request.getSupportEmail() != null) {
            saveSettingValue("SUPPORT_EMAIL", request.getSupportEmail(), "Support contact email");
        }
        if (request.getCommissionRate() != null) {
            saveSettingValue("COMMISSION_RATE", request.getCommissionRate(), "Platform commission fee percentage");
        }
        if (request.getMaintenanceMode() != null) {
            saveSettingValue("MAINTENANCE_MODE", request.getMaintenanceMode(), "Is maintenance mode enabled (true/false)");
        }
        // Drop the cache so an admin toggling maintenance mode takes effect at once.
        maintenanceModeReadAt = 0;
        return getSettings();
    }
}
