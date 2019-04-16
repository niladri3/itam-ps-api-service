package com.qualys.itam.psapi.config;

import com.qualys.itam.kafka.producer.callback.ITAMKafkaProducerCallback;
import jdk.nashorn.internal.objects.annotations.Getter;
import lombok.AccessLevel;
import lombok.Data;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Data
@Configuration
public class ITAMPSApiConfiguration {

    @Autowired
    ITAMPSApiMonitoringConfig monitoringConfig;

    @Value("${itam.kafka.config.loc}")
    @Setter(AccessLevel.NONE)
    private String kafkaConfig;

    @Bean
    @ConditionalOnMissingBean(RestTemplate.class)
    public RestTemplate geRestTemplate() {
        return new RestTemplate();
    }


}