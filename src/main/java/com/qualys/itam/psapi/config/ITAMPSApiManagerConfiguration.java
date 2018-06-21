package com.qualys.itam.psapi.config;

import com.qualys.itam.datastore.cassandra.config.ManagerConfiguration;
import info.archinnov.achilles.generated.manager.PSAssetDetails_Manager;
import info.archinnov.achilles.generated.manager.PSTraffic_Manager;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;


@Component
public class ITAMPSApiManagerConfiguration extends ManagerConfiguration {

    @Bean
    public PSAssetDetails_Manager getPSAssetDetailsManager() {
        return this.managerFactory.forPSAssetDetails();
    }



    @Bean
    public PSTraffic_Manager getPSTrafficManager() {
        return this.managerFactory.forPSTraffic();
    }



}