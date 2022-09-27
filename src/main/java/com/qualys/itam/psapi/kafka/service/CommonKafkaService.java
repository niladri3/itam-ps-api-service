package com.qualys.itam.psapi.kafka.service;

import com.orbitz.consul.Consul;
import com.orbitz.consul.KeyValueClient;
import org.apache.commons.lang3.Validate;


public class CommonKafkaService {
    public static String getConsulPropertiesInputStream(String consulBaseUrl, String consulKey, String kafkaClientFileName) {
        Validate.notNull(consulBaseUrl);
        Validate.notNull(consulKey);
        Validate.notNull(kafkaClientFileName);
        Consul consul = Consul.builder().withUrl(consulBaseUrl).build();
        KeyValueClient keyValueClient = consul.keyValueClient();
        consulKey = consulKey + "/" + kafkaClientFileName;
        String kafkaClientFileString = (String)keyValueClient.getValueAsString(consulKey).get();
        return kafkaClientFileString;
    }
}
