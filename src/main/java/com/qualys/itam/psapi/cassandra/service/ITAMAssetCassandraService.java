package com.qualys.itam.psapi.cassandra.service;

import com.qualys.itam.ps.common.schema.dto.PSAssetDetails;
import com.qualys.itam.ps.common.schema.dto.PSTraffic;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.exception.ITAMDatabaseException;
import com.qualys.itam.psapi.repository.PSAssetDetailsRepository;
import com.qualys.itam.psapi.repository.PSTrafficDetailsRepository;
import com.qualys.itam.service.config.ApplicationContextProvider;
import org.springframework.stereotype.Service;

import java.util.List;


@Service
public class ITAMAssetCassandraService {

    public List<PSAssetDetails> getByCustLeIdAndLeAssetIds(String customerId, List<String> leAssetIds) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getByCustLeIdAndLeAssetIds(customerId, leAssetIds);
    }

    public PSAssetDetails getByCustUUIDAndLeAssetId(String customerId, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getByCustUUIDAndLeAssetId(customerId, leAssetId);
    }

    public List<PSAssetDetails> getByLeAssetIdsWithBatch(String customerId, List<String> leAssetIds, int batchSize) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getByLeAssetIdsWithBatch(customerId, leAssetIds, batchSize);
    }

    public PSAssetDetails getPSAssetDetails(String customerId, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetails(customerId, leAssetId);
    }

    public PSAssetDetails getPSAssetDetailsAssetSummary(String customerId, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsAssetSummary(customerId, leAssetId);
    }

    public PSAssetDetails getPSAssetDetailsSystemInformation(String customerId, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsSystemInformation(customerId, leAssetId);
    }

    public PSAssetDetails getPSAssetDetailsNetworkInformation(String customerId, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsNetworkInformation(customerId, leAssetId);
    }

    public PSAssetDetails getPSAssetMergeHistory(String customerId, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetMergeHistory(customerId, leAssetId);
    }


    public PSAssetDetails getPSAssetDetailsOpenPorts(String customerId, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsOpenPorts(customerId, leAssetId);
    }


    /*
    public List<PSTraffic> getPSAssetDetailsTraffic(long customerId, String leId, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsTraffic(customerId, leId, leAssetId);
    }
    */

    /*
    public PSAssetDetails getPSAssetDetailsDestPortServicesTrafficLatest(long customerId, String leId, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsDestPortServicesTrafficLatest(customerId, leId, leAssetId);
    }
    */

    /*
    public PSTraffic getPSAssetDetailsDestPortServicesTrafficForTimeStamp(long customerId, String leId, String leAssetId, Long timestamp) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsDestPortServicesTrafficForTimeStamp(customerId, leId, leAssetId, timestamp);
    }
    */

    public List<PSTraffic> getTrafficDetailsByAppTrafficAsAndServiceFamilyForTSRange(String customerId, List<String> leAssetIds, String application, String serviceFamily, String detectedService, String trafficAs, Long startTs, Long endTs) throws ITAMCassandraException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSTrafficDetailsRepository.class)
                .readByAppAsServerAndServiceFamilyForTSRange(customerId, leAssetIds, application, serviceFamily, detectedService, trafficAs, startTs, endTs);
    }

    public PSAssetDetails getAssetScannerDetails(String customerUUID, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getAssetScannerDetails(customerUUID, leAssetId);
    }
}
