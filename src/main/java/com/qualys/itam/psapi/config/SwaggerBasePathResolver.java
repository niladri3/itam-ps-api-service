package com.qualys.itam.psapi.config;

import io.swagger.models.Path;
import io.swagger.models.Swagger;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponents;
import springfox.documentation.spi.DocumentationType;
import springfox.documentation.swagger.common.HostNameProvider;
import springfox.documentation.swagger2.web.SwaggerTransformationContext;
import springfox.documentation.swagger2.web.WebMvcSwaggerTransformationFilter;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1000)
public class SwaggerBasePathResolver implements WebMvcSwaggerTransformationFilter {

    @Value("${swagger.host}")
    private String swaggerHost;

    @Value("${swagger.basepath}")
    private String swaggerBasePath;

    @Override
    public Swagger transform(SwaggerTransformationContext<HttpServletRequest> context) {
        Swagger swagger = context.getSpecification();
        context.request().ifPresent(servletRequest -> {
            UriComponents uriComponents = HostNameProvider.componentsFrom(servletRequest, swagger.getBasePath());
            swagger.host(formHostname(uriComponents));
            // set Swagger base path
            String basePath;
            if (StringUtils.isNotEmpty(uriComponents.getPath())) {
                basePath = uriComponents.getPath();
                // rewrite paths to remove the leading base path from each endpoint
                final Map<String, Path> newPaths = swagger.getPaths().entrySet().stream()
                        .collect(Collectors.toMap(
                                entry -> entry.getKey().replaceAll("^" + basePath, ""),
                                Map.Entry::getValue));
                swagger.setPaths(newPaths);
            } /*else {
                // no need to rewrite paths
                basePath = swaggerBasePath;
            }*/
            swagger.basePath(swaggerBasePath);
        });
        return swagger;
    }

    /**
     * Returns if a plugin should be invoked according to the given delimiter.
     *
     * @param delimiter must not be {@literal null}.
     * @return if the plugin should be invoked
     */
    @Override
    public boolean supports(DocumentationType delimiter) {
        return delimiter == DocumentationType.SWAGGER_2;
    }

    private String formHostname(UriComponents uriComponents) {
        String host = uriComponents.getHost();
        if (StringUtils.isEmpty(host) || host.trim().isEmpty()) {
            host = swaggerHost;
        }
        int port = uriComponents.getPort();
        if (port > -1) {
            return String.format("%s:%d", host, port);
        }
        return host;
    }

}