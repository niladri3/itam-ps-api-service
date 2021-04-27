package com.qualys.itam.psapi.service.activate.unmanaged.assets.impl;

import com.datastax.driver.core.BatchStatement;
import com.datastax.driver.core.Session;
import com.datastax.driver.mapping.Mapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.MoreExecutors;
import com.qualys.itam.datastore.cassandra.callback.CassandraFutureCallback;
import com.qualys.itam.kafka.producer.callback.ITAMKafkaProducerCallback;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetActivationResponse;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetIPActivationMapping;
import com.qualys.itam.ps.common.schema.datastax.udts.AssetMigrate;
import com.qualys.itam.ps.common.schema.es.AssetDocument;
import com.qualys.itam.ps.datastore.config.PSElasticSearchIndexingServiceClient;
import com.qualys.itam.ps.datastore.provider.PSCustomerIndexProvider;
import com.qualys.itam.psapi.config.ActivateAssetConfig;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.exception.ITAMDatabaseException;
import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.model.RecentAddress;
import com.qualys.itam.psapi.repository.PSAssetDetailsRepository;
import com.qualys.itam.psapi.response.activate.unmanaged.assets.AssetActivationDetails;
import com.qualys.itam.psapi.response.activate.unmanaged.assets.AssetGroup;
import com.qualys.itam.psapi.response.activate.unmanaged.assets.Network;
import com.qualys.itam.psapi.response.agms.AddIPResponse;
import com.qualys.itam.psapi.response.agms.AssetGroupResponse;
import com.qualys.itam.psapi.response.agms.ModuleIPCountResponse;
import com.qualys.itam.psapi.response.agms.NetworkResponse;
import com.qualys.itam.psapi.service.activate.unmanaged.assets.AssetActivationService;
import com.qualys.itam.psapi.service.agms.AGMSHelperService;
import com.qualys.itam.psapi.util.ITAMApiServiceErrorCode;
import com.qualys.itam.service.config.ApplicationContextProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.concurrent.ExecutionException;

import static com.datastax.driver.core.querybuilder.QueryBuilder.bindMarker;
import static com.datastax.driver.core.querybuilder.QueryBuilder.set;
import static com.qualys.itam.psapi.util.ITAMApiServiceErrorCode.FAILED_TO_EXECUTE_AGMS_IP_COUNT_API;

@Service
@Slf4j
public class AssetActivationServiceImpl implements AssetActivationService {

    AGMSHelperService agmsHelperService;
    PSAssetDetailsRepository assetDetailsRepository;
    Mapper<AssetActivationResponse> assetActivationResponseMapper;
    Mapper<AssetIPActivationMapping> assetIPActivationMappingMapper;
    Session session;
    PSElasticSearchIndexingServiceClient indexingClient;
    PSCustomerIndexProvider customerIndexProvider;
    ElasticSearchConfig esConfig;
    ObjectMapper objectMapper;


    public AssetActivationServiceImpl(@Autowired AGMSHelperService agmsHelperService,
                                      @Autowired PSAssetDetailsRepository assetDetailsRepository,
                                      @Autowired Mapper<AssetActivationResponse> assetActivationResponseMapper,
                                      @Autowired Mapper<AssetIPActivationMapping> assetIPActivationMappingMapper,
                                      @Autowired Session session,
                                      @Autowired PSElasticSearchIndexingServiceClient indexingClient,
                                      @Autowired PSCustomerIndexProvider customerIndexProvider,
                                      @Autowired ElasticSearchConfig esConfig,
                                      @Autowired @Qualifier("ObjectMapperNonNull") ObjectMapper objectMapper){
        this.agmsHelperService=agmsHelperService;
        this.assetDetailsRepository=assetDetailsRepository;
        this.assetActivationResponseMapper=assetActivationResponseMapper;
        this.assetIPActivationMappingMapper=assetIPActivationMappingMapper;
        this.session=session;
        this.indexingClient=indexingClient;
        this.customerIndexProvider=customerIndexProvider;
        this.esConfig=esConfig;
        this.objectMapper=objectMapper;
    }
    @Override
    public AssetActivationDetails getAssetActivationDetails(String customerUUID, String assetUUID,
                                      int subscriptionId, int userId,
                                      String userRole, List<String> assignedModules) {
       AssetActivationDetails assetActivationDetails=new AssetActivationDetails();
       assetActivationDetails.setNetworks(this.getNetworksForUsers(subscriptionId,userId));
        this.populateAddressTobeActivated(assetActivationDetails,customerUUID,assetUUID);
       //TODO: change this, set default network reported with asset.
       Network defaultNetwork=assetActivationDetails.getNetworks().get(0);
       assetActivationDetails.setDefaultNetwork(defaultNetwork);
       if(!ActivateAssetConfig.MANAGER_ROLE.equalsIgnoreCase(userRole))
           assetActivationDetails.setAssetGroup(this.getAssignedAssetGroups(subscriptionId,userId,userRole,
               defaultNetwork.getId()));

       this.populateModuleWiseIPCount(assetActivationDetails,subscriptionId,
               userId,assignedModules);
       //assetActivationDetails.setAvailableActivationModules(AssetActivationDetails.getACTIVATION_MODULES());
       assetActivationDetails.setAvailableTrackingMethods(AssetActivationDetails.TRACKING_METHODS);
       assetActivationDetails.setDefaultTrackingMethod(assetActivationDetails.getAvailableTrackingMethods().get(0));
       return assetActivationDetails;
    }
    @Override
    public List<Network> getNetworksForUsers(int subscriptionId, int userId) {
        NetworkResponse networkResponse=agmsHelperService.getNetworksForUsers(subscriptionId,userId);
        List<Network> networks=new ArrayList<>();
        if(networkResponse!=null){
            if(!CollectionUtils.isEmpty(networkResponse.getItems())){
               for(NetworkResponse.Network n:networkResponse.getItems()){
                   Network network=new Network();
                   network.setId(n.getNetworkId());
                   network.setName(n.getName());
                   networks.add(network);
               }
            }
        }
        return networks;
    }

    @Override
    public List<AssetGroup> getAssignedAssetGroups(int subscriptionId, int userId,
                                                   String userRole,int networkId) {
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
    public AssetDetails getAssetSpecificDetailsForActivation(String customerUUID, String assetUUID)
            throws ITAMDatabaseException{
        AssetDetails assetDetails;
        try {
            assetDetails=assetDetailsRepository.getAssetScannerDetails(customerUUID,assetUUID);
        } catch (ITAMDatabaseException e) {
            log.error("Error while querying db for asset activation details customeruuid:" +
                    "[{}], assetuuid:[{}]",customerUUID,assetUUID,e);
           throw e;
        }
        return assetDetails;
    }

    @Override
    public List<ModuleIPCountResponse.Response> getIPCountForModule(int subscriptionId, int userId, Set<String> modules) {
        try {
            return agmsHelperService.getAssetIPCount(subscriptionId,userId,modules).get();
        } catch (InterruptedException e) {
            log.error("Error while calling AGMS IP Count API for subscriptionId:[{}],userId:[{}], module:[{}]",
                    subscriptionId,userId,modules,e);
            throw new ServiceException(FAILED_TO_EXECUTE_AGMS_IP_COUNT_API,
                    "Error while calling asset group api for subscriptionId:{}, userId:{}: {}",
                    subscriptionId,userId,e.getMessage());
        } catch (ExecutionException e) {
            log.error("Error while calling AGMS IP Count API for subscriptionId:[{}],userId:[{}], module:[{}]",
                    subscriptionId,userId,modules,e);
            throw new ServiceException(FAILED_TO_EXECUTE_AGMS_IP_COUNT_API,
                    "Error while calling asset group api for subscriptionId:{}, userId:{}: {}",
                    subscriptionId,userId,e.getMessage());
        }
    }

    @Override
    public AddIPResponse addIPsToModules(String customerUUID, String assetUUID, int subscriptionId,
                                          int userId,String userRole, int networkId, int assetGroupId,
                                          String ips, List<String> modules, List<String> trackingMethods) {
        AddIPResponse response;
        List<String> internalModules=new ArrayList<>();
        for(String module: modules){
            internalModules.add(ActivateAssetConfig.MODULE_NAME_MAPPING.get(module));
        }
        try {
            response  = agmsHelperService.addIp(subscriptionId, userId,userRole,networkId, assetGroupId, ips,
                    internalModules, trackingMethods);
        }catch (ServiceException e){
            throw e;
        }
        //Save response in DB
        this.saveActivationResponse(customerUUID,assetUUID,response);

        //TODO: range of IPs would not work here for e.g 10.1.1.0-10.1.1-10 , this first needs to be
        //TODO: expanded and need to store the 10 IPs separately?
        List<String> activatedIps=Arrays.asList(ips.split(",").clone());

        this.saveAssetIPActivationMapping(customerUUID,assetUUID, activatedIps);
        //store modules which are can satisfy token as is. Either module or internal module.
        this.updateAssetActivationDetails(customerUUID,assetUUID,modules,activatedIps);

        return response;
    }

    public void populateModuleWiseIPCount(AssetActivationDetails assetActivationDetails,
                                          int subscriptionId, int userId, List<String> assignedModules){
        Map<String,Integer> modulesIpCount=new HashMap<>();
        Set<String> modules=new HashSet<>();
        if(!CollectionUtils.isEmpty(assignedModules)){
            assignedModules.forEach(assignedModule ->{
                modules.add(ActivateAssetConfig.MODULE_NAME_MAPPING.get(assignedModule));
            });
        }
        if(!CollectionUtils.isEmpty(modules)){
            List<ModuleIPCountResponse.Response> responseList= this.getIPCountForModule(subscriptionId,userId,
                    modules);
            if(!CollectionUtils.isEmpty(responseList)){
                for (ModuleIPCountResponse.Response response : responseList) {
                    modulesIpCount.put(ActivateAssetConfig.REVERSE_MODULE_NAME_MAPPING.get(response.getModuleName()),
                            response.getRemainingIPCount());
                }

            }

        }
        assetActivationDetails.setModulesIpCount(modulesIpCount);
    }
    public void populateAddressTobeActivated(AssetActivationDetails assetActivationDetails,
                                             String customerUUID, String assetUUID){
        //TODO: read network info too
        AssetDetails assetDetails;
        try {
            assetDetails=this.getAssetSpecificDetailsForActivation(customerUUID,assetUUID);
        } catch (ITAMDatabaseException e) {
            throw new ServiceException(ITAMApiServiceErrorCode.FAILED_TO_QUERY_DB_FOR_ACTIVATION,
                    "Database exception while querying db for fetching asset specific details for activation " +
                            "of asset customeruuid:[{}],assetuuid:[{}]",customerUUID,assetUUID);
        }
        if(assetDetails==null){
            log.error("Fatal, asset details not found for activation " +
                    "of asset customeruuid:[{}],assetuuid:[{}]",customerUUID,assetUUID);
            throw new ServiceException(ITAMApiServiceErrorCode.FAILED_TO_QUERY_DB_FOR_ACTIVATION,"Fatal, asset details not found for activation " +
                    "of asset customeruuid:[{}],assetuuid:[{}]",customerUUID,assetUUID);
        }
        SortedMap<RecentAddress,RecentAddress> recentIps=new TreeMap();
        if(!CollectionUtils.isEmpty(assetDetails.getAssetMigrateHistory())){
            //TODO: should we fitler IPv6, since not supported by ML Scanner
            for (AssetMigrate sensor : assetDetails.getAssetMigrateHistory()) {
                if(sensor.getAddress()!=null && StringUtils.hasLength(sensor.getAddress().getAddress())) {
                    RecentAddress recentAddress=new RecentAddress();
                    recentAddress.setAddress(sensor.getAddress().getAddress());
                    recentAddress.setLastseen(sensor.getAddress().getLastSeen());
                    recentAddress.setSensorName(sensor.getScannerName());
                    recentAddress.setSensorLocation(sensor.getLocation());
                    recentIps.put(recentAddress, recentAddress);
                }
            }
        }
        if(!CollectionUtils.isEmpty(recentIps)){
            assetActivationDetails.setActiveIps((new ArrayList(recentIps.values())));
            assetActivationDetails.setMostRecentIp(assetActivationDetails.getActiveIps().get(0));
        }
    }
    public void saveActivationResponse(String customerUUID,String assetUUID,AddIPResponse response){
        AssetActivationResponse assetActivationResponse=new AssetActivationResponse();
        assetActivationResponse.setCustomerUUID(customerUUID);
        assetActivationResponse.setAssetUUID(assetUUID);
        assetActivationResponse.setSubscriptionId(response.getSubscriptionId());
        assetActivationResponse.setUserId(response.getUserId());
        assetActivationResponse.setJobId(response.getJobId());
        assetActivationResponse.setCreatedDate(System.currentTimeMillis());
        try {
            assetActivationResponseMapper.save(assetActivationResponse);
        }catch (Exception e){
            log.error("Error while saving activation response in db for customeruuid:[{}],assetuuid:[{}]",
                    customerUUID,assetUUID,e);
        }
    }
    public void saveAssetIPActivationMapping(String customerUUID,String assetUUID,List<String> activatedIps){

        for (String activatedIp : activatedIps) {
            AssetIPActivationMapping assetIPActivationMapping=new AssetIPActivationMapping();
            assetIPActivationMapping.setCustomerUUID(customerUUID);
            assetIPActivationMapping.setIP(activatedIp);
            assetIPActivationMapping.setAssetUUID(assetUUID);
            assetIPActivationMapping.setCreatedDate(System.currentTimeMillis());
            try {
                assetIPActivationMappingMapper.save(assetIPActivationMapping);
            }catch (Exception e){
                log.error("Error while saving asset ip activation mapping in db for customeruuid:[{}],assetuuid:[{}]",
                        customerUUID,assetUUID,e);
            }
        }
    }
    public void updateAssetActivationDetails(String customerUUID,String assetUUID,List<String> activatedForModules,List<String> activatedIps){

        try {
             Set<String> activatedForModulesTmp= new HashSet(activatedForModules);
            Set<String> activatedIpsTmp=new HashSet<>(activatedIps);
            AssetDetails assetDetails=assetDetailsRepository.getAssetActivationDetails(customerUUID,assetUUID);
            if(assetDetails!=null){
                if(!CollectionUtils.isEmpty(assetDetails.getActivatedIps())){
                    activatedIpsTmp.addAll(assetDetails.getActivatedIps());
                }
                if(!CollectionUtils.isEmpty(assetDetails.getActivatedForModules())){
                    activatedForModulesTmp.addAll(assetDetails.getActivatedForModules());
                }
            }
            BatchStatement batchStatement = new BatchStatement();
            batchStatement.add(assetDetailsRepository.preparedStatementMap.get(PSAssetDetailsRepository.Queries.UPDATE_ACTIVATED_MODULES)
                    .bind().setString(assetDetailsRepository.partitionKeys[0], customerUUID)
                    .setString(assetDetailsRepository.partitionKeys[1], assetUUID)
                    .setSet("activatedformodules", activatedForModulesTmp));
            batchStatement.add(assetDetailsRepository.preparedStatementMap.get(PSAssetDetailsRepository.Queries.UPDATE_ACTIVATED_IPS)
                    .bind().setString(assetDetailsRepository.partitionKeys[0], customerUUID)
                    .setString(assetDetailsRepository.partitionKeys[1], assetUUID)
                    .setSet("activatedips", activatedIpsTmp));
            Futures.addCallback(session.executeAsync(batchStatement), new CassandraFutureCallback("ASSET_ACTIVATION",
                    customerUUID, assetUUID), MoreExecutors.directExecutor());
        }catch (Exception e){
            log.error("Error while updating activation asset details in db for customeruuid:[{}],assetuuid:[{}]",
                customerUUID,assetUUID,e);
        }
        this.publishAssetUpdatesToIndexing(customerUUID,assetUUID,activatedForModules);
    }
    public void publishAssetUpdatesToIndexing(String customerUUID,String assetUUID,List<String> activatedForModules){
        ITAMKafkaProducerCallback callback= ApplicationContextProvider.getApplicationContext().getBean("ITAMKafkaProducerCallbackMeterIndexing",
                ITAMKafkaProducerCallback.class);
        AssetDocument assetDocument=new AssetDocument();
        assetDocument.setCustomerUUID(customerUUID);
        assetDocument.setAssetUUID(assetUUID);
        assetDocument.setActivatedForModules(new HashSet<>(activatedForModules));

        this.indexingClient.publishUpdateEvent(customerIndexProvider.getCustomerIndexName(customerUUID),
                indexingClient.getAssetDocumentType(),assetDocument,
                assetUUID,objectMapper,callback);
    }
}
