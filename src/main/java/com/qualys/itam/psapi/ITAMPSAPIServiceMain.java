package com.qualys.itam.psapi;

import com.qualys.itam.cache.config.CacheApplicationStarter;
import com.qualys.itam.datastore.cassandra.provider.CloudViewCustomerProvider;
import com.qualys.itam.datastore.cassandra.provider.CustomerIndexProvider;
import com.qualys.itam.datastore.cassandra.provider.CustomerProvider;
import com.qualys.itam.kafka.config.ApplicationStarter;
import com.qualys.itam.kafka.config.KafkaInitializer;
import com.qualys.itam.ps.common.cache.config.PSCacheApplicationStarter;
import com.qualys.itam.ps.datastore.ITAMDatastoreApplicationStarter;
import com.qualys.itam.psapi.config.ITAMPSApiConfiguration;
import com.qualys.itam.service.config.ServiceApplicationStarter;
import kafka.server.KafkaConfig;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;

import java.io.File;
import java.io.FileOutputStream;

@Slf4j
@EnableDiscoveryClient
@EnableAutoConfiguration
@EnableConfigurationProperties
@SpringBootApplication
@ComponentScan(basePackages = { "com.qualys" },
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, value ={CustomerProvider.class, CloudViewCustomerProvider.class,
                CustomerIndexProvider.class,CacheApplicationStarter.class, ServiceApplicationStarter.class, PSCacheApplicationStarter.class,
                ITAMDatastoreApplicationStarter.class,ApplicationStarter.class}))
public class ITAMPSAPIServiceMain {

   /* @Autowired
    private ITAMPSApiConfiguration itampsApiConfiguration;*/


    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(ITAMPSAPIServiceMain.class, args);
        System.setProperty("es.set.netty.runtime.available.processors", "false");

        //This is kafka prerequisite properties initialization
        KafkaInitializer kafkaInitializer = context.getBean(KafkaInitializer.class);
        try {
            File tempConfig = File.createTempFile("temp-kafka-config", ".yml");
            CloseableHttpClient client = HttpClients.createDefault();
            try (CloseableHttpResponse response = client.execute(new HttpGet(context.getBean(ITAMPSApiConfiguration.class).getKafkaConfig()))) {
                log.info("Kafka path:"+context.getBean(ITAMPSApiConfiguration.class)
                        .getKafkaConfig());
                HttpEntity entity = response.getEntity();
                if (entity != null) {
                    try (FileOutputStream outstream = new FileOutputStream(tempConfig)) {
                        entity.writeTo(outstream);
                    }
                }
            }
            kafkaInitializer.init(tempConfig.getAbsolutePath());
        } catch (Exception e) {
            log.error("Error in Kafka Initializing by QConsul,Stopping service", e);
            System.exit(0);
        }
    }
}