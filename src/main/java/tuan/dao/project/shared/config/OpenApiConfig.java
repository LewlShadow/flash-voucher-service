package tuan.dao.project.shared.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String ADMIN_KEY_SCHEME = "AdminApiKey";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Voucher Issuance Service")
                        .version("1.0.0")
                        .description("""
                                High-performance voucher issuance service for flash-sale campaigns.

                                **Admin endpoints** require the `X-Admin-Key` header. \
                                Click **Authorize** and enter `admin-secret` to unlock them.
                                """))
                .addSecurityItem(new SecurityRequirement().addList(ADMIN_KEY_SCHEME))
                .components(new Components()
                        .addSecuritySchemes(ADMIN_KEY_SCHEME, new SecurityScheme()
                                .name("X-Admin-Key")
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .description("Static admin API key. Value: `admin-secret`")));
    }
}
