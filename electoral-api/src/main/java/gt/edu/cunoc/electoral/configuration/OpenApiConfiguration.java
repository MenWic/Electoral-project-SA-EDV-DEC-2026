package gt.edu.cunoc.electoral.configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.prepost.PreAuthorize;

// Datos generales de Swagger y el esquema bearer: el token sale de POST /api/v1/auth/login
@Configuration
@OpenAPIDefinition(info = @Info(title = "Sistema electoral", version = "v1",
        description = "Cuentas, elecciones, centros, mesas, partidos y candidaturas. Las fechas se envían en hora de "
                + "Guatemala y los errores siguen Problem Details (RFC 9457). Los clientes entran por el Gateway "
                + "(puerto 8080); esta dirección directa es para desarrollo."),
        tags = {
                @Tag(name = "Autenticación", description = "Registro de ciudadanos e inicio de sesión"),
                @Tag(name = "Elecciones", description = "Creación, calendario y cambios de estado"),
                @Tag(name = "Centros y mesas", description = "Estructura de votación por municipio y su ocupación"),
                @Tag(name = "Partidos y candidaturas", description = "Inscripción, revisión, corrección y consulta"),
                @Tag(name = "Interno",
                        description = "Reserva de lugares para la SAGA de empadronamiento; sin ruta en el Gateway")
        })
@SecurityScheme(name = "bearer", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT",
        description = "Pegue el accessToken del login, sin la palabra Bearer")
@SecurityScheme(name = "service", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT",
        description = "Token de un minuto que firma enrollment-service con su propia clave; no lo usan las personas")
class OpenApiConfiguration {
    private static final String PROBLEM = "ProblemDetail";
    private static final SecurityRequirement NO_TOKEN = new SecurityRequirement();

    // springdoc describe los errores con el cuerpo del éxito: aquí quedan como Problem Details. Los errores comunes
    // (400 con datos de entrada, 401 y 403 con token) se agregan aquí y cada Endpoint declara solo los suyos
    @Bean
    OpenApiCustomizer problemDetailsInErrors() {
        return api -> {
            api.getComponents().addSchemas(PROBLEM, problemSchema());
            api.getPaths().values().stream()
                    .flatMap(path -> path.readOperations().stream())
                    .forEach(OpenApiConfiguration::describeErrors);
        };
    }

    // Las consultas públicas aceptan token porque el representante y el personal ven más: aquí queda como opcional
    // Si el Endpoint declara su propio 401, el token es obligatorio
    @Bean
    OperationCustomizer optionalTokenInPublicOperations() {
        return (operation, handler) -> {
            var access = handler.getMethodAnnotation(PreAuthorize.class);
            boolean isPublic = access != null && "permitAll()".equals(access.value());
            boolean requiresToken = operation.getResponses().containsKey("401");
            if (isPublic && !requiresToken && operation.getSecurity() != null) {
                operation.addSecurityItem(NO_TOKEN);
            }
            return operation;
        };
    }

    private static void describeErrors(Operation operation) {
        var responses = operation.getResponses();
        if (hasInputToValidate(operation)) {
            responses.putIfAbsent("400",
                    new ApiResponse().description("Formato incorrecto; errors detalla cada campo"));
        }
        // Quien declara su propio 401 responde 404 a quien no tiene permiso, no 403
        if (operation.getSecurity() != null && !responses.containsKey("401")) {
            responses.addApiResponse("401", new ApiResponse().description("Sin token válido"));
            if (!operation.getSecurity().contains(NO_TOKEN)) {
                responses.putIfAbsent("403", new ApiResponse().description("El rol no lo permite"));
            }
        }
        responses.forEach((code, response) -> {
            if (code.startsWith("4") || code.startsWith("5")) {
                response.setContent(problemContent());
            }
        });
    }

    // Los códigos de texto libre en la ruta no se validan: si no existen, responden 404
    private static boolean hasInputToValidate(Operation operation) {
        if (operation.getRequestBody() != null) {
            return true;
        }
        return operation.getParameters() != null && operation.getParameters().stream()
                .map(Parameter::getSchema)
                .anyMatch(schema -> schema.getFormat() != null || schema.getEnum() != null
                        || schema.getPattern() != null || !schema.getTypes().contains("string"));
    }

    private static Content problemContent() {
        var reference = new Schema<>().$ref("#/components/schemas/" + PROBLEM);
        return new Content().addMediaType("application/problem+json", new MediaType().schema(reference));
    }

    private static Schema<?> problemSchema() {
        var violation = new ObjectSchema()
                .addProperty("field", new StringSchema().description("Campo o parámetro").example("page"))
                .addProperty("message", new StringSchema().description("Qué corregir")
                        .example("La página empieza en 0"));
        return new ObjectSchema()
                .addProperty("type", new StringSchema().description("Identifica la clase de error")
                        .example("https://electoral.example/problems/conflict"))
                .addProperty("title", new StringSchema().description("Nombre de la clase de error")
                        .example("Conflicto"))
                .addProperty("status", new IntegerSchema().description("Código HTTP").example(409))
                .addProperty("detail", new StringSchema().description("Motivo, en español")
                        .example("Los datos entran en conflicto con el estado actual."))
                .addProperty("instance", new StringSchema().description("Ruta solicitada")
                        .example("/api/v1/elections"))
                .addProperty("traceId", new StringSchema().description("Identifica la petición en los logs")
                        .example("4f1c9a7e2b6d4c03"))
                .addProperty("errors", new ArraySchema().items(violation)
                        .description("Solo en 400: cada campo con formato incorrecto"));
    }
}
