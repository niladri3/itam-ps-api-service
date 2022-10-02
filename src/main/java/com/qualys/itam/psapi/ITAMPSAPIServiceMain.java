package com.qualys.itam.psapi;

import com.qualys.itam.cache.config.CacheApplicationStarter;
import com.qualys.itam.kafka.config.ApplicationStarter;
import com.qualys.itam.ps.common.cache.config.PSCacheApplicationStarter;
import com.qualys.itam.ps.datastore.ITAMDatastoreApplicationStarter;
import com.qualys.itam.psapi.config.ITAMPSApiKafkaService;
import com.qualys.itam.service.config.ServiceApplicationStarter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;


@Slf4j
@EnableDiscoveryClient
@EnableAutoConfiguration
@EnableConfigurationProperties
@SpringBootApplication
@ComponentScan(basePackages = { "com.qualys" },
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, value ={CacheApplicationStarter.class, ServiceApplicationStarter.class, PSCacheApplicationStarter.class,
                ITAMDatastoreApplicationStarter.class,ApplicationStarter.class}))
public class ITAMPSAPIServiceMain {


    public static void main(String[] args) {
        try {
            ConfigurableApplicationContext context = SpringApplication.run(ITAMPSAPIServiceMain.class, args);
            System.setProperty("es.set.netty.runtime.available.processors", "false");
           // context.getBean(ITAMPSApiKafkaService.class).init();
        }catch (Exception e){
            log.error("exception occurred while starting the application");
        }
    }
}