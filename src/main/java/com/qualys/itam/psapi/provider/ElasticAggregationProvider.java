package com.qualys.itam.psapi.provider;


import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.util.Constants;
import org.elasticsearch.search.aggregations.AggregationBuilder;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.bucket.terms.TermsAggregationBuilder;
import org.elasticsearch.search.aggregations.metrics.cardinality.CardinalityAggregationBuilder;
import org.elasticsearch.search.aggregations.metrics.max.MaxAggregationBuilder;
import org.elasticsearch.search.aggregations.metrics.min.MinAggregationBuilder;
import org.elasticsearch.search.aggregations.metrics.sum.SumAggregationBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;


/**
 * Created by dkumar on 13/04/2020
 */

@Component
public class ElasticAggregationProvider {

    @Autowired
    private ElasticSearchConfig esConfig;


    public AggregationBuilder buildDefaultAggsForTrafficListAPI() {
        TermsAggregationBuilder defaultGroupByTokens = AggregationBuilders.terms(Constants.DEFAULT_GROUP_BY_TOKENS_STR).field(Constants.DEFAULT_GROUP_BY_TOKEN_STR);
        defaultGroupByTokens.size(esConfig.getGroupByListPageTermsMaxSize());
        MinAggregationBuilder fromDate = AggregationBuilders.min(Constants.FROM_DATE_STR).field(Constants.START_TIME_STR);
        MaxAggregationBuilder toDate = AggregationBuilders.max(Constants.TO_DATE_STR).field(Constants.END_TIME_STR);
        SumAggregationBuilder cts = AggregationBuilders.sum(Constants.CTS_STR).field(Constants.TXBYTES_STR);
        SumAggregationBuilder stc = AggregationBuilders.sum(Constants.STC_STR).field(Constants.RXBYTES_STR);
        SumAggregationBuilder rxPkts = AggregationBuilders.sum(Constants.RXPKTS_STR).field(Constants.RXPKTS_STR);
        SumAggregationBuilder txPkts = AggregationBuilders.sum(Constants.TXPKTS_STR).field(Constants.TXPKTS_STR);

        defaultGroupByTokens.subAggregation(fromDate);
        defaultGroupByTokens.subAggregation(toDate);
        defaultGroupByTokens.subAggregation(cts);
        defaultGroupByTokens.subAggregation(stc);
        defaultGroupByTokens.subAggregation(rxPkts);
        defaultGroupByTokens.subAggregation(txPkts);


        return defaultGroupByTokens;

    }

    public AggregationBuilder buildAggForTrafficAPIFacetSearchAPI(String groupBy) {
        String grpByToken = null;
        if(groupBy.equalsIgnoreCase(Constants.SOURCE_ASSET_DOT_TAG_IDS_STR) || groupBy.equalsIgnoreCase(Constants.DESTINATION_ASSET_DOT_TAG_IDS_STR)) {
            grpByToken = groupBy;
        }else{

            grpByToken = groupBy + Constants.DOT_STR + Constants.KEYWORD_STRING;
        }

        TermsAggregationBuilder aggregationBuilder = AggregationBuilders.terms(Constants.AGGS_STR).field(grpByToken);
        // this check is because not showing no of unique asset count when doing group by on assetStatus, osCategory, hwCategory
        if(groupBy.contains(Constants.SOURCE_ASSET_STR)){
            CardinalityAggregationBuilder sourceAsset = AggregationBuilders.cardinality(Constants.CARDINALITY_AGGS_STR).field(Constants.SOURCE_ASSET_STR+Constants.DOT_STR+Constants.ASSETUUID_STR);
            aggregationBuilder.subAggregation(sourceAsset);
        }else if(groupBy.contains(Constants.DESTINATION_ASSET_STR)){
            CardinalityAggregationBuilder destinationAsset = AggregationBuilders.cardinality(Constants.CARDINALITY_AGGS_STR).field(Constants.DESTINATION_ASSET_STR+Constants.DOT_STR+Constants.ASSETUUID_STR);
            aggregationBuilder.subAggregation(destinationAsset);
        }

        aggregationBuilder.size(esConfig.getAssetLeftFilterTermsMaxSize());
        return aggregationBuilder;
    }

    public AggregationBuilder buildAggForTotalUniqueAssets(String groupBy) {
        TermsAggregationBuilder aggregationBuilder =  null;
        if(groupBy.equalsIgnoreCase(Constants.SOURCE_ASSET_STR+Constants.DOT_STR+Constants.ASSETUUID_STR) || groupBy.equalsIgnoreCase(Constants.DESTINATION_ASSET_STR+Constants.DOT_STR+Constants.ASSETUUID_STR)){
            aggregationBuilder = AggregationBuilders.terms(Constants.SOURCE_ASSET_AGGS_STR).field(groupBy);
        }else {
            aggregationBuilder = AggregationBuilders.terms(Constants.SOURCE_ASSET_AGGS_STR).field(Constants.ASSETUUIDS_STR);
        }
        aggregationBuilder.size(esConfig.getGroupByListPageTermsMaxSize());

        return aggregationBuilder;
    }


    public AggregationBuilder buildAggForServiceFamilyTotalBytes(String groupBY) {
        TermsAggregationBuilder aggregationBuilder = null;
        if(groupBY.equalsIgnoreCase(Constants.SERVICE_FAMILY_STR)) {
            aggregationBuilder  = AggregationBuilders.terms(Constants.SERVICE_FAMILY_STR).field(Constants.SERVICE_FAMILY_STR+Constants.DOT_STR+Constants.KEYWORD_STRING);
        }else{
            aggregationBuilder = AggregationBuilders.terms(Constants.DETECTED_SERVICE_STR).field(Constants.DETECTED_SERVICE_STR+Constants.DOT_STR+Constants.KEYWORD_STRING);
        }
        SumAggregationBuilder totalBytes = AggregationBuilders.sum(Constants.TOTAL_BYTES_STR).field(Constants.TOTAL_BYTES_STR);
        aggregationBuilder.subAggregation(totalBytes);
        aggregationBuilder.size(esConfig.getGroupByListPageTermsMaxSize());
        return aggregationBuilder;

    }

    /**
     *
     * This method is responsible for forming group By for GroupBy screens like Group By On : detectedService, ServiceFamily, Server.
     * @param groupBy
     * @return
     */

    public AggregationBuilder buildGroupByQuery(String groupBy) {

        TermsAggregationBuilder groupByToken = null;
        String groupByTokenStr;
        if (groupBy.equalsIgnoreCase(Constants.DETECTED_SERVICE_STR)) {
            groupByTokenStr = Constants.SERVICE_APP_FAMILY_TOKEN_STR;
            groupByToken = AggregationBuilders.terms(Constants.SERVICE_APP_FAMILY_TOKEN_STR).field(groupByTokenStr);
            CardinalityAggregationBuilder client = AggregationBuilders.cardinality(Constants.CLIENT_STR).field(Constants.SOURCE_ASSET_DOT_ASSETUUID);
            CardinalityAggregationBuilder server = AggregationBuilders.cardinality(Constants.SERVER_STR).field(Constants.DESTINATION_ASSET_DOT_ASSETUUID);
            groupByToken.subAggregation(client);
            groupByToken.subAggregation(server);
        } else if (groupBy.equalsIgnoreCase(Constants.SERVICE_FAMILY_STR)) {
            groupByTokenStr = groupBy + Constants.DOT_STR + Constants.KEYWORD_STRING;
            groupByToken = AggregationBuilders.terms(Constants.SERVICE_APP_FAMILY_TOKEN_STR).field(groupByTokenStr);
            CardinalityAggregationBuilder client = AggregationBuilders.cardinality(Constants.CLIENT_STR).field(Constants.SOURCE_ASSET_DOT_ASSETUUID);
            CardinalityAggregationBuilder server = AggregationBuilders.cardinality(Constants.SERVER_STR).field(Constants.DESTINATION_ASSET_DOT_ASSETUUID);
            groupByToken.subAggregation(client);
            groupByToken.subAggregation(server);
        }else if (groupBy.equalsIgnoreCase(Constants.SERVER_STR)){
            groupByTokenStr = Constants.SERVER_DEFAULT_GROUP_BY_TOKEN_STR;
            groupByToken = AggregationBuilders.terms(Constants.SERVER_DEFAULT_GROUP_BY_TOKEN_STR).field(groupByTokenStr);
            //CardinalityAggregationBuilder client = AggregationBuilders.cardinality("clientAssetStatus").field("sourceAsset.assetStatus");
            TermsAggregationBuilder serverAssetStatus = AggregationBuilders.terms(Constants.SOURCE_ASSET_STR+Constants.DOT_STR+Constants.ASSET_STATUS_STR).field(Constants.SOURCE_ASSET_STR+Constants.DOT_STR+Constants.ASSET_STATUS_STR+Constants.DOT_STR+Constants.KEYWORD_STRING);
            TermsAggregationBuilder clientAssetUUID = AggregationBuilders.terms("sourceAsset.assetUUID").field("sourceAsset.assetUUID");
            SumAggregationBuilder rxPackets = AggregationBuilders.sum(Constants.RXPKTS_STR).field(Constants.RXPKTS_STR);
            SumAggregationBuilder txPackets = AggregationBuilders.sum(Constants.TXPKTS_STR).field(Constants.TXPKTS_STR);
            MinAggregationBuilder fromDate = AggregationBuilders.min(Constants.FROM_DATE_STR).field(Constants.START_TIME_STR);
            MaxAggregationBuilder toDate = AggregationBuilders.max(Constants.TO_DATE_STR).field(Constants.END_TIME_STR);

            clientAssetUUID.size(50000);
            serverAssetStatus.subAggregation(clientAssetUUID);
            groupByToken.subAggregation(fromDate);
            groupByToken.subAggregation(toDate);
            groupByToken.subAggregation(rxPackets);
            groupByToken.subAggregation(txPackets);
            groupByToken.subAggregation(serverAssetStatus);
        }else if (groupBy.equalsIgnoreCase(Constants.CLIENT_STR)){
            groupByTokenStr = Constants.CLIENT_DEFAULT_GROUP_BY_TOKEN_STR;
            groupByToken = AggregationBuilders.terms(Constants.CLIENT_DEFAULT_GROUP_BY_TOKEN_STR).field(groupByTokenStr);
        }

        SumAggregationBuilder rxBytes = AggregationBuilders.sum(Constants.RXBYTES_STR).field(Constants.RXBYTES_STR);
        SumAggregationBuilder txBytes = AggregationBuilders.sum(Constants.TXBYTES_STR).field(Constants.TXBYTES_STR);


        groupByToken.subAggregation(rxBytes);
        groupByToken.subAggregation(txBytes);


        groupByToken.size(esConfig.getGroupByListPageTermsMaxSize());

        return groupByToken;

    }

}
