package com.qualys.itam.psapi.config;

import info.archinnov.achilles.generated.ManagerFactory_For_ITAM_PS;
import info.archinnov.achilles.generated.manager.AssetFeedbackDetails_Manager;
import info.archinnov.achilles.generated.manager.PSAssetDetails_Manager;
import info.archinnov.achilles.generated.manager.PSTraffic_Manager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;


@Component
public class ITAMPSApiManagerConfiguration {

    @Autowired
    private ManagerFactory_For_ITAM_PS managerFactory_for_itam_ps;


    @Bean
    public PSAssetDetails_Manager getPSAssetDetailsManager() {
        return this.managerFactory_for_itam_ps.forPSAssetDetails();
    }

    @Bean
    public AssetFeedbackDetails_Manager getPSAssetFeedbackDetailsManager() {
        return this.managerFactory_for_itam_ps.forAssetFeedbackDetails();
    }



    @Bean
    public PSTraffic_Manager getPSTrafficManager() {
        return this.managerFactory_for_itam_ps.forPSTraffic();
    }



}