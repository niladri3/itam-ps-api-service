package com.qualys.itam.psapi;

import com.qualys.itam.cache.config.CacheApplicationStarter;
import com.qualys.itam.datastore.cassandra.provider.CustomerIndexProvider;
import com.qualys.itam.kafka.config.ApplicationStarter;
import com.qualys.itam.ps.common.cache.config.PSCacheApplicationStarter;
import com.qualys.itam.service.config.ServiceApplicationStarter;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;

@EnableDiscoveryClient
@EnableAutoConfiguration
@EnableConfigurationProperties
@SpringBootApplication
@ComponentScan(basePackages = { "com.qualys" },
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, value ={CustomerIndexProvider.class,
                CacheApplicationStarter.class, ServiceApplicationStarter.class, PSCacheApplicationStarter.class,
                ApplicationStarter.class}))
public class ITAMPSAPIServiceMain {
    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(ITAMPSAPIServiceMain.class, args);
        System.setProperty("es.set.netty.runtime.available.processors", "false");
    }
}