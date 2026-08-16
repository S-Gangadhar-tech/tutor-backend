package com.tutor.tutor_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationPreferencesDto {
    private Boolean notifySessions;
    private Boolean notifyMessages;
    private Boolean notifyMarketing;
}
