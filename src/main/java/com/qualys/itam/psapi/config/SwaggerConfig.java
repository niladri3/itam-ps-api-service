package com.qualys.itam.psapi.config;

import org.assertj.core.error.ShouldBeRelativePath;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.ReflectionUtils;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.mvc.method.RequestMappingInfoHandlerMapping;
import springfox.documentation.builders.PathSelectors;
import springfox.documentation.builders.RequestHandlerSelectors;
import springfox.documentation.service.ApiInfo;
import springfox.documentation.spi.DocumentationType;
import springfox.documentation.spring.web.plugins.Docket;
import springfox.documentation.spring.web.plugins.WebFluxRequestHandlerProvider;
import springfox.documentation.spring.web.plugins.WebMvcRequestHandlerProvider;
import springfox.documentation.swagger2.annotations.EnableSwagger2;

import javax.servlet.ServletContext;
import java.lang.reflect.Field;
import java.util.List;
import java.util.stream.Collectors;
//import springfox.documentation.service.Contact;

@Configuration
public class SwaggerConfig {

    @Value("${swagger.host}")
    private String swaggerHost;



/*    @Autowired
    public SwaggerConfig(ServletContext servletContext) {
        this.servletContext = servletContext;
    }*/

    @Bean
    public Docket api() {
        return new Docket(DocumentationType.SWAGGER_2)
                .select()
                .apis(RequestHandlerSelectors.basePackage("com.qualys.itam.psapi.webservice"))
                .build()
                .apiInfo(apiInfo())
                .host(swaggerHost);
    }

   /* public Docket apiDocket() {
        return new Docket(DocumentationType.SWAGGER_2)
                .select()
                .apis(RequestHandlerSelectors.any())
                .paths(PathSelectors.any())
                .build();
    }*/

    private ApiInfo apiInfo() {
        ApiInfo apiInfo = new ApiInfo(
                "ITAM API Service for Passive Scanned assets",
                "Qualys IT Asset Management API Service for Passive Scanned Assets",
                "ITAM_PS v1",
                "Terms of service",
                "info@qualys.com",
                "License of API",
                "Some other info");
        return apiInfo;
    }


}
