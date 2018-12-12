package com.qualys.itam.psapi.config;

import com.qualys.itam.psapi.service.Constants;
import lombok.Data;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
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

    public List<String> trafficValueTokens = new ArrayList<String>(){{
        add(Constants.trafficSummaryTokens.get("traffic.ingress"));
        add(Constants.trafficSummaryTokens.get("traffic.egress"));
    }};
}