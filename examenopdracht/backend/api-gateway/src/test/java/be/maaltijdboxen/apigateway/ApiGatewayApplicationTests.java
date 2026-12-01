package be.maaltijdboxen.apigateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.cloud.gateway.server.mvc.config.GatewayMvcProperties;
import org.springframework.cloud.gateway.server.mvc.config.RouteProperties;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false",
        "spring.cloud.config.enabled=false"
})
class ApiGatewayApplicationTests {

    @Autowired
    private GatewayMvcProperties gatewayProperties;

    @Autowired
    private FilterRegistrationBean<?> corsFilter;

    @Test
    void routesEnCorsZijnGeconfigureerd() {
        assertThat(gatewayProperties.getRoutes())
                .extracting(RouteProperties::getId)
                .containsExactlyInAnyOrder("recipe-service", "order-service", "inventory-service", "delivery-service");
        assertThat(corsFilter).isNotNull();
    }
}
