package freight.atexproject.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/*
  Config Swagger / OpenAPI pour Atex.
  Accès une fois l'appli lancée :
    - UI interactive : http://localhost:8080/swagger-ui.html
    - JSON brut      : http://localhost:8080/v3/api-docs

  Le bouton "Authorize" en haut de l'UI permet de coller un JWT
  (sans "Bearer ", juste le token) pour tester les endpoints protégés.
*/
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI atexOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Atex API")
                        .description("API REST de la plateforme B2B de procurement Atex — "
                                + "gestion des produits, demandes de devis (Inquiry/RFQ), "
                                + "quotations et négociation, supplier matching, notifications.")
                        .version("v1.0")
                        .contact(new Contact()
                                .name("Chou")
                                .email("contact@atexproject.com")))
                .servers(List.of(
                        new Server().url("http://localhost:8080/api").description("Environnement local")
                ))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME, new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Coller le JWT obtenu via /auth/login (sans le préfixe \"Bearer \")")));
    }
}