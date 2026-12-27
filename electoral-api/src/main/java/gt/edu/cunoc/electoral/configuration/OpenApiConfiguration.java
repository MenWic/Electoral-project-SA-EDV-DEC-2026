package gt.edu.cunoc.electoral.configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

// Datos generales de Swagger y el esquema bearer: el token sale de POST /api/v1/auth/login
@Configuration
@OpenAPIDefinition(info = @Info(title = "Sistema electoral", version = "v1",
        description = "Backend del proceso electoral simulado. Las fechas se envían en hora de Guatemala "
                + "y los errores siguen Problem Details (RFC 9457)."))
@SecurityScheme(name = "bearer", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT",
        description = "Pegue el accessToken del login, sin la palabra Bearer")
@SecurityScheme(name = "service", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT",
        description = "Token de un minuto que firma enrollment-service con su propia clave; no lo usan las personas")
class OpenApiConfiguration {
}
