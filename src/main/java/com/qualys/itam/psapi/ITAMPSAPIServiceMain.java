package com.qualys.itam.psapi;

import com.qualys.itam.ps.common.cache.config.PSCacheApplicationStarter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.elasticsearch.ElasticsearchRestClientAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;


@Slf4j
@EnableDiscoveryClient
@EnableAutoConfiguration(exclude = {ElasticsearchRestClientAutoConfiguration.class})
@EnableConfigurationProperties
@SpringBootApplication
@ComponentScan(basePackages = {"com.qualys"},
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, value = {PSCacheApplicationStarter.class}))
public class ITAMPSAPIServiceMain {


    public static void main(String[] args) {
        SpringApplication.run(ITAMPSAPIServiceMain.class, args);
    }
}