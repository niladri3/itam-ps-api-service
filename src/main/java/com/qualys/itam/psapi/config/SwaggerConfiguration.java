package com.qualys.itam.psapi.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration
@Slf4j
public class SwaggerConfiguration {

    @Value("${server.servlet.contextPath:/itam-ps-apiv1}")
    private String servletContextPath;

    @Bean
    public OpenAPI webServiceSwaggerMetaData() {
        String serverUrl = "";
        log.info("servletContextPath : "+ servletContextPath);
        log.info("System.getenv(\"K8S_INGRESS_PATH\") " + System.getenv("K8S_INGRESS_PATH"));
        if (ObjectUtils.isEmpty(System.getenv("K8S_INGRESS_PATH")))
            serverUrl = servletContextPath;
        else
            serverUrl = System.getenv("K8S_INGRESS_PATH");
        Server server = new Server().url(serverUrl);

        List<Server> servers = new ArrayList<>();
        servers.add(server);

        return new OpenAPI()
                .info(new Info().title("ITAM-PS API Service")
                        .description("API's to get asset related data")
                        .version(System.getenv("APP_VERSION")))
                .servers(servers);
    }
}
