package com.qualys.itam.psapi.jobs;

import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.config.ITAMPSApiConfiguration;
import com.qualys.itam.psapi.service.CustomerAssetMigrationService;
import com.qualys.itam.service.Job.ITAMJob;
import com.qualys.itam.service.exception.ITAMException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@Scope("prototype")
@Slf4j
public class CustomerDataMigrationJob extends ITAMJob {

    @Autowired
    private CustomerAssetMigrationService customerAssetMigrationService;

    private List<Object> migratedDataBatchedList = new ArrayList<>();
    private String customerUUID = "";
    private CountDownLatch latch;
    AtomicInteger count ;
    AtomicInteger cassMissAtomicCount;

    @Override
    public void init(Map<String, Object> map) throws ITAMException {
       this.migratedDataBatchedList =  (List<Object>)map.get("list");
       this.customerUUID = (String)map.get("customerUUID");
       this.latch = (CountDownLatch) map.get("latch");
       this.count = (AtomicInteger) map.get("atomicCount");
       this.cassMissAtomicCount = (AtomicInteger) map.get("cassMissAtomicCount");
    }

    @Override
    public void execute() {

        try {
            for (Object ele : migratedDataBatchedList) {
                try {
                    customerAssetMigrationService.initiateMigrationToGRC(customerUUID, ele.toString(), cassMissAtomicCount);
                    count.getAndIncrement();
                }catch (Exception e){
                    ITAMPSApiConfiguration.CUSTOMER_MIGRATION_FAILURE_COUNT_MAP.get(customerUUID).getAndIncrement();
                }

            }
            log.info("No of assets successfully migrated for customer [{}] is [{}]",customerUUID,count.intValue()-cassMissAtomicCount.intValue());
            log.info("No of assets missing in cassandra  for customer [{}] is [{}]",customerUUID,cassMissAtomicCount);
        }catch (Exception c){
            log.error("Exception occurred while initiating  migration for customer [{}]  and exception is ", customerUUID,c);
        }finally {
            latch.countDown();
        }

    }
}
