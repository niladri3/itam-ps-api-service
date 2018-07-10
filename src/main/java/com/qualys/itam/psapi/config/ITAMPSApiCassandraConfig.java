package com.qualys.itam.psapi.config;

import com.qualys.itam.ps.common.schema.config.PSCassandraConfiguration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;


@Configuration
@ConfigurationProperties
public class ITAMPSApiCassandraConfig extends PSCassandraConfiguration {

}

