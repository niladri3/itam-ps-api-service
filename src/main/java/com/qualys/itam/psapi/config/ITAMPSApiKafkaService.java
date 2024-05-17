package com.qualys.itam.psapi.config;
import com.qualys.itam.ps.service.CommonKafkaService;
import com.qualys.libraries.mom.QkafkaClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.io.ByteArrayInputStream;
import java.io.InputStream;

@Service
@Slf4j
public class ITAMPSApiKafkaService {
    @Value("${spring.cloud.consul.host}")
    private String consulHost;

    @Value("${spring.cloud.consul.port}")
    private String consulPort;

    @Value("${spring.cloud.consul.config.prefix}")
    private String consulPrefix;

    @Value("${kafkaClientFileName}")
    private String kafkaClientFileName;

    @Value("${spring.cloud.consul.config.default-context:na}")
    private String defaultContext;

    @Value("${itampsMetricsConsulPrefix}")
    private String itampsMetricsConsulPrefix;

    @PostConstruct
    private void init()
    {
        try {
            log.info("consulHost System Property value is -- " + consulHost);
            log.info("consulPort System Property value is -- " + consulPort);

            String consulBaseUrl = "http://" + consulHost + ":" + consulPort;

            log.info("consulBaseURL System Property value is -- " + consulBaseUrl);
            log.info("consulPrefix System Property value is -- " + consulPrefix);
            if (StringUtils.isEmpty(kafkaClientFileName))
                kafkaClientFileName = "kafka-client.yml";
            log.info("Kafka Client File Name System Property value is -- " + kafkaClientFileName);

            String kafkaHostsConfig = CommonKafkaService.getConsulPropertiesInputStream(consulBaseUrl, itampsMetricsConsulPrefix, kafkaClientFileName);
            String consulFolderForService[] = this.defaultContext.split("/");
            String consulPrefixForService = this.consulPrefix + "/" + consulFolderForService[0];
            String serviceKafkaProperties = CommonKafkaService.getConsulPropertiesInputStream(consulBaseUrl, consulPrefixForService, kafkaClientFileName);

            String kafkaProperties = kafkaHostsConfig + "\n" + serviceKafkaProperties;
            log.debug("Combined kafka properties : [{}]", kafkaProperties);
            InputStream kafkaInputStream = new ByteArrayInputStream(kafkaProperties.getBytes());

            QkafkaClient.loadConfiguration(kafkaInputStream);
            log.info("Kafka initialization successful");
        }catch (Exception e){
            log.error("Error in kafka initialization , error is : ", e);
            System.exit(-1);
        }
    }

    @PreDestroy
    private void close() {
        log.info("Shutting Kafka Module");
        QkafkaClient.shutdown();
        log.info("Shut Kafka Module");
    }
}
