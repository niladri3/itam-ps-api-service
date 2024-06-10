package com.qualys.itam.psapi.cron;

import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.response.ElasticSearchCrudResponse;
import com.qualys.itam.psapi.service.es.ElasticSearchCrudService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;


@Slf4j
@Configuration
@EnableScheduling
@ComponentScan(basePackages = {"com.qualys.itam.psapi"})
public class ElasticSearchCrudCron {
    @Autowired
    ElasticSearchCrudService elasticSearchCrudService;
    @Autowired
    ElasticSearchConfig elasticSearchConfig;

    @Autowired
    @Scheduled(cron = "${itam.ps.es.delete.traffic.index.cron:0 0 0 * * ?}")
    public void scheduleTrafficIndexDeletion() {
        log.info("Starting scheduled traffic index deletion job with params: [{}], :[{}], :[{}]",
                elasticSearchConfig.getStartingDay(), elasticSearchConfig.getDaysToLookBack(),
                elasticSearchConfig.getEsTrafficIndexDeletionCronExp());
        ElasticSearchCrudResponse elasticSearchCrudResponse =
                elasticSearchCrudService.cleanOlderTrafficIndex(elasticSearchConfig.getStartingDay(),
                        elasticSearchConfig.getDaysToLookBack());
        log.info("Finished scheduled traffic index deletion job with params: [{}], :[{}] with response:[{}]",
                elasticSearchConfig.getStartingDay(), elasticSearchConfig.getDaysToLookBack(),
                elasticSearchCrudResponse);
    }
}
