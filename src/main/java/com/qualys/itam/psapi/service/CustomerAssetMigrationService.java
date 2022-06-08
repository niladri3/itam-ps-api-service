package com.qualys.itam.psapi.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationConfig;
import com.qualys.itam.ps.common.pojo.ReconciledData;
import com.qualys.itam.ps.common.pojo.TagData;
import com.qualys.itam.ps.common.schema.datastax.enums.Level;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
import com.qualys.itam.ps.common.schema.datastax.udts.*;
import com.qualys.itam.ps.utils.ProtoUtility;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.cassandra.service.ITAMAssetCassandraService;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.kafka.PsAssetDataMigrationToGRCProcessor;
import com.qualys.itam.psapi.service.TaggingService.TaggingService;
import com.qualys.itam.service.config.ApplicationContextProvider;
import com.qualys.platform.schema.protobuf.proto.singleFeedSchema.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Service
@Slf4j
public class CustomerAssetMigrationService {

    public static final String BLANK_IP="0.0.0.0";

    @Autowired
    private ITAMAssetCassandraService itamAssetCassandraService;

    @Autowired
    private PsAssetDataMigrationToGRCProcessor psAssetmigrationProcessor;

    @Autowired
    private ElasticSearchConfig esConfig;

    public String initiateMigrationToGRC(String customerUUID, String assetUUID, AtomicInteger cassMissCount) throws ITAMCassandraException, JsonProcessingException {
   try {
       log.debug("fetching asset details from cassandra for customer [{}] and asset [{}]", customerUUID, assetUUID);
       AssetDetails assetDetails = fetchAssetDetails(customerUUID, assetUUID);
       if(assetDetails == null){
           cassMissCount.getAndIncrement();
       }else {
           filterOpenPorts(assetDetails);
           filterInterfaces(assetDetails);
           log.debug("Initiating unmanaged tag creation on portal side  for customer [{}] and asset [{}]", customerUUID, assetUUID);
           List<TagData> tagDataList = ApplicationContextProvider.getApplicationContext().getBean(TaggingService.class).tagAssetAndFetchDetails(customerUUID);
           log.debug("starting assetDetails into proto conversion for customer [{}] and asset [{}]", customerUUID, assetUUID);
           AssetChangeEventProto.AssetChangeEvent assetProto = this.convertToProto(assetDetails, tagDataList);
           log.debug("writing proto to kafka for customer  [{}] and asset [{}]", customerUUID, assetUUID);
           writeToTopicForMigration(assetUUID, assetProto);
       }
   }catch (Exception e){
       log.error("Error occurred while migrating the asset data to asset feed for customer [{}] and asset [{}] error is ", customerUUID,assetUUID, e);
       throw e;
    }

       return null;
    }

    /**
     * This is the method to pick only configured no of recent interfaces
     * @param assetDetails
     */

    private void filterInterfaces(AssetDetails assetDetails){

            if (assetDetails != null) {
                try {
                if (assetDetails.getInterfaces() != null && assetDetails.getInterfaces().size() > 0) {
                    Set<PSInterface> psInterfaceSet = assetDetails.getInterfaces().stream()
                            .sorted(Comparator.comparingLong(PSInterface::getTimestamp).reversed()).limit(esConfig.getInterfacesThreshold())
                            .collect(Collectors.toCollection(LinkedHashSet::new));
                    assetDetails.getInterfaces().clear();
                    assetDetails.getInterfaces().addAll(psInterfaceSet);
                }
                }catch (Exception e){
                    log.error("Exception occurred while filtering interfaces for migration of customer [{}] and asset [{}]", assetDetails.getCustomerUUID(),assetDetails.getAssetId());
                }
            }
    }

    /**
     * This is the method to pick only configured no of openPorts
     * @param assetDetails
     */

    private void filterOpenPorts(AssetDetails assetDetails){
        if(assetDetails != null){
            try {
                if (assetDetails.getOpenPorts() != null && assetDetails.getOpenPorts().size() > 0) {
                    Set<PSPort> filteredPsPorts = assetDetails.getOpenPorts().stream().limit(esConfig.getOpenPortThreshold()).collect(Collectors.toSet());
                    assetDetails.getOpenPorts().clear();
                    assetDetails.getOpenPorts().addAll(filteredPsPorts);
                }
            }catch (Exception e){
                log.error("Exception occurred while filtering openPorts for customer [{}] and asset [{}] ", assetDetails.getCustomerUUID(),assetDetails.getAssetId());
            }
        }
    }


    private AssetDetails fetchAssetDetails( String customerUUID, String assetUUID ) throws ITAMCassandraException {

        AssetDetails assetDetails = itamAssetCassandraService.getAssetDetailsForMigration(customerUUID,assetUUID);

        return assetDetails;
    }

    private AssetChangeEventProto.AssetChangeEvent convertToProto(AssetDetails assetDetails, List<TagData> tagDataList){

        AssetChangeEventProto.AssetChangeEvent assetChangeEvents=null ;
        try {
            if (assetDetails != null) {
                AssetChangeEventProto.AssetChangeEvent.Builder assetChangeEventBuilder = AssetChangeEventProto.AssetChangeEvent
                        .newBuilder();
                // TODO Need to check with Sachin Milind UPDATE Event is not present here why
                assetChangeEventBuilder.setEventType(AssetChangeEventProto.AssetChangeEvent.EventType.UPSERT);
                assetChangeEventBuilder.setSourceEventType(AssetChangeEventProto
                        .AssetChangeEvent.SourceEventType.PS_COMPLETE_EVENT);
                AssetDataProto.AssetData.Builder assetData = assetChangeEventBuilder.getAssetData().toBuilder();

                AssetProto.AssetAttribute.Builder assetAttribute = this.convertAsset(assetDetails);

                assetData.setAssetAttribute(assetAttribute);


                Set<PSInterface> psInterface = assetDetails.getInterfaces();

                NetworkInterfaceProto.NetworkInterfacesAttribute.Builder networkInterfaceAttrBuilder =
                        this.convertInterface(psInterface);
                assetData.setNetworkInterfacesAttribute(networkInterfaceAttrBuilder);

                Set<PSPort> psPort = assetDetails.getOpenPorts();
                PortProto.PortsAttribute.Builder portAttributeBuilder = this.convertOpenPorts(psPort);
                assetData.setPortsAttribute(portAttributeBuilder);

                SourceInfoProto.SourceInfoAttribute.Builder sourceInfoAttributeBuilder = this
                        .convertSourceInfo(assetDetails);
                assetData.setSourceInfoAttribute(sourceInfoAttributeBuilder);

                assetAttribute = this.convertDiscoveredOS(assetDetails, assetAttribute);
                assetData.setAssetAttribute(assetAttribute);

                assetAttribute = this.convertDiscoveredHW(assetDetails, assetAttribute);
                assetData.setAssetAttribute(assetAttribute);


                TagDataProto.TagData.Builder tagDataBuilder = this.convertTagDetails(tagDataList);
                assetData.setTagData(tagDataBuilder);
                assetChangeEventBuilder.setAssetData(assetData);


                assetChangeEventBuilder.setCustomerUuid(assetDetails.getCustomerUUID());
                assetChangeEventBuilder.setAssetUuid(assetDetails.getAssetUUID());
                assetChangeEventBuilder.setTrackingMethod(AssetProto.TRACKING_METHOD.PASSIVE_SENSOR);
                assetChangeEventBuilder.setSource(AssetChangeEventProto.AssetChangeEvent.EventSource
                        .SOURCE_PASSIVE_SCANNER);
                assetChangeEventBuilder.setEventUuid(UUID.randomUUID().toString());
                assetChangeEventBuilder.setTimestamp(System.currentTimeMillis());
                assetChangeEvents = assetChangeEventBuilder.build();
            }
        }catch (Exception e){
            log.error("Exception occurred while converting asset migration data to proto for customer [{}] and asset [{}], error is ", assetDetails.getCustomerUUID(), assetDetails.getAssetId(),e);
            throw e;
        }

        return assetChangeEvents;
    }

    public TagDataProto.TagData.Builder convertTagDetails(List<TagData> tagDataList){
        TagDataProto.TagData.Builder tagBuilder = TagDataProto.TagData.newBuilder();
        for(TagData tag: tagDataList) {
            TagDataProto.TagDetails.Builder tagDetails = TagDataProto.TagDetails.newBuilder();
            tagDetails.setIsSystemTag(tag.getIsSystemTag());
            tagDetails.setName(tag.getName());
            tagDetails.setUuid(tag.getUuid().toString());
            tagDetails.setId(tag.getId());
            tagBuilder.addTagsToAdd(tagDetails);
        }
        return tagBuilder;
    }

    public AssetProto.AssetAttribute.Builder convertDiscoveredHW(AssetDetails assetDetails,
                                                                 AssetProto.AssetAttribute.Builder assetAttributeBuilder){
        BiosInfoProto.BiosInfoAttribute.Builder biosInfoAttributeBuilder= BiosInfoProto.BiosInfoAttribute.newBuilder();
        assetAttributeBuilder.getAssetBuilder().setBiosInfoAttribute(biosInfoAttributeBuilder);
        if(assetAttributeBuilder==null)
            assetAttributeBuilder= AssetProto.AssetAttribute.newBuilder();
        if(assetDetails.getHardware() != null ) {
            BiosInfoProto.BiosInfo.Builder biosInfoBuilder = BiosInfoProto.BiosInfo.newBuilder();
            PSHardware psHardware = assetDetails.getHardware();
            if (psHardware.getName() != null && !psHardware.getName().equalsIgnoreCase("Unknown")) {
                String name = psHardware.getName();
                if (name != null) {
                    String nameArr[] = name.split(" ",2);
                    if(nameArr != null && nameArr.length > 0) {
                        if (nameArr.length > 1) {
                            psHardware.setManufacturer(nameArr[0]);
                            psHardware.setModel(nameArr[1]);
                        } else {
                            psHardware.setManufacturer(nameArr[0]);
                        }
                    }
                }
            } else {
                String fullName = psHardware.getFullName();
                if (fullName != null) {
                    String fullNameArr[] = fullName.split(" ",2);
                    if(fullNameArr != null && fullNameArr.length > 0) {
                        if (fullNameArr.length > 1) {
                            psHardware.setManufacturer(fullNameArr[0]);
                            psHardware.setModel(fullNameArr[1]);
                        } else {
                            psHardware.setManufacturer(fullNameArr[0]);
                        }
                    }
                }

            }

            assetAttributeBuilder.setAttributeAction(AttributeActionProto.AttributeAction.UPDATE);
            if (psHardware.getConfidence() != null) {
                assetAttributeBuilder.getAssetBuilder().setHwConfidenceLevel(this.getConfidenceLevel(psHardware.getConfidence().getLevel()));
            }
            biosInfoAttributeBuilder.setBiosInfo(biosInfoBuilder);
            biosInfoAttributeBuilder.setAttributeAction(AttributeActionProto.AttributeAction.UPDATE);
        }
        assetAttributeBuilder.getAssetBuilder().setBiosInfoAttribute(biosInfoAttributeBuilder);
        return assetAttributeBuilder;
    }


    private AssetProto.Asset.CONFIDENCE_LEVEL getConfidenceLevel(Level level) {
        if (level==null)
            return AssetProto.Asset.CONFIDENCE_LEVEL.CONFIDENCE_LEVEL_UNKNOWN;
        if(level.equals(Level.HIGH))
            return AssetProto.Asset.CONFIDENCE_LEVEL.HIGH;
        else if(level.equals(Level.MEDIUM))
            return AssetProto.Asset.CONFIDENCE_LEVEL.MEDIUM;
        else if(level.equals(Level.LOW))
            return AssetProto.Asset.CONFIDENCE_LEVEL.LOW;
        return AssetProto.Asset.CONFIDENCE_LEVEL.CONFIDENCE_LEVEL_UNKNOWN;
    }



    public AssetProto.AssetAttribute.Builder convertDiscoveredOS(AssetDetails assetDetails,
                                                                 AssetProto.AssetAttribute.Builder assetAttributeBuilder){
        if(assetAttributeBuilder==null)
            assetAttributeBuilder= AssetProto.AssetAttribute.newBuilder();
        try {
            if (assetDetails.getOperatingSystem() != null) {
                PSOperatingSystem psOperatingSystem = assetDetails.getOperatingSystem();
                String osName = "";
                if (psOperatingSystem.getName() != null && !psOperatingSystem.getName().equalsIgnoreCase("Unknown")) {
                    osName = psOperatingSystem.getName();
                } else {
                    osName = psOperatingSystem.getFullName();
                }
                assetAttributeBuilder.getAssetBuilder()
                        .setOperatingSystem(ProtoUtility.
                                getPrimitiveField(String.class,
                                        osName));
                if (psOperatingSystem.getConfidence() != null) {
                    assetAttributeBuilder.getAssetBuilder().setOsConfidenceLevel(this.getConfidenceLevel(
                            psOperatingSystem.getConfidence().getLevel()));
                }
                assetAttributeBuilder.setAttributeAction(AttributeActionProto.AttributeAction.UPDATE);
                assetAttributeBuilder.getAssetBuilder().setTrackingMethod(AssetProto.TRACKING_METHOD.PASSIVE_SENSOR);
            }
        }catch (Exception e){
            log.error("Error occurred while converting OS details for customer [{}] and asset [{}, error is ] ", assetDetails.getCustomerUUID(), assetDetails.getAssetId(), e);
            throw e;
        }

        return assetAttributeBuilder;
    }

    public SourceInfoProto.SourceInfoAttribute.Builder convertSourceInfo(AssetDetails assetDetails){
        SourceInfoProto.SourceInfoAttribute.Builder sourceInfoAttributeBuilder=
                SourceInfoProto.SourceInfoAttribute.newBuilder();

            SourceInfoProto.SourceInfo.Builder sourceInfoBuilder = SourceInfoProto.SourceInfo.newBuilder();
            AssetSourceInfoPsProto.AssetSourceInfoPs.Builder psSourceInfo = AssetSourceInfoPsProto.AssetSourceInfoPs.newBuilder();
            sourceInfoAttributeBuilder.setAttributeAction(AttributeActionProto.AttributeAction.UPDATE);
            //IP RELEASE event doesn't read inventory fields so set below fields only if non IP RELEASE event
            // And then set action as UPDATE otherwise actions remains partial update.
            if(assetDetails.getInventory() != null ) {
                psSourceInfo.setFirstSeen(ProtoUtility.
                        getPrimitiveField(Long.class,
                                assetDetails.getInventory().getCreated()));
                psSourceInfo.setLastSeen(ProtoUtility.
                        getPrimitiveField(Long.class, assetDetails.getInventory().getLastUpdated()));
                psSourceInfo.setScannerName(ProtoUtility.
                        getPrimitiveField(String.class,assetDetails.getInventory().getScannerName()));
                psSourceInfo.setScannerLocation(ProtoUtility.
                        getPrimitiveField(String.class,assetDetails.getInventory().getLastLocation()));
                sourceInfoAttributeBuilder.setAttributeAction(AttributeActionProto.AttributeAction.UPDATE);
             }
            psSourceInfo.setLeid(ProtoUtility.
                    getPrimitiveField(String.class,assetDetails.getLeId()));

            if(assetDetails.getAsset() != null) {
                psSourceInfo.setPrimaryIpAddress(ProtoUtility.
                        getPrimitiveField(String.class, assetDetails.getAsset().getAddress()));
                psSourceInfo.setPrimaryMacAddress(ProtoUtility.
                        getPrimitiveField(String.class, assetDetails.getAsset().getMacAddress()));
            }

            psSourceInfo.setPassiveSensorsAttribute(this.convertMigrateHistory(assetDetails));
            sourceInfoBuilder.setAssetSourceInfoPs(psSourceInfo);
            sourceInfoAttributeBuilder.setSourceInfo(sourceInfoBuilder);


        return sourceInfoAttributeBuilder;
    }


    public PassiveSensorProto.PassiveSensorsAttribute.Builder convertMigrateHistory(AssetDetails assetDetails){
        Set<AssetMigrate> assetMigrateHistory=assetDetails.getAssetMigrateHistory();
        PassiveSensorProto.PassiveSensorsAttribute.Builder passiveSensorAttrBuilder =
                PassiveSensorProto.PassiveSensorsAttribute.newBuilder();
        if(assetMigrateHistory!=null && assetMigrateHistory.size()>0) {
            passiveSensorAttrBuilder.setAttributeAction(AttributeActionProto.AttributeAction.UPDATE);

            for(AssetMigrate assetMigrate:assetMigrateHistory) {
                PassiveSensorProto.PassiveSensor.Builder passiveSensorBuilder=
                        PassiveSensorProto.PassiveSensor.newBuilder();
                passiveSensorBuilder.setLeid(ProtoUtility.
                        getPrimitiveField(String.class,assetMigrate.getLeId()));
                passiveSensorBuilder.setSensorName(ProtoUtility.
                        getPrimitiveField(String.class,assetMigrate.getScannerName()));
                passiveSensorBuilder.setSensorLocation(ProtoUtility.
                        getPrimitiveField(String.class,assetMigrate.getLocation()));
                passiveSensorBuilder.setMacAddress(ProtoUtility.
                        getPrimitiveField(String.class,assetMigrate.getMacAddress()));
                passiveSensorBuilder.setLastSeen(ProtoUtility.
                        getPrimitiveField(Long.class,assetMigrate.getLastSeen()));
                passiveSensorBuilder.setFirstSeen(ProtoUtility.
                        getPrimitiveField(Long.class,assetMigrate.getFirstSeen()));
                AddressTuple addressTuple=assetMigrate.getAddress();
                if(addressTuple!=null && StringUtils.hasLength(addressTuple.getAddress() )) {
                    passiveSensorBuilder.setAddress(addressTuple.getAddress());
                    passiveSensorBuilder.setNetworkId((ProtoUtility.
                            getPrimitiveField(Long.class,addressTuple.getNetworkId())));
                }
                passiveSensorAttrBuilder.addPassiveSensor(passiveSensorBuilder);
            }
        }

        return passiveSensorAttrBuilder;
    }


    public PortProto.PortsAttribute.Builder convertOpenPorts(Set<PSPort> psPorts){
        PortProto.PortsAttribute.Builder portAttributeBuilder= PortProto.PortsAttribute.newBuilder();
        if(psPorts != null && psPorts.size() > 0 && !CollectionUtils.isEmpty(psPorts)){
            for(PSPort port:psPorts) {
                PortProto.Port.Builder portBuilder = PortProto.Port.newBuilder();
                portBuilder.setPort(ProtoUtility.
                        getPrimitiveField(Integer.class,port.getPort()));
                portBuilder.setProtocol(ProtoUtility.
                        getPrimitiveField(String.class,port.getProtocol()));
                portBuilder.setDetectedService(ProtoUtility.
                        getPrimitiveField(String.class,port.getDetectedService()));
                portBuilder.setDescription(ProtoUtility.
                        getPrimitiveField(String.class,port.getDescription()));
                portBuilder.setFirstFound(ProtoUtility.
                        getPrimitiveField(Long.class,port.getTimestamp()));
                portBuilder.setLastUpdated(ProtoUtility.
                        getPrimitiveField(Long.class,port.getTimestamp()));
                portAttributeBuilder.addOpenPort(portBuilder);
            }

            portAttributeBuilder.setAttributeAction(AttributeActionProto.AttributeAction.UPDATE);

        }

        return portAttributeBuilder;

    }

    public NetworkInterfaceProto.NetworkInterfacesAttribute.Builder convertInterface(Set<PSInterface> psInterfacesSet){
        NetworkInterfaceProto.NetworkInterfacesAttribute.Builder interfaceBuilder = NetworkInterfaceProto.
                NetworkInterfacesAttribute.newBuilder();

        if(psInterfacesSet != null){
            for(PSInterface interfaces : psInterfacesSet){
                if(interfaces!=null) {
                    Set<String> gatewayAddresses=new HashSet<>();
                    Set<String> dnsServers=new HashSet<>();
                    NetworkInterfaceProto.NetworkInterface.Builder networkInterfaceBuilder = NetworkInterfaceProto
                            .NetworkInterface.newBuilder();
                    if(interfaces.getCurrentAddressIpV4()!=null &&
                            StringUtils.hasLength(interfaces.getCurrentAddressIpV4().getAddress())) {
                        networkInterfaceBuilder.addIpv4Address(StringUtils.hasLength(
                                interfaces.getCurrentAddressIpV4().getAddress())
                                ?interfaces.getCurrentAddressIpV4().getAddress():BLANK_IP);
                        networkInterfaceBuilder.setNetworkUuid(ProtoUtility.
                                getPrimitiveField(String.class,
                                        interfaces.getCurrentAddressIpV4().getNetworkUUId()));
                        gatewayAddresses.addAll(ProtoUtility
                                .getCollectionValue(interfaces.getCurrentAddressIpV4().getGatewayIp()));
                        dnsServers.addAll(ProtoUtility
                                .getCollectionValue(interfaces.getCurrentAddressIpV4().getDnsServer()));
                    }
                    if(interfaces.getCurrentAddressIpV6()!=null &&
                            StringUtils.hasLength(interfaces.getCurrentAddressIpV6().getAddress())) {
                        networkInterfaceBuilder.addIpv6Address(StringUtils.hasLength(
                                interfaces.getCurrentAddressIpV6().getAddress())
                                ?interfaces.getCurrentAddressIpV6().getAddress():BLANK_IP
                        );
                        networkInterfaceBuilder.setNetworkUuid(ProtoUtility.
                                getPrimitiveField(String.class,
                                        interfaces.getCurrentAddressIpV6().getNetworkUUId()));
                        gatewayAddresses.addAll(ProtoUtility.getCollectionValue(
                                interfaces.getCurrentAddressIpV6().getGatewayIp()));
                        dnsServers.addAll(ProtoUtility.getCollectionValue(
                                interfaces.getCurrentAddressIpV6().getDnsServer()));
                    }
                    StringBuilder addresses=new StringBuilder();
                    if(interfaces.getCurrentAddressIpV4()!=null &&
                            StringUtils.hasLength(interfaces.getCurrentAddressIpV4().getAddress())){
                        addresses.append(interfaces.getCurrentAddressIpV4().getAddress());
                    }
                    if(interfaces.getCurrentAddressIpV6()!=null &&
                            StringUtils.hasLength(interfaces.getCurrentAddressIpV6().getAddress())){
                        addresses.append(StringUtils.hasLength((addresses))?","+
                                interfaces.getCurrentAddressIpV6().getAddress():interfaces.getCurrentAddressIpV6().getAddress());
                    }
                    if(!StringUtils.hasLength(addresses) && interfaces.getAddress()!=null && interfaces.getAddress().size()>0) {
                        addresses.append(interfaces.getAddress().iterator().next());
                        networkInterfaceBuilder.addIpv4Address(addresses.toString());
                    }
                    networkInterfaceBuilder.setAddress(
                            StringUtils.hasLength(addresses)?addresses.toString():BLANK_IP);
                    networkInterfaceBuilder.addAllGatewayAddress(ProtoUtility.getCollectionValue(gatewayAddresses));
                    networkInterfaceBuilder.addAllDnsAddress(ProtoUtility.getCollectionValue(dnsServers));
                    networkInterfaceBuilder.setMacAddress(ProtoUtility.
                            getPrimitiveField(String.class,interfaces.getMacAddress()));
                    networkInterfaceBuilder.setHostName(ProtoUtility.
                            getPrimitiveField(String.class,interfaces.getHostname()));
                    interfaceBuilder.addNetworkInterface(networkInterfaceBuilder.build());
                }

            }
            interfaceBuilder.setAttributeAction(AttributeActionProto.AttributeAction.UPDATE);

        }
        return interfaceBuilder;
    }

    public AssetProto.AssetAttribute.Builder convertAsset(AssetDetails assetDetails){
        /*NetworkInterfaceProto.NetworkInterfacesAttribute.Builder interfaceBuilder=NetworkInterfaceProto.
                NetworkInterfacesAttribute.newBuilder();*/

        PSAsset psAsset = assetDetails.getAsset();

         AssetProto.AssetAttribute.Builder assetAttributeBuilder = AssetProto.AssetAttribute.newBuilder();
         AssetProto.Asset.Builder assetBuilder = assetAttributeBuilder.getAsset().toBuilder();
        try {
            if(psAsset != null) {
                String assetName=StringUtils.hasLength(psAsset.getHostName())
                        ?psAsset.getHostName():(
                        StringUtils.hasLength(psAsset.getMacAddress())?
                                psAsset.getMacAddress():
                                psAsset.getAddress()
                );

                assetBuilder.setCustomerUuid(psAsset.getCustomerUUID());
                assetBuilder.setAssetUuid(psAsset.getAssetUUID());
                assetAttributeBuilder.setAttributeAction(AttributeActionProto.AttributeAction.UPDATE);
                assetBuilder.setTrackingMethod(AssetProto.TRACKING_METHOD.PASSIVE_SENSOR);
                assetBuilder.setAddress(StringUtils.hasLength(psAsset.getAddress()) ? psAsset.getAddress() : BLANK_IP);
                assetBuilder.setFqdn(ProtoUtility.
                        getPrimitiveField(String.class, psAsset.getFqdn()));
                assetBuilder.setNetBiosName(ProtoUtility.
                        getPrimitiveField(String.class, psAsset.getNetbiosName()));
                assetBuilder.setDomain(ProtoUtility.
                        getPrimitiveField(String.class, psAsset.getDomainName()));
                assetBuilder.setName(ProtoUtility.
                        getPrimitiveField(String.class, assetName));
                assetBuilder.setHostName(ProtoUtility.
                        getPrimitiveField(String.class, psAsset.getName()));
                assetBuilder.setLastLoggedOnUser(ProtoUtility.
                        getPrimitiveField(String.class, psAsset.getLastLoggedOnUser()));
                assetBuilder.setOverrideAssetName(AssetProto.Asset.OVERRIDE_ASSET_NAME.UPDATE_ASSET_NAME);

            }

            PSInventory psInventory = assetDetails.getInventory();

            if(assetDetails.getInventory() != null){
                assetBuilder.setCreatedDate(ProtoUtility.
                        getPrimitiveField(Long.class, psInventory.getCreated()));
                assetBuilder.setLastUpdatedDate(ProtoUtility.
                        getPrimitiveField(Long.class, psInventory.getLastUpdated()));
                assetBuilder.setFirstFoundDate(ProtoUtility.
                        getPrimitiveField(Long.class, psInventory.getCreated()));
                assetBuilder.setInventoryLastUpdated(
                        ProtoUtility.
                                getPrimitiveField(Long.class, psInventory.getLastUpdated()));
            }
         assetAttributeBuilder.setAsset(assetBuilder);

     }catch (Exception e){
       log.error("Error occurred while converting asset data into asset proto, error is  ", e);
       throw e;
     }
     return assetAttributeBuilder;


    }

    private String writeToTopicForMigration(String assetUUID, AssetChangeEventProto.AssetChangeEvent assetProto) throws JsonProcessingException {

        String str = "";
        try {
           str = psAssetmigrationProcessor.publishToTopic(assetUUID,assetProto);
        } catch (JsonProcessingException e) {
            log.error("Error occurred while publishing migration data to kafka topic 'passive-scanner-asset-feed' , error is ",e);
            throw e;
        }
        return str;
    }

}
