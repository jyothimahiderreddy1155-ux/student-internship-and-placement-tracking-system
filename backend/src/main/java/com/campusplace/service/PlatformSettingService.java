package com.campusplace.service;

import com.campusplace.domain.entity.PlatformSetting;
import com.campusplace.repository.PlatformSettingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PlatformSettingService {

    private final PlatformSettingRepository settingRepository;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public List<PlatformSetting> findAll() {
        return settingRepository.findAll();
    }

    @Transactional(readOnly = true)
    public String getString(String key, String defaultValue) {
        return settingRepository.findById(key)
                .map(PlatformSetting::getSettingValue)
                .orElse(defaultValue);
    }

    @Transactional(readOnly = true)
    public int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(getString(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    @Transactional(readOnly = true)
    public boolean getBoolean(String key, boolean defaultValue) {
        return Boolean.parseBoolean(getString(key, String.valueOf(defaultValue)));
    }

    @Transactional(readOnly = true)
    public BigDecimal getDecimal(String key, BigDecimal defaultValue) {
        try {
            return new BigDecimal(getString(key, defaultValue.toPlainString()));
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    @Transactional
    public List<PlatformSetting> updateSettings(Map<String, String> updates) {
        for (Map.Entry<String, String> entry : updates.entrySet()) {
            PlatformSetting setting = settingRepository.findById(entry.getKey())
                    .orElse(PlatformSetting.builder().settingKey(entry.getKey()).build());
            String prev = setting.getSettingValue();
            setting.setSettingValue(entry.getValue());
            settingRepository.save(setting);
            auditLogService.log("SETTING_UPDATED", "PLATFORM_SETTING", entry.getKey(), prev, entry.getValue());
        }
        return settingRepository.findAll();
    }
}
