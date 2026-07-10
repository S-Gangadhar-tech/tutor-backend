package com.tutor.tutor_backend.service;

import com.tutor.tutor_backend.dto.PlatformSettingsDto;
import com.tutor.tutor_backend.entity.PlatformSetting;
import com.tutor.tutor_backend.repository.PlatformSettingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        return getSettings();
    }
}
