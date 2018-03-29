package com.qualys.itam.psapi.config;

import com.qualys.itam.datastore.cassandra.config.ManagerConfiguration;
import info.archinnov.achilles.generated.manager.PSAssetDetails_Manager;
//import info.archinnov.achilles.generated.manager.SWMappingWrapper_Manager;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;


@Component
public class ITAMPSApiManagerConfiguration extends ManagerConfiguration {

    @Bean
    public PSAssetDetails_Manager getAssetDetailsAllDTOManager() {
        return this.managerFactory.forPSAssetDetails();
    }

    /*
    @Bean
    public SWMappingWrapper_Manager getSwMappingWrapperManager() {
        return this.managerFactory.forSWMappingWrapper();
    }
    */
}