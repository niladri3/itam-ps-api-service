package com.qualys.itam.psapi.config;

import lombok.AccessLevel;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;

@Data
@Configuration
public class ITAMPSApiConfiguration {

    @Autowired
    ITAMPSApiMonitoringConfig monitoringConfig;

    @Value("${itam.kafka.config.loc}")
    @Setter(AccessLevel.NONE)
    private String kafkaConfig;

    @Getter
    @Setter
    public static final ConcurrentMap<String,AtomicLong> CUSTOMER_MIGRATION_FAILURE_COUNT_MAP = new ConcurrentHashMap<>();

    @Bean
    @ConditionalOnMissingBean(RestTemplate.class)
    public RestTemplate geRestTemplate() {
        return new RestTemplate();
    }


}