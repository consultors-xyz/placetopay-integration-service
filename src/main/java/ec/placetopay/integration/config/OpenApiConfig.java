package ec.placetopay.integration.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI placeToPayOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("PlaceToPay Integration Service")
                        .description("Microservicio de integración con la pasarela de pagos PlaceToPay. "
                                + "Provee creación de sesiones de pago, consulta de estado, "
                                + "recepción de webhooks y reconciliación automática.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("PlaceToPay Integration Team")
                                .email("dev@placetopay.ec"))
                        .license(new License()
                                .name("Proprietary")
                                .url("https://placetopay.ec")));
    }
}
