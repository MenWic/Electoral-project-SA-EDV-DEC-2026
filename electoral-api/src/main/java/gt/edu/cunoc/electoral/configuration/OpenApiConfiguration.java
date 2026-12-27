package gt.edu.cunoc.electoral.configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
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
    private static final String PROBLEM = "ProblemDetail";

    // springdoc describe los errores con el cuerpo del éxito: aquí quedan como Problem Details, y toda operación con
    // token declara además sus 401 y 403
    @Bean
    OpenApiCustomizer problemDetailsInErrors() {
        return api -> {
            api.getComponents().addSchemas(PROBLEM, problemSchema());
            api.getPaths().values().stream()
                    .flatMap(path -> path.readOperations().stream())
                    .forEach(OpenApiConfiguration::describeErrors);
        };
    }

    private static void describeErrors(Operation operation) {
        var responses = operation.getResponses();
        if (operation.getSecurity() != null) {
            responses.addApiResponse("401", new ApiResponse().description("Sin token válido"));
            responses.addApiResponse("403", new ApiResponse().description("El rol no lo permite"));
        }
        responses.forEach((code, response) -> {
            if (code.startsWith("4") || code.startsWith("5")) {
                response.setContent(problemContent());
            }
        });
    }

    private static Content problemContent() {
        var reference = new Schema<>().$ref("#/components/schemas/" + PROBLEM);
        return new Content().addMediaType("application/problem+json", new MediaType().schema(reference));
    }

    private static Schema<?> problemSchema() {
        return new ObjectSchema()
                .addProperty("title", new StringSchema())
                .addProperty("status", new IntegerSchema())
                .addProperty("detail", new StringSchema().description("Motivo, en español"))
                .addProperty("instance", new StringSchema())
                .addProperty("traceId", new StringSchema().description("Identifica la petición en los logs"));
    }
}
