package com.qualys.itam.psapi.cassandra.service;

import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
//import com.qualys.itam.psapi.config.ITAMApiMonitoringConfig;
import com.qualys.itam.psapi.repository.PSAssetDetailsRepository;
import com.qualys.itam.psapi.exception.ITAMDatabaseException;
import com.qualys.itam.schema.dto.psa.PSAssetDetails;
import com.qualys.itam.schema.dto.psa.PSTraffic;
import com.qualys.itam.service.config.ApplicationContextProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ITAMAssetCassandraService {

    public PSAssetDetails getPSAssetDetails(long customerId, String leId, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetails(customerId, leId, leAssetId);
    }

    public PSAssetDetails getPSAssetDetailsAssetSummary(long customerId, String leId, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsAssetSummary(customerId, leId, leAssetId);
    }

    public PSAssetDetails getPSAssetDetailsSystemInformation(long customerId, String leId, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsSystemInformation(customerId, leId, leAssetId);
    }

    public PSAssetDetails getPSAssetDetailsNetworkInformation(long customerId, String leId, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsNetworkInformation(customerId, leId, leAssetId);
    }

    public PSAssetDetails getPSAssetDetailsOpenPorts(long customerId, String leId, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsOpenPorts(customerId, leId, leAssetId);
    }

    public List<PSTraffic> getPSAssetDetailsTraffic(long customerId, String leId, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsTraffic(customerId, leId, leAssetId);
    }

    public PSAssetDetails getPSAssetDetailsDestPortServicesTrafficLatest(long customerId, String leId, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsDestPortServicesTrafficLatest(customerId, leId, leAssetId);
    }

    public PSTraffic getPSAssetDetailsDestPortServicesTrafficForTimeStamp(long customerId, String leId, String leAssetId, Long timestamp) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsDestPortServicesTrafficForTimeStamp(customerId, leId, leAssetId, timestamp);
    }

}
