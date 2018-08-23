package com.qualys.itam.psapi.config;

import com.datastax.driver.core.PlainTextAuthProvider;
import com.qualys.itam.ps.common.schema.config.PSCassandraConfiguration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Configuration
public class ITAMPSApiCassandraConfig extends PSCassandraConfiguration {
    @Bean
    public PlainTextAuthProvider generateAuthProvider(@Value("${itamps-database-dml-username:na}") String cassUsername, @Value("${itamps-database-dml-password:na}") String cassPassword){
        return new PlainTextAuthProvider(cassUsername,cassPassword);
    }

}

