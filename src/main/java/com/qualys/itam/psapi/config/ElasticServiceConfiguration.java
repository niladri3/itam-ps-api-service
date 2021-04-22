package com.qualys.itam.psapi.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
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
import org.springframework.context.annotation.Primary;

@Data
@Configuration
public class ElasticServiceConfiguration {

    @Autowired
    ElasticSearchConfig esConfig;

    @Autowired
    Client client;

    @Autowired
    ElasticSearchFactory elasticSearchFactory;

    @Bean
    @Primary
    public ObjectMapper getObjectMapper() {
        ObjectMapper mapper=new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES,false);
        return mapper;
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

