package com.qualys.itam.psapi.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualys.elasticsearch.search.GroupByQuery;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
import com.qualys.itam.ps.common.schema.datastax.udts.AddressTuple;
import com.qualys.itam.ps.common.schema.datastax.udts.AssetMerge;
import com.qualys.itam.ps.common.schema.datastax.udts.AssetMigrate;
import com.qualys.itam.ps.common.schema.datastax.udts.CapsAssetMigrate;
import com.qualys.itam.ps.common.schema.datastax.udts.PSInterface;
import com.qualys.itam.ps.common.schema.datastax.udts.PSInventory;
import com.qualys.itam.ps.common.schema.grc.GRCAssetDetails;
import com.qualys.itam.ps.exception.ITAMDatabaseException;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.elasticsearch.response.IpAddressHistory;
import com.qualys.itam.psapi.model.Cassandra.ITAMPSAssetDetailsNetworkInformation;
import com.qualys.itam.psapi.model.Cassandra.NetworkInformationInterface;
import com.qualys.itam.psapi.model.elasticsearch.ScannerInfo;
import com.qualys.itam.psapi.model.elasticsearch.TrafficVolume;
import com.qualys.itam.psapi.repository.grc.AssetRepository;
import com.qualys.itam.psapi.response.ActiveAssetResponse;
import com.qualys.itam.psapi.response.CapsAgentResponse;
import com.qualys.itam.psapi.response.ElasticResult;
import com.qualys.itam.psapi.response.GenericGroupByIdResponseEntry;
import com.qualys.itam.psapi.response.PassiveScannerListResponseEntry;
import com.qualys.itam.psapi.response.TrafficSearchResponse;
import com.qualys.itam.psapi.service.helper.sort.asset.IpAddressHistoryLastSeenComparator;
import com.qualys.itam.psapi.util.Constants;
import inet.ipaddr.IPAddress;
import inet.ipaddr.IPAddressString;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.elasticsearch.search.SearchHit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;


@Service
@Slf4j
public class DatastoreService {

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ITAMAssetCassandraService itamPSAssetCassandraService;
    @Autowired
    private ITAMPSTrafficESServiceV2 trafficESServiceV2;

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;

    @Autowired
    AssetRepository assetRepository;

    @Autowired
    private ESServiceWrapper esServiceWrapper;

    /**
     * Determine if the address is ipv4 or ipv6
     *
     * @param address
     * @return
     * @throws UnknownHostException
     */
    private boolean isIpv4(String address) throws UnknownHostException {
        if (address != null) {
            InetAddress addressTmp = InetAddress.getByName(address);
            if (addressTmp instanceof Inet4Address) {
                return true;
            } else if (addressTmp instanceof Inet6Address) {
                return false;
            }
        }
        return false;
    }

    /**
     * Determine if the address is ipv4 or ipv6
     *
     * @param address
     * @return
     * @throws UnknownHostException
     */
    private boolean isIpv6(String address) throws UnknownHostException {
        if (address != null) {
            InetAddress addressTmp = InetAddress.getByName(address);
            if (addressTmp instanceof Inet6Address) {
                return true;
            }
        }
        return false;
    }

    // Retrieve asset details network information from cassandra
    public ITAMPSAssetDetailsNetworkInformation getITAMPSAssetDetailsNetworkInformation(String customerUUID, String assetUUID) throws ITAMDatabaseException {

        ITAMPSAssetDetailsNetworkInformation itampsAssetDetailsNetworkInformation = new ITAMPSAssetDetailsNetworkInformation();

        log.info("Fetching asset details network information from cassandra.");
        long cassProcessingStartTime = System.nanoTime();
        AssetDetails psAssetDetails = itamPSAssetCassandraService.getPSAssetDetailsNetworkInformation(customerUUID, assetUUID);
        long cassProcessingTime = System.nanoTime() - cassProcessingStartTime;
        monitoringConfig.getNetworkInformationApiCassTimer().record(cassProcessingTime, TimeUnit.NANOSECONDS);
        if (psAssetDetails == null) {
            log.info("No PS asset details network information fetched from cassandra.");
        } else {
            List<NetworkInformationInterface> networkInformationInterfaceList = new ArrayList<NetworkInformationInterface>();

            if (psAssetDetails.getInterfaces() != null) {
                Set<PSInterface> interfacesSet = psAssetDetails.getInterfaces();
                for (PSInterface currInterface : interfacesSet) {
                    if (!(currInterface.getAddress().equals("External"))) {
                        NetworkInformationInterface networkInformationInterface = new NetworkInformationInterface();
                        boolean isIpv4Found = false;
                        boolean isIpv6Found = false;

                        if (currInterface.getIsActive() != null) {
                            networkInformationInterface.setActive(currInterface.getIsActive());
                        } else {
                            networkInformationInterface.setActive(true);
                        }
                        if (currInterface.getInactiveTimestamp() != null) {
                            networkInformationInterface.setInactiveTimestamp(currInterface.getInactiveTimestamp());
                        }

                        if (currInterface.getReleasedAddress() != null) {
                            networkInformationInterface.setReleasedIpAddresses(normalizeReleasedIpv6Addresses(currInterface.getReleasedAddress()));
                        }

                        String currMacAddress = currInterface.getMacAddress();
                        networkInformationInterface.setMacAddress(currMacAddress);

                        Map<String, AddressTuple> addressTupleMap = new HashMap<>();
                        AddressTuple ipv4Tuple = null;
                        AddressTuple ipv6Tuple = null;
                        if (currInterface != null) {
                            ipv4Tuple = currInterface.getCurrentAddressIpV4();
                            ipv6Tuple = currInterface.getCurrentAddressIpV6();
                            addressTupleMap = currInterface.getPreviousAddresses();
                        }

                        List<IpAddressHistory> ipAddressHistoryList = new ArrayList<>();
                        if (addressTupleMap != null) {
                            for (Map.Entry<String, AddressTuple> entry : addressTupleMap.entrySet()) {
                                AddressTuple addressTuple = entry.getValue();
                                IpAddressHistory ipAddressHistory = new IpAddressHistory();
                                if (addressTuple != null) {
                                    ipAddressHistory.setFirstSeen(addressTuple.getFirstSeen());
                                    ipAddressHistory.setLastSeen(addressTuple.getLastSeen());
                                    ipAddressHistory.setIpAddress(ifRequiredConvertToShortenedIPv6(addressTuple.getAddress()));
                                    ipAddressHistory.setGatewayIp(addressTuple.getGatewayIp());
                                }

                                ipAddressHistoryList.add(ipAddressHistory);
                            }
                            // for sorting ipAddressHistoryList
                            Collections.sort(ipAddressHistoryList, new IpAddressHistoryLastSeenComparator());

                        }

                        if (ipv4Tuple != null && ipv4Tuple.getDnsServer() != null) {
                            networkInformationInterface.setDnsServer(ipv4Tuple.getDnsServer());
                        } else if (ipv6Tuple != null && ipv6Tuple.getDnsServer() != null) {
                            networkInformationInterface.setDnsServer(ipv6Tuple.getDnsServer());
                        }
                        if ((ipv4Tuple != null && ipv4Tuple.getLastSeen() != null) && (ipv6Tuple != null && ipv6Tuple.getLastSeen() != null)) {
                            networkInformationInterface.setLastSeen(ipv4Tuple.getLastSeen() > ipv6Tuple.getLastSeen() ? ipv4Tuple.getLastSeen() : ipv6Tuple.getLastSeen());

                        } else if (ipv4Tuple != null && ipv4Tuple.getLastSeen() != null) {
                            networkInformationInterface.setLastSeen(ipv4Tuple.getLastSeen());
                        } else if (ipv6Tuple != null && ipv6Tuple.getLastSeen() != null) {
                            networkInformationInterface.setLastSeen(ipv6Tuple.getLastSeen());
                        }
                        // if ipv4 adn ipv6 both are null then set ipv4 and ipv6 from previous address field for keep it backward compatible

                        if (ipv6Tuple != null && ipv6Tuple.getAddress() != null) {
                            networkInformationInterface.setIpv6Address(ifRequiredConvertToShortenedIPv6(ipv6Tuple.getAddress()));
                            isIpv6Found = true;
                        }
                        if (ipv4Tuple != null && ipv4Tuple.getAddress() != null) {
                            networkInformationInterface.setIpv4Address(ipv4Tuple.getAddress());
                            isIpv4Found = true;
                        }
                        //TODO This can be removed after 1.3 since it will be taken care in mapper side.
                        if (!isIpv4Found && !isIpv6Found) {
                            for (String address : currInterface.getAddress()) {
                                try {
                                    if (isIpv4(address)) {
                                        networkInformationInterface.setIpv4Address(address);
                                    } else if (isIpv6(address)) {
                                        networkInformationInterface.setIpv6Address(address);
                                    }
                                } catch (UnknownHostException e) {
                                    log.error("Error while determining type of IP address : [{}], Error Message: [{}]", address, e.getMessage(), e);
                                }
                            }
                        }

                        networkInformationInterface.getIpAddressHistoryList().addAll(ipAddressHistoryList);
                        if (currInterface != null) {
                            networkInformationInterface.setManufacturer(currInterface.getManufacturer());
                        }
                        if (currInterface != null) {
                            networkInformationInterface.setMacIntroDate(currInterface.getMacIntroDate());
                        }
                        if (ipv4Tuple != null) {
                            networkInformationInterface.getGatewayIp().addAll(ipv4Tuple.getGatewayIp());
                        }
                        if (ipv6Tuple != null) {
                            networkInformationInterface.getGatewayIp().addAll(ipv6Tuple.getGatewayIp());
                        }

                        PSInventory psInventory = psAssetDetails.getInventory();
                        if (psInventory != null) {
                            networkInformationInterface.setScannerName(psInventory.getScannerName());
                        }

                        networkInformationInterfaceList.add(networkInformationInterface);

                    }
                }
            }

            itampsAssetDetailsNetworkInformation.setNetworkInformationInterfaceList(networkInformationInterfaceList);
        }


        return itampsAssetDetailsNetworkInformation;
    }


    // Retrieve asset details traffic summary from cassandra
    public Map<String, List<List>> getITAMPSAssetDetailsTrafficVolume(String customerUUID, String assetUUID, String filter, String dateField, List<String> groupByList, String interval, String startTS, String endTS) throws ITAMDatabaseException {

        List<String> assetUUIDs = readMergeHistoryForAsset(customerUUID, assetUUID);
        // Add active leAssetId
        assetUUIDs.add(assetUUID);

        Instant esStartTime = Instant.now();

        long esProcessingStartTime = System.nanoTime();
        ElasticResult elasticResult = trafficESServiceV2.trafficVolume(customerUUID, assetUUIDs, filter, dateField, groupByList, interval, startTS, endTS);
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.getEsProcessingTagTimer().record(String.valueOf(groupByList), esProcessingTime);
        Instant esEndTime = Instant.now();
        long esTimeElapsed = Duration.between(esStartTime, esEndTime).toMillis();
        log.info("Time taken to fetch traffic volume from ES for CustomerUUID : " + customerUUID + " is : " + esTimeElapsed + "ms.");
        // Map<String, List<List>> trafficVolume = parseIngressAndEgress(elasticResult.getData());
        Map<String, List<List>> trafficVolume = parseIngressAndEgressV2((TrafficSearchResponse) elasticResult);
        return trafficVolume;
    }


    private Map<String, List<List>> parseIngressAndEgressV2(TrafficSearchResponse searchResponse) {
        Map<String, List<List>> trafficVolumeLists = new HashMap<>();
        List<TrafficVolume> parsedTrafficVolumeList = new ArrayList<>();
        List<List> ingressList = new ArrayList<>();
        List<List> egressList = new ArrayList<>();
        if (searchResponse.getSearchHits() != null) {

            if (!ArrayUtils.isEmpty(searchResponse.getSearchHits().getHits())) {
                SearchHit[] searchHits = searchResponse.getSearchHits().getHits();
                for (SearchHit searchHit : searchHits) {
                    if (searchHit.getMatchedQueries() != null && searchHit.getMatchedQueries().length > 0) {//this would always be source/destination
                        Object doc = searchHit.getSourceAsMap();
                        TrafficVolume trafficVolume = objectMapper.convertValue(doc, TrafficVolume.class);
                        if (Arrays.asList(searchHit.getMatchedQueries()).contains(Constants.SOURCE_ASSET_QUERY)) {
                            ingressList.add(new ArrayList() {{
                                add(trafficVolume.getStartTime());
                                add(trafficVolume.getRxBytes());
                            }});
                            egressList.add(new ArrayList() {{
                                add(trafficVolume.getStartTime());
                                add(trafficVolume.getTxBytes());
                            }});
                        } else if (Arrays.asList(searchHit.getMatchedQueries()).contains(Constants.DESTINATION_ASSET_QUERY)) {
//                            TrafficESUtilsV2.swapTrafficVolume(trafficVolume);
                            ingressList.add(new ArrayList() {{
                                add(trafficVolume.getStartTime());
                                add(trafficVolume.getTxBytes());
                            }});
                            egressList.add(new ArrayList() {{
                                add(trafficVolume.getStartTime());
                                add(trafficVolume.getRxBytes());
                            }});
                        }
                    }
                }
            }
        }
        trafficVolumeLists.put("rxBytes", ingressList);
        trafficVolumeLists.put("txBytes", egressList);

        return trafficVolumeLists;
    }

    /**
     * @param customerUUID
     * @param assetUUID
     * @param filter
     * @param startTS
     * @param endTS
     * @return
     * @throws ITAMDatabaseException *
     */
    public List<GenericGroupByIdResponseEntry> trafficTable(String customerUUID, String assetUUID, String filter, String startTS, String endTS) throws ITAMDatabaseException {
        List<String> assetUUIDs = readMergeHistoryForAsset(customerUUID, assetUUID);
        // Add active assetUUID
        assetUUIDs.add(assetUUID);
        Instant esStartTime = Instant.now();
        long esProcessingStartTime = System.nanoTime();
        List<GenericGroupByIdResponseEntry> responseEntries = trafficESServiceV2.trafficTable(customerUUID, assetUUIDs, filter, startTS, endTS);
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.getEsProcessingTimeForTrafficTableTimer().record(esProcessingTime, TimeUnit.NANOSECONDS);
        Instant esEndTime = Instant.now();
        long esTimeElapsed = Duration.between(esStartTime, esEndTime).toMillis();
        log.info("Time taken to fetch traffic Table from ES for CustomerUUID : " + customerUUID + " is : " + esTimeElapsed + "ms.");

        return responseEntries;
    }

    private List<String> readMergeHistoryForAsset(String customerUUID, String assetUUID) throws ITAMDatabaseException {
        List<String> assetUUIDs = new ArrayList<>();
        AssetDetails psAssetDetails = itamPSAssetCassandraService.getPSAssetMergeHistory(customerUUID, assetUUID);
        if (psAssetDetails != null) {
            if (psAssetDetails.getAssetMergeHistory() != null) {
                for (AssetMerge assetMerge : psAssetDetails.getAssetMergeHistory()) {
                    assetUUIDs.add(assetMerge.getAssetUUID());
                }
            }
        }
        return assetUUIDs;
    }

    public ActiveAssetResponse getActiveAsset(String customerUUID, String assetUUID) {

        AssetDetails assetDetails = null;
        ActiveAssetResponse activeAssetResponse = new ActiveAssetResponse();
        try {
            //fetching active from cassandra
            assetDetails = itamPSAssetCassandraService.getActiveAsset(customerUUID, assetUUID);

            if (assetDetails == null) {
                //check in elastic search for active asset
                activeAssetResponse = esServiceWrapper.getActiveAsset(customerUUID, assetUUID, null, null);

                if (activeAssetResponse.getAssetFoundFlag() == null || activeAssetResponse.getActiveAsset() == null) {
                    activeAssetResponse.setAssetFoundFlag(false);
                }
            } else {
                activeAssetResponse.setActiveAsset(assetUUID);
                activeAssetResponse.setAssetFoundFlag(true);
            }

        } catch (Exception e) {
            log.error("Exception occurred while fetching the active asset for customer [{}] and asset [{}], Error Message: [{}] : ", customerUUID, assetUUID, e.getMessage(), e);
        }
        return activeAssetResponse;
    }


    public ElasticResult countQueryForDiffAggTypes(String customerId, String assetUUID, String filterQuery, List<String> groupByList, String startTs, String endTs) throws ITAMDatabaseException {
        List<String> assetUUIDs = readMergeHistoryForAsset(customerId, assetUUID);
        assetUUIDs.add(assetUUID);
        List<GroupByQuery> grpQueryList = new ArrayList<>();
        for (String grp : groupByList) {
            GroupByQuery query = new GroupByQuery();
            //TODO NEW LIBRARY CHANGES FOR COMPATIBILITY NEED TO VERIFY
            List<GroupByQuery.GroupByField> groupByQueryList = new ArrayList<>();
            GroupByQuery.GroupByField queryGField = new GroupByQuery.GroupByField();
            queryGField.setFieldName(grp);
            GroupByQuery.GroupOperation sum = GroupByQuery.GroupOperation.SUM;
            queryGField.setGroupOperation(sum);
            groupByQueryList.add(queryGField);
            query.setGroupByFields(groupByQueryList);
            grpQueryList.add(query);
        }
        return trafficESServiceV2.countQueryForDiffAggTypes(customerId, assetUUIDs, filterQuery, grpQueryList, startTs, endTs);

    }

    /**
     * TODO : Set vs list, order, total no. of scanners
     *
     * @param customerUUID
     * @param assetUUID
     * @return
     */
    public List<PassiveScannerListResponseEntry> getAssetScannerDetails(String customerUUID, String assetUUID) throws ITAMDatabaseException {
        Set<ScannerInfo> scanners = new HashSet<>();
        List<PassiveScannerListResponseEntry> passiveScannerEntries = new ArrayList<>();
        long esProcessingStartTime = System.nanoTime();
        AssetDetails psAssetDetails = itamPSAssetCassandraService.getAssetScannerDetails(customerUUID, assetUUID);
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.getPassiveScannerApiCassTimer().record(esProcessingTime, TimeUnit.NANOSECONDS);
        // Note : ITAM-1090 : When the API is called for the managed asset's scanner details which is never scanner through passive scanner
        // Note continued : we return.
        if (psAssetDetails == null) {
            log.debug("Asset with assetUUID [{}] and customerUUID [{}] not found in cassandra.", assetUUID, customerUUID);
            return passiveScannerEntries;
        }
        if (CollectionUtils.isEmpty(psAssetDetails.getAssetMigrateHistory())) {
            log.debug("Passive Sensor details is not available for Asset with assetUUID [{}] and customerUUID [{}].", assetUUID, customerUUID);
            return passiveScannerEntries;
        }

        for (AssetMigrate assetMigrate : psAssetDetails.getAssetMigrateHistory()) {
            ScannerInfo scannerInfo = new ScannerInfo();
            scannerInfo.setId(assetMigrate.getLeId());
            scannerInfo.setName(assetMigrate.getScannerName());
            scannerInfo.setLocation(assetMigrate.getLocation());
            scannerInfo.setFirstSeen(assetMigrate.getFirstSeen());
            scannerInfo.setLastSeen(assetMigrate.getLastSeen());
            //TODO
                /*//"-" has been put if asset has address and mac null. so for 1.3.0 CA pod. passive sensor tab was breaking due to
                check was missin on ui. so provided alternative fix need o remove from future releases.*/
            scannerInfo.setMacAddress(assetMigrate.getMacAddress() != null ? assetMigrate.getMacAddress() : "-");
            AddressTuple addressTuple = assetMigrate.getAddress();
            if (addressTuple != null && !StringUtils.isEmpty(addressTuple.getAddress())) {
                scannerInfo.setAddress(ifRequiredConvertToShortenedIPv6(addressTuple.getAddress()));
            } else {
                scannerInfo.setAddress("-");
            }

            Map<String, AddressTuple> addressTupleMap = assetMigrate.getPreviousAddresses();

            List<IpAddressHistory> ipAddrHistoryList = new ArrayList<>();
            if (addressTupleMap != null) {
                for (Map.Entry<String, AddressTuple> entry : addressTupleMap.entrySet()) {
                    AddressTuple addressTupleVal = entry.getValue();
                    IpAddressHistory ipAddressHistory = new IpAddressHistory();
                    if (addressTupleVal != null) {
                        ipAddressHistory.setFirstSeen(addressTupleVal.getFirstSeen());
                        ipAddressHistory.setLastSeen(addressTupleVal.getLastSeen());
                        ipAddressHistory.setIpAddress(!StringUtils.isEmpty(addressTupleVal.getAddress()) ? ifRequiredConvertToShortenedIPv6(addressTupleVal.getAddress()) : "-");
                        ipAddressHistory.setGatewayIp(addressTupleVal.getGatewayIp());
                    } else {
                        ipAddressHistory.setIpAddress("-");
                    }

                    ipAddrHistoryList.add(ipAddressHistory);
                }
            }

            //Sorting the ipAddressHistoryList
            Collections.sort(ipAddrHistoryList, new IpAddressHistoryLastSeenComparator());

            scannerInfo.getIpAddressHistoryList().addAll(ipAddrHistoryList);

            scanners.add(scannerInfo);
        }


        Map<ScannerInfo, List<ScannerInfo>> scannerMap = new LinkedHashMap<>();

        // Get the list of distict scanners. Scanner is identified by its id.
        Set<ScannerInfo> distinctScanners = new HashSet<>();
        for (ScannerInfo scannerInfo : scanners) {
            distinctScanners.add(scannerInfo);
        }

        for (ScannerInfo scanner : distinctScanners) {
            List<ScannerInfo> listForAScanner = new ArrayList<>();
            for (ScannerInfo scannerInfo : scanners) {
                if (scannerInfo.equals(scanner)) {
                    listForAScanner.add(scannerInfo);
                }
            }

            scannerMap.put(scanner, listForAScanner.stream().sorted(new ScannerInfo.ScannerLastSeenComparator()).collect(Collectors.toList()));
        }

        scannerMap = scannerMap.entrySet().stream().sorted(Map.Entry.comparingByKey(new ScannerInfo.ScannerLastSeenComparator())).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue,
                (oldValue, newValue) -> oldValue, LinkedHashMap::new));

        // Build response.
        if (!scannerMap.isEmpty()) {
            for (Map.Entry<ScannerInfo, List<ScannerInfo>> mapEntry : scannerMap.entrySet()) {
                PassiveScannerListResponseEntry finalScannerEntry = new PassiveScannerListResponseEntry();
                finalScannerEntry.setScannerInfo(mapEntry.getKey());
                finalScannerEntry.setScannerHistory(mapEntry.getValue());
                passiveScannerEntries.add(finalScannerEntry);
            }
        }
        return passiveScannerEntries;
    }

    public CapsAgentResponse getCapsDetails(String customerUUID, String assetUUID) throws ITAMDatabaseException {
        CapsAgentResponse capsAgentResponse = null;
        long startTime = System.nanoTime();
        AssetDetails assetDetails = itamPSAssetCassandraService.getAssetDetailsForCAPS(customerUUID, assetUUID);
        long cassProcessingTime = System.nanoTime() - startTime;
        monitoringConfig.getCapsApiCassTimer().record(cassProcessingTime, TimeUnit.NANOSECONDS);
        if (assetDetails == null) {
            log.debug("Asset with assetUUID [{}] and customerUUID [{}] not found in cassandra.", assetUUID, customerUUID);
            return capsAgentResponse;
        }
        if (CollectionUtils.isEmpty(assetDetails.getCapsAssetMigrateHistory())) {
            log.debug("CAPS agent details is not available for Asset with assetUUID [{}] and customerUUID [{}].", assetUUID, customerUUID);
            return capsAgentResponse;
        }
        capsAgentResponse = new CapsAgentResponse();
        if (!CollectionUtils.isEmpty(assetDetails.getCapsAssetMigrateHistory())) {
            CapsAssetMigrate assetMigrate = assetDetails.getCapsAssetMigrateHistory().stream().findFirst().get();

            String agentUuid = assetMigrate.getAgentUuid();
            capsAgentResponse.setAgentUuid(agentUuid);
            capsAgentResponse.setFirstSeen(assetMigrate.getFirstSeen());
            capsAgentResponse.setLastSeen(assetMigrate.getLastSeen());
            capsAgentResponse.setMacAddress(assetMigrate.getMacAddress() != null ? assetMigrate.getMacAddress() : "-");
            AddressTuple addressTuple = assetMigrate.getAddress();
            capsAgentResponse.setAddress(null != addressTuple && addressTuple.getAddress() != null ? addressTuple.getAddress() : "-");


            GRCAssetDetails agentDetails = assetRepository.getAssetInfo(agentUuid);
            if (null != agentDetails) {
                capsAgentResponse.setName(agentDetails.getHostname());
                capsAgentResponse.setGeographicalIP(agentDetails.getIpAddress());
                capsAgentResponse.setLastCheckedInDate(agentDetails.getLastCheckedIn().toString());
            }
        }

        if (null != assetDetails.getAsset()) {
            capsAgentResponse.setDnsSuffix(assetDetails.getAsset().getDnsSuffix());
        }

        return capsAgentResponse;
    }

    private Set<String> normalizeReleasedIpv6Addresses(Set<String> releasedIpAddresses) {
        return releasedIpAddresses.stream()
                .map(ipAddress -> ifRequiredConvertToShortenedIPv6(ipAddress))
                .collect(Collectors.toSet());
    }

    private String ifRequiredConvertToShortenedIPv6(String ipAddress) {
        IPAddress address = new IPAddressString(ipAddress).getAddress();
        if (address.isIPv4() || !address.isIPv6()) {
            return ipAddress;
        }

        return address.toNormalizedString();
    }
}
