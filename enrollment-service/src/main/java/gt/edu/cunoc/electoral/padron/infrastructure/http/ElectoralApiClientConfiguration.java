package gt.edu.cunoc.electoral.padron.infrastructure.http;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.service.registry.ImportHttpServices;

// El nombre del grupo es el del servicio en Eureka: LoadBalancer elige la instancia, sin host ni puerto
@Configuration(proxyBeanMethods = false)
@ImportHttpServices(group = "electoral-api", types = {ISeatReservationsClient.class, ITableOccupancyClient.class})
class ElectoralApiClientConfiguration {
}
