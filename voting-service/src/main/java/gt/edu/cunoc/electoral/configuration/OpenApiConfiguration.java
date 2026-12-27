package gt.edu.cunoc.electoral.configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

// Datos generales de Swagger y el esquema bearer: el token lo emite electoral-api en POST /api/v1/auth/login
@Configuration
@OpenAPIDefinition(info = @Info(title = "Votación", version = "v1",
        description = "Papeleta, voto, participación y resultados del proceso electoral simulado. Los errores "
                + "siguen Problem Details (RFC 9457)."))
@SecurityScheme(name = "bearer", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT",
        description = "Pegue el accessToken del login, sin la palabra Bearer")
class OpenApiConfiguration {
}
