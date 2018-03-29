package com.qualys.itam.psapi.config;

import lombok.Data;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

import java.util.LinkedHashMap;
import java.util.Map;


@Data
@Configuration
@ComponentScan("com.qualys")
@ConfigurationProperties(prefix = "search")
@EnableConfigurationProperties
@Slf4j
public class SearchTokenMapping {

    @Getter
    private Map<String, String> searchTokens = new LinkedHashMap<>();

    public String getESToken(String searchToken) {
        return searchTokens.get(searchToken);
    }
}