package com.tutor.tutor_backend.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class MeetingLinkRequest {

    @Size(max = 500, message = "Meeting link must be 500 characters or fewer")
    private String meetingLink;

    @Size(max = 100, message = "Meeting password must be 100 characters or fewer")
    private String meetingPassword;
}
