package com.qualys.itam.psapi.service.activate.unmanaged.assets.impl;

import com.datastax.driver.core.BatchStatement;
import com.datastax.driver.core.ResultSet;
import com.datastax.driver.core.Session;
import com.datastax.driver.mapping.Mapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.MoreExecutors;
import com.qualys.itam.ps.common.cache.config.ApplicationContextProvider;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetActivationResponse;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetIPActivationMapping;
import com.qualys.itam.ps.common.schema.datastax.udts.AddressTuple;
import com.qualys.itam.ps.common.schema.datastax.udts.AssetMigrate;
import com.qualys.itam.ps.common.schema.datastax.udts.PSInterface;
import com.qualys.itam.ps.common.schema.es.AssetDocument;
import com.qualys.itam.psapi.callback.QKafkaProducerCallback;
import com.qualys.itam.ps.datastore.provider.PSCustomerIndexProvider;
import com.qualys.itam.ps.exception.ITAMDatabaseException;
import com.qualys.itam.psapi.config.ActivateAssetConfig;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.error.ITAMApiServiceErrorCode;
import com.qualys.itam.psapi.exception.ITAMCassandraException;
import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.model.RecentAddress;
import com.qualys.itam.psapi.repository.PSAssetDetailsRepository;
import com.qualys.itam.psapi.response.activate.unmanaged.assets.AssetActivationDetails;
import com.qualys.itam.psapi.response.activate.unmanaged.assets.AssetGroup;
import com.qualys.itam.psapi.response.activate.unmanaged.assets.AssetIPWrapper;
import com.qualys.itam.psapi.response.activate.unmanaged.assets.AssetInfo;
import com.qualys.itam.psapi.response.activate.unmanaged.assets.Network;
import com.qualys.itam.psapi.response.activate.unmanaged.assets.SubscriptionInfo;
import com.qualys.itam.psapi.response.agms.AddIPResponse;
import com.qualys.itam.psapi.response.agms.AssetGroupResponse;
import com.qualys.itam.psapi.response.agms.ModuleIPCountResponse;
import com.qualys.itam.psapi.response.agms.NetworkResponse;
import com.qualys.itam.psapi.service.KafkaMessagePublishingService;
import com.qualys.itam.psapi.service.activate.unmanaged.assets.AssetActivationService;
import com.qualys.itam.psapi.service.agms.AGMSHelperService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.ExecutionException;

import static com.qualys.itam.psapi.error.ITAMApiServiceErrorCode.FAILED_TO_EXECUTE_AGMS_IP_COUNT_API;
import static com.qualys.itam.psapi.error.ITAMApiServiceErrorCode.NO_NETWORK_ASSIGNED;

@Service
@Slf4j
public class AssetActivationServiceImpl implements AssetActivationService {

    AGMSHelperService agmsHelperService;
    PSAssetDetailsRepository assetDetailsRepository;
    Mapper<AssetActivationResponse> assetActivationResponseMapper;
    Mapper<AssetIPActivationMapping> assetIPActivationMappingMapper;
    Session session;
    PSCustomerIndexProvider customerIndexProvider;
    ElasticSearchConfig esConfig;
    ObjectMapper objectMapper;

    @Autowired
    private KafkaMessagePublishingService kafkaMessagePublishingService;

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;


    public AssetActivationServiceImpl(@Autowired AGMSHelperService agmsHelperService,
                                      @Autowired PSAssetDetailsRepository assetDetailsRepository,
                                      @Autowired Mapper<AssetActivationResponse> assetActivationResponseMapper,
                                      @Autowired Mapper<AssetIPActivationMapping> assetIPActivationMappingMapper,
                                      @Autowired Session session,
                                      @Autowired PSCustomerIndexProvider customerIndexProvider,
                                      @Autowired ElasticSearchConfig esConfig,
                                      @Autowired @Qualifier("ObjectMapperNonNull") ObjectMapper objectMapper) {
        this.agmsHelperService = agmsHelperService;
        this.assetDetailsRepository = assetDetailsRepository;
        this.assetActivationResponseMapper = assetActivationResponseMapper;
        this.assetIPActivationMappingMapper = assetIPActivationMappingMapper;
        this.session = session;
        this.customerIndexProvider = customerIndexProvider;
        this.esConfig = esConfig;
        this.objectMapper = objectMapper;
    }

    @Override
    public AssetActivationDetails getAssetActivationDetails(String customerUUID, List<String> assetUUIDs,
                                                            Long subscriptionId, Long userId,
                                                            String userRole, List<String> assignedModules) {
        AssetActivationDetails assetActivationDetails = new AssetActivationDetails();
        assetActivationDetails.setNetworks(this.getNetworksForUsers(subscriptionId, userId));
        if (CollectionUtils.isEmpty(assetActivationDetails.getNetworks()))
            throw new ServiceException(NO_NETWORK_ASSIGNED, "", subscriptionId, userId);
        Set<Network> discoveredNetworks = this.populateAddressTobeActivated(assetActivationDetails,
                customerUUID, assetUUIDs);
        //figure out the default network
        Network defaultNetwork = this.getDefaultNetworkForAssets(discoveredNetworks,
                assetActivationDetails.getNetworks());
        assetActivationDetails.setDefaultNetwork(defaultNetwork);
        if (!ActivateAssetConfig.MANAGER_ROLE.equalsIgnoreCase(userRole))
            assetActivationDetails.setAssetGroups(this.getAssignedAssetGroups(subscriptionId, userId, userRole,
                    defaultNetwork.getId()));

        this.populateModuleWiseIPCount(assetActivationDetails, subscriptionId,
                userId, assignedModules);
        //assetActivationDetails.setAvailableActivationModules(AssetActivationDetails.getACTIVATION_MODULES());
        assetActivationDetails.setAvailableTrackingMethods(ActivateAssetConfig.TRACKING_METHODS.getValues());
        if (assetUUIDs != null && assetUUIDs.size() > 1)
            assetActivationDetails.setDefaultTrackingMethod(ActivateAssetConfig.TRACKING_METHODS.IP.toString());
        else
            assetActivationDetails.setDefaultTrackingMethod(this.getDefaultTrackingMethodForAsset
                    (assetActivationDetails.getAssetDetails().get(0)));
        return assetActivationDetails;
    }

    @Override
    public Set<Network> getNetworksForUsers(Long subscriptionId, Long userId) {
        NetworkResponse networkResponse = agmsHelperService.getNetworksForUsers(subscriptionId, userId);
        Set<Network> networks = new HashSet<>();
        if (networkResponse != null) {
            if (!CollectionUtils.isEmpty(networkResponse.getItems())) {
                for (NetworkResponse.Network n : networkResponse.getItems()) {
                    Network network = new Network();
                    network.setId(n.getNetworkId());
                    network.setName(n.getName());
                    network.setAssigned(true);
                    networks.add(network);
                }
            }
        }
        return networks;
    }

    @Override
    public List<AssetGroup> getAssignedAssetGroups(Long subscriptionId, Long userId,
                                                   String userRole, Long networkId) {
        List<AssetGroupResponse> assetGroupResponse = agmsHelperService.getAssignedAssetGroups(subscriptionId, userId, networkId);
        List<AssetGroup> assetGroups = new ArrayList<>();
        if (!CollectionUtils.isEmpty(assetGroupResponse)) {
            for (AssetGroupResponse groupResponse : assetGroupResponse) {
                AssetGroup assetGroup = new AssetGroup();
                assetGroup.setId(groupResponse.getAssetGroupId());
                assetGroup.setName(groupResponse.getName());
                assetGroups.add(assetGroup);
            }
        }

        return assetGroups;
    }

    @Override
    public AssetDetails getAssetSpecificDetailsForActivation(String customerUUID, String assetUUID) throws ITAMCassandraException {
        AssetDetails assetDetails;
        try {
            assetDetails = assetDetailsRepository.getAssetScannerDetails(customerUUID, assetUUID);
        } catch (ITAMDatabaseException e) {
            log.error("Error while querying db for asset activation details customeruuid:" +
                    "[{}], assetuuid:[{}], Error Message: [{}]", customerUUID, assetUUID, e.getMessage(), e);
            throw e;
        }
        return assetDetails;
    }

    @Override
    public List<ModuleIPCountResponse.Response> getIPCountForModule(Long subscriptionId, Long userId, Set<String> modules) {
        try {
            return agmsHelperService.getAssetIPCount(subscriptionId, userId, modules).get();
        } catch (InterruptedException e) {
            log.error("Error while calling AGMS IP Count API for subscriptionId:[{}],userId:[{}], module:[{}], Error Message: [{}]",
                    subscriptionId, userId, modules, e.getMessage(), e);
            throw new ServiceException(FAILED_TO_EXECUTE_AGMS_IP_COUNT_API,
                    "Error while calling asset group api for subscriptionId:{}, userId:{}: {}",
                    subscriptionId, userId, e.getMessage());
        } catch (ExecutionException e) {
            log.error("Error while calling AGMS IP Count API for subscriptionId:[{}],userId:[{}], module:[{}], Error Message: [{}]",
                    subscriptionId, userId, modules, e.getMessage(), e);
            throw new ServiceException(FAILED_TO_EXECUTE_AGMS_IP_COUNT_API,
                    "Error while calling asset group api for subscriptionId:{}, userId:{}: {}",
                    subscriptionId, userId, e.getMessage());
        }
    }

    @Override
    public AddIPResponse addIPsToModules(String customerUUID, List<AssetIPWrapper> assetDetailsList, Long subscriptionId,
                                         Long userId, String userRole, Long networkId, Long assetGroupId,
                                         List<String> modules, List<String> trackingMethods) {
        AddIPResponse response;
        List<String> agmsModules = new ArrayList<>();
        Set<String> searchTokenModules = new HashSet<>();
        for (String module : modules) {
            agmsModules.add(ActivateAssetConfig.MODULE_NAME_MAPPING_ADD_IP_API.get(module));
        }
        for (String module : modules) {
            searchTokenModules.add(ActivateAssetConfig.REVERSE_MODULE_NAME_MAPPING.getOrDefault(module, module));
        }
        StringBuilder ips = new StringBuilder();
        int ipCount = 0;
        for (AssetIPWrapper assetInfo : assetDetailsList) {
            for (String ip : assetInfo.getIps()) {
                if (StringUtils.hasLength(ip)) {
                    if (ipCount > 0) ips.append(",");
                    ++ipCount;
                    ips.append(ip);
                }
            }
        }

        try {
            response = agmsHelperService.addIp(subscriptionId, userId, userRole, networkId, assetGroupId, ips.toString(),
                    agmsModules, trackingMethods);
        } catch (ServiceException e) {
            throw e;
        }
        for (AssetIPWrapper assetInfo : assetDetailsList) {
            //Save response in DB
            this.saveActivationResponse(customerUUID, assetInfo.getAssetUUID(), response);

            this.saveAssetIPActivationMapping(customerUUID, assetInfo.getAssetUUID(), assetInfo.getIps());
            //store modules which can satisfy token as is. Either module or internal module.
            this.updateAssetActivationDetails(customerUUID, assetInfo.getAssetUUID(), searchTokenModules, assetInfo.getIps());
        }
        return response;
    }

    public void populateModuleWiseIPCount(AssetActivationDetails assetActivationDetails,
                                          Long subscriptionId, Long userId, List<String> assignedModules) {
        Set<String> modules = new HashSet<>();
        if (!CollectionUtils.isEmpty(assignedModules)) {
            assignedModules.forEach(assignedModule -> {
                modules.add(ActivateAssetConfig.MODULE_NAME_MAPPING_IP_COUNT_INFO_API.get(assignedModule));
            });
        }
        List<SubscriptionInfo> subscriptionInfos = new ArrayList<>();
        if (!CollectionUtils.isEmpty(modules)) {
            List<ModuleIPCountResponse.Response> responseList = this.getIPCountForModule(subscriptionId, userId,
                    modules);
            if (!CollectionUtils.isEmpty(responseList)) {
                for (ModuleIPCountResponse.Response response : responseList) {
                    SubscriptionInfo subscriptionInfo = new SubscriptionInfo();
                    subscriptionInfo.setModule(ActivateAssetConfig.REVERSE_MODULE_NAME_MAPPING.getOrDefault(response.getModuleName(), response.getModuleName()));
                    subscriptionInfo.setTotalIpsPurchased(response.getTotalIpCount());
                    subscriptionInfo.setIpsInSubscription(response.getIpsInUse());
                    subscriptionInfos.add(subscriptionInfo);
                }
            }

        }
        assetActivationDetails.setModulesIpCount(subscriptionInfos);
    }

    public Set<Network> populateAddressTobeActivated(AssetActivationDetails assetActivationDetails,
                                                     String customerUUID, List<String> assetUUIDs) {
        Set<Network> networks = new HashSet();
        AssetDetails assetDetails;
        for (String assetUUID : assetUUIDs) {
            AssetInfo assetInfo = new AssetInfo();
            assetInfo.setAssetUUID(assetUUID);
            try {
                assetDetails = this.getAssetSpecificDetailsForActivation(customerUUID, assetUUID);
            } catch (ITAMDatabaseException e) {
                log.error("Database exception while querying db for fetching asset specific details for activation of" +
                                "asset customeruuid:[{}],assetuuid:[{}], Error Message: [{}]",
                        customerUUID, assetUUID, e.getMessage(), e);
                throw new ServiceException(ITAMApiServiceErrorCode.FAILED_TO_QUERY_DB_FOR_ACTIVATION);
            }
            if (assetDetails == null) {
                log.error("Fatal, asset details not found for activation " +
                        "of asset customeruuid:[{}],assetuuid:[{}] | No Stack Trace", customerUUID, assetUUID);
                throw new ServiceException(ITAMApiServiceErrorCode.ASSET_NOT_FOUND);
            }
            String defaultScannerName = null;
            String defaultScannerLocation = null;
            Map<String, AssetMigrate> sensorMap = new HashMap<>();//sensor by mac address or ip
            for (AssetMigrate sensor : assetDetails.getAssetMigrateHistory()) {
                if (sensor != null && (sensor.getMacAddress() != null || sensor.getAddress() != null)) {
                    defaultScannerName = sensor.getScannerName();
                    defaultScannerLocation = sensor.getLocation();
                    sensorMap.put(sensor.getMacAddress() == null ? (sensor.getAddress().getAddress()) :
                            sensor.getMacAddress(), sensor);
                }
            }

            SortedMap<RecentAddress, RecentAddress> recentIps = new TreeMap();
            if (!CollectionUtils.isEmpty(assetDetails.getInterfaces())) {
                for (PSInterface psInterface : assetDetails.getInterfaces()) {
                    if (psInterface.getAddress() != null && !CollectionUtils.isEmpty(psInterface.getAddress())) {
                        this.populateNetworkAddresses(psInterface.getCurrentAddressIpV4(), recentIps,
                                defaultScannerName, defaultScannerLocation, sensorMap, psInterface.getMacAddress(),
                                networks);
                        this.populateNetworkAddresses(psInterface.getCurrentAddressIpV6(), recentIps,
                                defaultScannerName, defaultScannerLocation, sensorMap, psInterface.getMacAddress(), networks);
                        if (psInterface.getPreviousAddresses() != null &&
                                !CollectionUtils.isEmpty(psInterface.getPreviousAddresses())) {
                            for (Map.Entry<String, AddressTuple> addressTupleEntry :
                                    psInterface.getPreviousAddresses().entrySet()) {
                                if (addressTupleEntry != null &&
                                        StringUtils.hasLength(addressTupleEntry.getValue().getAddress()) &&
                                        (addressTupleEntry.getValue().getIsReleased() == null ||
                                                !addressTupleEntry.getValue().getIsReleased())) {
                                    this.populateNetworkAddresses(addressTupleEntry.getValue(), recentIps,
                                            defaultScannerName, defaultScannerLocation, sensorMap, psInterface.getMacAddress(), networks);
                                }
                            }
                        }
                    }
                }
            }
            if (!CollectionUtils.isEmpty(recentIps)) {
                assetInfo.setActiveIps((new ArrayList(recentIps.values())));
                assetInfo.setMostRecentIp(assetInfo.getActiveIps().get(0));//fist ip is most recent
            }
            if (assetDetails.getAsset() != null && StringUtils.hasLength(assetDetails.getAsset().getName()))
                assetInfo.setIsHostNamePresent(true);
            else
                assetInfo.setIsHostNamePresent(false);
            assetActivationDetails.getAssetDetails().add(assetInfo);
        }
        return networks;
    }

    public void saveActivationResponse(String customerUUID, String assetUUID, AddIPResponse response) {
        AssetActivationResponse assetActivationResponse = new AssetActivationResponse();
        assetActivationResponse.setCustomerUUID(customerUUID);
        assetActivationResponse.setAssetUUID(assetUUID);
        assetActivationResponse.setSubscriptionId(response.getSubscriptionId());
        assetActivationResponse.setUserId(response.getUserId());
        assetActivationResponse.setJobId(response.getJobId());
        assetActivationResponse.setCreatedDate(System.currentTimeMillis());
        try {
            assetActivationResponseMapper.save(assetActivationResponse);
        } catch (Exception e) {
            log.error("Error while saving activation response in db for customeruuid:[{}],assetuuid:[{}], Error Message:[{}]",
                    customerUUID, assetUUID, e.getMessage(), e);
        }
    }

    public void saveAssetIPActivationMapping(String customerUUID, String assetUUID, List<String> activatedIps) {

        for (String activatedIp : activatedIps) {
            AssetIPActivationMapping assetIPActivationMapping = new AssetIPActivationMapping();
            assetIPActivationMapping.setCustomerUUID(customerUUID);
            assetIPActivationMapping.setIP(activatedIp);
            assetIPActivationMapping.setAssetUUID(assetUUID);
            assetIPActivationMapping.setCreatedDate(System.currentTimeMillis());
            try {
                assetIPActivationMappingMapper.save(assetIPActivationMapping);
            } catch (Exception e) {
                log.error("Error while saving asset ip activation mapping in db for customeruuid:[{}],assetuuid:[{}], Error Message:[{}]",
                        customerUUID, assetUUID, e.getMessage(), e);
            }
        }
    }

    public void updateAssetActivationDetails(String customerUUID, String assetUUID, Set<String> activatedForModules, List<String> activatedIps) {

        try {
            Set<String> activatedIpsTmp = new HashSet<>(activatedIps);
            AssetDetails assetDetails = assetDetailsRepository.getAssetActivationDetails(customerUUID, assetUUID);
            if (assetDetails != null) {
                if (!CollectionUtils.isEmpty(assetDetails.getActivatedIps())) {
                    activatedIpsTmp.addAll(assetDetails.getActivatedIps());
                }
                if (!CollectionUtils.isEmpty(assetDetails.getActivatedForModules())) {
                    activatedForModules.addAll(assetDetails.getActivatedForModules());
                }
            }
            BatchStatement batchStatement = new BatchStatement();
            batchStatement.add(assetDetailsRepository.preparedStatementMap.get(PSAssetDetailsRepository.Queries.UPDATE_ACTIVATED_MODULES)
                    .bind().setString(assetDetailsRepository.partitionKeys[0], customerUUID)
                    .setString(assetDetailsRepository.partitionKeys[1], assetUUID)
                    .setSet("activatedformodules", activatedForModules));

            batchStatement.add(assetDetailsRepository.preparedStatementMap.get(PSAssetDetailsRepository.Queries.UPDATE_ACTIVATED_IPS)
                    .bind().setString(assetDetailsRepository.partitionKeys[0], customerUUID)
                    .setString(assetDetailsRepository.partitionKeys[1], assetUUID)
                    .setSet("activatedips", activatedIpsTmp));

            Futures.addCallback(session.executeAsync(batchStatement), new FutureCallback<ResultSet>() {
                @Override
                public void onSuccess(@Nullable ResultSet result) {
                    log.debug("Successfully updated activation asset details in db for customerUuid:[{}],assetUuid:[{}]", customerUUID, assetUUID);
                }

                @Override
                public void onFailure(Throwable t) {
                    log.error("Error while updating activation asset details in db for customeruuid:[{}],assetuuid:[{}], Error Message: [{}]",
                            customerUUID, assetUUID, t.getMessage(), t);
                }
            }, MoreExecutors.directExecutor());
        } catch (Exception e) {
            log.error("Error while updating activation asset details in db for customeruuid:[{}],assetuuid:[{}], Error Message: [{}]",
                    customerUUID, assetUUID, e.getMessage(), e);
        }
        this.publishAssetUpdatesToIndexing(customerUUID, assetUUID, activatedForModules);
    }

    public void publishAssetUpdatesToIndexing(String customerUUID, String assetUUID, Set<String> activatedForModules) {
        QKafkaProducerCallback callback = new QKafkaProducerCallback(monitoringConfig.getDroppedMessagesIndexingTopic());
        AssetDocument assetDocument = new AssetDocument();
        assetDocument.setCustomerUUID(customerUUID);
        assetDocument.setAssetUUID(assetUUID);
        kafkaMessagePublishingService.publishUpdateEvent(customerIndexProvider.getCustomerIndexName(customerUUID), assetDocument, assetUUID, callback);
    }

    public String getDefaultTrackingMethodForAsset(AssetInfo assetInfo) {
        if (assetInfo.getIsHostNamePresent() != null && assetInfo.getIsHostNamePresent())
            return ActivateAssetConfig.TRACKING_METHODS.DNS.toString();
        return ActivateAssetConfig.TRACKING_METHODS.IP.toString();
    }

    public Network getDefaultNetworkForAssets(Set<Network> discoveredNetworks, Set<Network> assignedNetworks) {
        Network defaultNetwork = null;
        if (!CollectionUtils.isEmpty(discoveredNetworks)) {
            for (Network network : discoveredNetworks) {
                boolean isAAssignedNetwork = !assignedNetworks.add(network);
                if (isAAssignedNetwork)
                    defaultNetwork = network;
            }
        }
        return defaultNetwork == null ? (new ArrayList<Network>(assignedNetworks).get(0)) : defaultNetwork;
    }

    public void populateNetworkAddresses(AddressTuple addressTuple,
                                         SortedMap<RecentAddress, RecentAddress> recentIps,
                                         String defaultScannerName, String defaultScannerLocation,
                                         Map<String, AssetMigrate> sensorMap, String macAddress,
                                         Set<Network> networks) {
        if (addressTuple != null &&
                StringUtils.hasLength(addressTuple.getAddress())) {
            RecentAddress recentAddress = new RecentAddress();
            recentAddress.setAddress(addressTuple.getAddress());
            recentAddress.setLastseen(addressTuple.getLastSeen());
            AssetMigrate sensorInfo = sensorMap.get(macAddress == null ?
                    addressTuple.getAddress() : macAddress);
            recentAddress.setSensorName(sensorInfo != null ? sensorInfo.getScannerName() : defaultScannerName);
            recentAddress.setSensorLocation(sensorInfo != null ? sensorInfo.getLocation() : defaultScannerLocation);
            recentIps.put(recentAddress, recentAddress);
            if (addressTuple.getNetworkId() != null) {
                Network discoveredNetwork = new Network();
                discoveredNetwork.setAssigned(false);
                discoveredNetwork.setId(addressTuple.getNetworkId());
                discoveredNetwork.setName(addressTuple.getNetworkName());
                networks.add(discoveredNetwork);
            }

        }
    }
}
