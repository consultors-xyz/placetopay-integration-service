package ec.placetopay.integration.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "placetopay")
public class PlaceToPayConfig {
    private String baseUrl;
    private String login;
    private String secretKey;
    private long   sessionExpirationMinutes = 30;

    
}
