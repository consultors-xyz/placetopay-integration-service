package ec.placetopay.integration;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PlacetopayIntegrationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PlacetopayIntegrationServiceApplication.class, args);
    }

}
