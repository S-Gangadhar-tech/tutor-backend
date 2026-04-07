package com.tutor.tutor_backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app.brevo")
@Getter
@Setter
public class BrevoProperties {

    private String apiKey;
    private String senderEmail;
    private String senderName;
}
