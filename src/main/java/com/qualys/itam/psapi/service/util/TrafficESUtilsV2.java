package com.qualys.itam.psapi.service.util;

import com.qualys.itam.ps.datastore.provider.PSCustomerIndexProvider;
import com.qualys.itam.psapi.elasticsearch.response.ElasticResult;
import com.qualys.itam.psapi.model.elasticsearch.TrafficVolume;
import com.qualys.itam.psapi.service.Constants;
import com.qualys.itam.psapi.util.APIUtils;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.index.query.RangeQueryBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.apache.kafka.common.requests.DeleteAclsResponse.log;

/**
 * Created by sbihade on 02/2020
 */
@Component
public class TrafficESUtilsV2 {



    @Value("${elasticsearch.traffic.index.prefix.v2:itam-traffic-*}")
    private static String esTrafficIndexNamePrefix = "itam-traffic-*";

    private static final String TRAFFIC_AS_CLIENT="traffic.type:[`']?client['`]?";
//    private static final String TRAFFIC_AS_CLIENT="\\b(AND |OR |NOT |)\\btraffic.type:[`\\\"']?client['\\\"`]?";
//    private static final String TRAFFIC_AS_SERVER="\\b(AND |OR |NOT |)\\btraffic.type:[`\\\"']?server['\\\"`]?";
    private static final String TRAFFIC_AS_SERVER="traffic.type:[`']?server['`]?";
    private static final String TRAFFIC_TYPE_TOKEN="traffic.type";
    private static final String RX_BYTES="rxBytes";
    private static final String TX_BYTES="txBytes";

    private static final Pattern trafficTypeClientPattern=Pattern.compile(TRAFFIC_AS_CLIENT,Pattern.CASE_INSENSITIVE);
    private static final Pattern trafficTypeServerPattern=Pattern.compile(TRAFFIC_AS_SERVER,Pattern.CASE_INSENSITIVE);

    @Autowired
    private PSCustomerIndexProvider psCustomerIndexProvider;

    public List<String> getIndexNamesForTSRange(String customerUUID, String startTs, String endTs) {
        String startDateString = APIUtils.formatDateFromLong(startTs, Constants.ES_TRAFFIC_INDEX_NAME_DATE_PATTERN);
        String endDateString = APIUtils.formatDateFromLong(endTs, Constants.ES_TRAFFIC_INDEX_NAME_DATE_PATTERN);
        String esTrafficIndexNamePrefix = psCustomerIndexProvider.getCustomerTrafficIndexNameV2(customerUUID);
        Set<String> indices = new HashSet<>();
        List<String> indicesV2 = new ArrayList<>();
        /*LocalDate startDate = LocalDate.parse(startDateString);
        LocalDate endDate = LocalDate.parse(endDateString);
        indices.add(esTrafficIndexNamePrefix.replace("*",startDate.toString()));
        while (startDate.isBefore(endDate)) {
            startDate = startDate.plusDays(1);
            indices.add(esTrafficIndexNamePrefix.replace("*",startDate.toString()));
        }
        indices.add(esTrafficIndexNamePrefix.replace("*",endDate.toString()));

        return new ArrayList<>(indices);*/

        try {
            SimpleDateFormat sf = new SimpleDateFormat("yyyy-MM-dd");

            indicesV2.add(esTrafficIndexNamePrefix.replace("*", startDateString));
            Date startDate = sf.parse(startDateString);
            Date endDate = sf.parse(endDateString);
            while (startDate.before(endDate)) {
                Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
                cal.setTime(startDate);
                cal.add(Calendar.DATE, 1);
                startDate = cal.getTime();
                String srtStartDate = sf.format(startDate);
                // indices.add(trafficNamePrefix + srtStartDate + Constants.HYPHEN + "v2");
                indicesV2.add(esTrafficIndexNamePrefix.replace("*", srtStartDate));
                startDate = sf.parse(srtStartDate);
            }
        }catch (Exception e){
            log.error("Exception occurred while formatting date for customer [{}] is ",customerUUID, e);
        }

        return indicesV2;
    }

    public static String modifySearchFilter(List<String> assetUUIDs,String filterQuery, String startTs, String endTs) {

        String sourceAssetFilter = "sourceAsset.assetUUID :" + assetUUIDs;
        String destinationAssetFilter = "destinationAsset.assetUUID : " + assetUUIDs;

        StringBuilder modifiedQueryBuilder = new StringBuilder();
        if(!StringUtils.isEmpty(filterQuery) && filterQuery.contains(TRAFFIC_TYPE_TOKEN)) {
            modifiedQueryBuilder.append(filterQuery);
            Matcher clientTrafficMatcher= trafficTypeClientPattern.matcher(modifiedQueryBuilder);
            Matcher serverTrafficMatcher= trafficTypeServerPattern.matcher(modifiedQueryBuilder);
            if (clientTrafficMatcher.find()) {
                modifiedQueryBuilder =new StringBuilder(trafficTypeClientPattern.matcher(modifiedQueryBuilder).replaceAll(sourceAssetFilter));//replace token for traffic.type
            } else if (serverTrafficMatcher.find()) {
                modifiedQueryBuilder =new StringBuilder(trafficTypeServerPattern.matcher(modifiedQueryBuilder).replaceAll(destinationAssetFilter));//replace token for traffic.type
            }
        }else if(!StringUtils.isEmpty(filterQuery)){
            modifiedQueryBuilder.append(" (").append(filterQuery).append(")");
        }
        return modifiedQueryBuilder.toString();
    }
    public static String buildSearchFilter(String customerUUID, List<String> assetUUIDs, String filterQuery, String startTs, String endTs,String type) {
        String timeStampFilter = buildTimestampFilter(startTs, endTs);
        StringBuilder modifiedQueryBuilder = new StringBuilder();

        String customerFilter="customerUUID:`" + customerUUID + "` ";
        String sourceAssetFilter = "sourceAsset.assetUUID :" + assetUUIDs;
        String destinationAssetFilter = "destinationAsset.assetUUID : " + assetUUIDs;
        StringBuilder defaultFilter=new StringBuilder("( "+ customerFilter +" AND ( "+sourceAssetFilter +" OR " + destinationAssetFilter+ " ) AND "+ timeStampFilter +" )");

        if(type==null) modifiedQueryBuilder.append(defaultFilter);
        else if("client".equalsIgnoreCase(type))
            modifiedQueryBuilder.append("( "+customerFilter).append(" AND "+sourceAssetFilter).append(" AND "+ timeStampFilter +" )");
        else if("server".equalsIgnoreCase(type))
            modifiedQueryBuilder.append("( "+customerFilter).append(" AND "+destinationAssetFilter).append(" AND "+ timeStampFilter +" )");

        if(!StringUtils.isEmpty(filterQuery) && filterQuery.contains(TRAFFIC_TYPE_TOKEN)) {
            modifiedQueryBuilder.append(" AND (").append(filterQuery).append(")");
            Matcher clientTrafficMatcher= trafficTypeClientPattern.matcher(modifiedQueryBuilder);
            Matcher serverTrafficMatcher= trafficTypeServerPattern.matcher(modifiedQueryBuilder);
            if (clientTrafficMatcher.find()) {
                modifiedQueryBuilder =new StringBuilder(trafficTypeClientPattern.matcher(modifiedQueryBuilder).replaceAll(sourceAssetFilter));//replace token for traffic.type
            } else if (serverTrafficMatcher.find()) {
                modifiedQueryBuilder =new StringBuilder(trafficTypeServerPattern.matcher(modifiedQueryBuilder).replaceAll(destinationAssetFilter));//replace token for traffic.type
            }
        }else if(!StringUtils.isEmpty(filterQuery)){
            modifiedQueryBuilder.append(" AND (").append(filterQuery).append(")");
        }
        return modifiedQueryBuilder.toString();
    }
    public static QueryBuilder buildNamedQuery(String customerUUID, List<String> assetUUIDs, String filterQuery,String startTs, String endTs) {
     /*   String timeStampFilter = buildTimestampFilter(startTs, endTs);
        StringBuilder modifiedQueryBuilder = new StringBuilder();

        String customerFilter="customerUUID:`" + customerUUID + "` ";
        String sourceAssetFilter = "sourceAsset.assetUUID : " + assetUUIDs;
        String destinationAssetFilter = "destinationAsset.assetUUID : " + assetUUIDs;
        StringBuilder defaultFilter=new StringBuilder("( "+ customerFilter +" AND ( "+sourceAssetFilter +" OR " + destinationAssetFilter+ " ) AND "+ timeStampFilter +" )");
        modifiedQueryBuilder.append(defaultFilter);
        if(!StringUtils.isEmpty(filterQuery) && filterQuery.contains(TRAFFIC_TYPE_TOKEN)) {
            modifiedQueryBuilder.append(" AND (").append(filterQuery).append(")");
            Matcher clientTrafficMatcher= trafficTypeClientPattern.matcher(modifiedQueryBuilder);
            Matcher serverTrafficMatcher= trafficTypeServerPattern.matcher(modifiedQueryBuilder);
            if (clientTrafficMatcher.find()) {
                modifiedQueryBuilder =new StringBuilder(trafficTypeClientPattern.matcher(modifiedQueryBuilder).replaceAll(sourceAssetFilter));//replace token for traffic.type
            } else if (serverTrafficMatcher.find()) {
                modifiedQueryBuilder =new StringBuilder(trafficTypeServerPattern.matcher(modifiedQueryBuilder).replaceAll(destinationAssetFilter));//replace token for traffic.type
            }
        }else if(!StringUtils.isEmpty(filterQuery)){
            modifiedQueryBuilder.append(" AND (").append(filterQuery).append(")");
        }
        return modifiedQueryBuilder.toString();*/

        QueryBuilder sourceAssetQueryBuilder=QueryBuilders.termsQuery("sourceAsset.assetUUID",assetUUIDs);
        QueryBuilder destAssetQueryBuilder=QueryBuilders.termsQuery("destinationAsset.assetUUID",assetUUIDs);
        sourceAssetQueryBuilder.boost(1);
        sourceAssetQueryBuilder.queryName(Constants.SOURCE_ASSET_QUERY);
        destAssetQueryBuilder.boost(1);
        destAssetQueryBuilder.queryName(Constants.DESTINATION_ASSET_QUERY);

        QueryBuilder customerQueryBuilder=QueryBuilders.termQuery("customerUUID",customerUUID);
        customerQueryBuilder.boost(1);

        BoolQueryBuilder finalBoolQueryBuilderWithTimestamp=QueryBuilders.boolQuery();
        //finalBoolQueryBuilderWithTimestamp.minimumShouldMatch(2).boost(1).adjustPureNegative(true).disableCoord(false);
        finalBoolQueryBuilderWithTimestamp.minimumShouldMatch(2).boost(1).adjustPureNegative(true);
        BoolQueryBuilder finalBoolQueryBuilder=QueryBuilders.boolQuery();
        //finalBoolQueryBuilder.minimumShouldMatch(2).boost(1).adjustPureNegative(true).disableCoord(false);
        finalBoolQueryBuilder.minimumShouldMatch(2).boost(1).adjustPureNegative(true);


        finalBoolQueryBuilder.should(customerQueryBuilder);

        BoolQueryBuilder sourceOrDestBoolQueryBuilder=QueryBuilders.boolQuery();
        //sourceOrDestBoolQueryBuilder.minimumShouldMatch(1).boost(1).adjustPureNegative(true).disableCoord(false);
        sourceOrDestBoolQueryBuilder.minimumShouldMatch(1).boost(1).adjustPureNegative(true);


        sourceOrDestBoolQueryBuilder.should(destAssetQueryBuilder);
        sourceOrDestBoolQueryBuilder.should(sourceAssetQueryBuilder);

        finalBoolQueryBuilder.should(sourceOrDestBoolQueryBuilder);
        finalBoolQueryBuilderWithTimestamp.should(finalBoolQueryBuilder);
        finalBoolQueryBuilderWithTimestamp.should(timestampQueryBuilder(startTs,endTs));
        return finalBoolQueryBuilderWithTimestamp;
    }
    private static RangeQueryBuilder timestampQueryBuilder(String startTs, String endTs) {
        String formattedStartDate = APIUtils.formatDateFromLong(startTs, Constants.ES_FIELD_DATE_PATTERN);
        String formattedEndDate = APIUtils.formatDateFromLong(endTs, Constants.ES_FIELD_DATE_PATTERN);
      RangeQueryBuilder queryBuilder=QueryBuilders.rangeQuery("startTime").format(Constants.ES_FIELD_DATE_PATTERN).from(formattedStartDate,true).to(formattedEndDate,true)
              .boost(1);
      return queryBuilder;
    }

    /**
     * TODO : Use formatted dates.
     * @param startTs
     * @param endTs
     * @return
     */
    private static String buildTimestampFilter(String startTs, String endTs) {
        String formattedStartDate = "\"" + APIUtils.formatDateFromLong(startTs, Constants.ES_FIELD_DATE_PATTERN) + "\"";
        String formattedEndDate = "\"" + APIUtils.formatDateFromLong(endTs,  Constants.ES_FIELD_DATE_PATTERN) + "\"";
        String timeStampFilter = "";
        if (!StringUtils.isEmpty(formattedStartDate) && !StringUtils.isEmpty(formattedEndDate)) {
            timeStampFilter = "(startTime>=" + formattedStartDate + ") AND (endTime<=" + formattedEndDate +")";
//            timeStampFilter = " startTime: [" + formattedStartDate + ".." + formattedEndDate + "]";
        } else if (!StringUtils.isEmpty(formattedStartDate) && StringUtils.isEmpty(formattedEndDate)) {
            timeStampFilter = " startTime >=" + formattedStartDate;
        } else if (StringUtils.isEmpty(formattedStartDate) && !StringUtils.isEmpty(formattedEndDate)) {
            timeStampFilter = " endTime <=" + formattedEndDate;
        }
        return timeStampFilter;
    }

    public static String buildSummaryTableExpandedRowsQuery(String inputFilter, String customerUUID, List<String> assetUUIDs, String application, String serviceFamily, String detectedService, String startTs, String endTs) {
        String query = null;

        StringBuilder queryBuilder = new StringBuilder();
        if (!StringUtils.isEmpty(inputFilter)) {
            queryBuilder.append(inputFilter);
        }
        if(!StringUtils.isEmpty(application)) {
            queryBuilder.append(" AND serverApplication :`").append(application).append("`");
        }

        if(!StringUtils.isEmpty(serviceFamily)) {
            queryBuilder.append(" AND serviceFamily :`").append(serviceFamily).append("`");
        }
        if(!StringUtils.isEmpty(detectedService)) {
            queryBuilder.append(" AND detectedService :`").append(detectedService).append("`");
        }

        query = queryBuilder.toString();

        return query;
    }
    public static String removeTrafficTypeToken(String filterQuery){
        if(!StringUtils.isEmpty(filterQuery) && filterQuery.contains(TRAFFIC_TYPE_TOKEN)) {
            Matcher clientTrafficMatcher= trafficTypeClientPattern.matcher(filterQuery);
            Matcher serverTrafficMatcher= trafficTypeServerPattern.matcher(filterQuery);
            if (clientTrafficMatcher.find()) {
                filterQuery=trafficTypeClientPattern.matcher(filterQuery).replaceAll("");
            } else if (serverTrafficMatcher.find()) {
                filterQuery=trafficTypeServerPattern.matcher(filterQuery).replaceAll("");
            }
        }
        return filterQuery;
    }
    public static void swapTrafficVolume(TrafficVolume trafficVolume){
        if(trafficVolume!=null){
            Long rxBytes=trafficVolume.getRxBytes();
            trafficVolume.setRxBytes(trafficVolume.getTxBytes());
            trafficVolume.setTxBytes(rxBytes);
        }
    }
    public ElasticResult aggregatClientServerTraffic(ElasticResult elasticResultClient,ElasticResult elasticResultServer){
        if((elasticResultClient!=null && elasticResultClient.getGenericCount()!=null && !elasticResultClient.getGenericCount().isEmpty())
            && (elasticResultServer!=null && elasticResultServer.getGenericCount()!=null && !elasticResultServer.getGenericCount().isEmpty())){

                elasticResultClient.getGenericCount().put(RX_BYTES,
                        Double.sum(Double.valueOf(elasticResultClient.getGenericCount().get(RX_BYTES).toString()),Double.valueOf(elasticResultServer.getGenericCount().get(TX_BYTES).toString())));
            elasticResultClient.getGenericCount().put(TX_BYTES,
                    Double.sum(Double.valueOf(elasticResultClient.getGenericCount().get(TX_BYTES).toString()),Double.valueOf(elasticResultServer.getGenericCount().get(RX_BYTES).toString())));


        }else if((elasticResultServer==null ||elasticResultServer.getGenericCount()==null || elasticResultServer.getGenericCount().isEmpty())) {
            return elasticResultClient;
        }else{
            Object txBytes=elasticResultServer.getGenericCount().get(TX_BYTES);
            elasticResultServer.getGenericCount().put(TX_BYTES,elasticResultServer.getGenericCount().get(RX_BYTES));
            elasticResultServer.getGenericCount().put(RX_BYTES,txBytes);
            return elasticResultServer;
        }
        return elasticResultClient;
    }
}
