package gt.edu.cunoc.electoral.configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

// Datos generales de Swagger y el esquema bearer: el token lo emite electoral-api en POST /api/v1/auth/login
@Configuration
@OpenAPIDefinition(info = @Info(title = "Empadronamiento", version = "v1",
        description = "Padrón y empadronamiento del proceso electoral simulado. Empadronarse es una SAGA con "
                + "estado consultable y los errores siguen Problem Details (RFC 9457)."))
@SecurityScheme(name = "bearer", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT",
        description = "Pegue el accessToken del login, sin la palabra Bearer")
class OpenApiConfiguration {
}
