package lk.acpt.pos.service;

import lk.acpt.pos.dto.request.SettingsRequest;
import lk.acpt.pos.dto.response.SettingsResponse;
import lk.acpt.pos.entity.Settings;

public interface SettingsService {

    SettingsResponse getSettings();

    SettingsResponse updateSettings(SettingsRequest request);

    Settings getSettingsEntity();
}
