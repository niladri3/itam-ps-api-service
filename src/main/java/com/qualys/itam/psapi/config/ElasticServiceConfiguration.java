package com.qualys.itam.psapi.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualys.elasticsearch.QueryQqlFactory;
import com.qualys.elasticsearch.service.ElasticSearchFactory;
import com.qualys.qql.QqlInterpreter;
import lombok.Data;
import org.elasticsearch.client.Client;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ComponentScan("com.qualys")
public class ElasticServiceConfiguration {

    @Autowired
    ElasticSearchConfig esConfig;

    @Autowired
    Client client;

    @Autowired
    ElasticSearchFactory elasticSearchFactory;

    @Bean
    public ObjectMapper getObjectMapper() {
        return new ObjectMapper();
    }

    @Bean
    public QueryQqlFactory getQueryQQLFactory() {
        return elasticSearchFactory.getQueryQQLFactory();
    }

    @Bean
    public QqlInterpreter getQQLInterpreter() {
        return new QqlInterpreter(getQueryQQLFactory());
    }

}

