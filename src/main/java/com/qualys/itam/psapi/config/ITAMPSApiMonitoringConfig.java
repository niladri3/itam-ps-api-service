package com.qualys.itam.psapi.config;

import com.codahale.metrics.health.HealthCheck;
import com.qualys.itam.ps.datastore.config.MonitoringConfig;
import com.qualys.itam.ps.datastore.config.TaggedCounter;
import com.qualys.itam.ps.datastore.config.TaggedTimer;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Timer;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;
import java.util.SortedMap;

/**
 * Created by shinge on 06/08/2018.
 */
@Configuration
@Slf4j
@Data
@EqualsAndHashCode(callSuper = false)
public class ITAMPSApiMonitoringConfig extends MonitoringConfig {


    //TagCounter and Counter for API Hit----------------------------------------------------

    @MetricName(name = "list_api_hit_count")
    public Counter itamPsAssetApiCounter;

    @MetricName(name = "traffic_volume_api_hit_count")
    public Counter trafficVolumeApiCounter;

    @MetricName(name = "traffic_table_api_hit_count")
    public Counter trafficTableApiCounter;

    @MetricName(name = "total_traffic_api_hit_count", tagName = "groupByAttribute")
    public TaggedCounter totalTrafficApiTagCounter;

    @MetricName(name = "network_information_api_hit_count")
    public Counter networkInformationAPiCounter;

    @MetricName(name = "passive_scanner_api_hit_count")
    public Counter passiveScannerApiCounter;

    @MetricName(name = "caps_api_hit_count")
    public Counter capsApiCounter;

    @MetricName(name = "open_ports_api_hit_count")
    public Counter openPortsApiCounter;

    @MetricName(name = "system_information_api_hit_count")
    public Counter systemInformationApiCounter;

    @MetricName(name = "asset_summary_api_hit_count")
    public Counter assetSummaryApiCounter;

    @MetricName(name = "asset_details_api_hit_count")
    public Counter assetDetailsApiCounter;

    @MetricName(name = "count_api_hit_count", tagName = "groupByAttribute")
    public TaggedCounter countApiCounter;

    @MetricName(name = "groupBy_asset_info_api_hit_count", tagName = "groupByAttribute")
    public TaggedCounter groupByAssetInfoCounter;

    @MetricName(name = "submit_feedback_api_count")
    public Counter submitFeedbackApiCounter;

    @MetricName(name = "view_feedback_details_api_count")
    public Counter viewFeedbackDetailsApiCounter;

    @MetricName(name = "get_feedback_status_api_count")
    public Counter getFeedbackStatusApiCounter;

    @MetricName(name = "publish_feedback_to_kafka_count")
    public Counter publishFeedbackToKafkaCounter;

    @MetricName(name = "asset_feedback_message_dropped_count")
    public Counter droppedFeedbackMessageToTopic;

    @MetricName(name = "download_group_by_asset_info_api_count", tagName = "groupByAttribute")
    public TaggedCounter downloadGroupByAssetInfoApiTagCounter;

    @MetricName(name = "download_itam_ps_asset_api_count")
    public Counter downloadItamPsAssetApiCounter;

    //TaggedTimer and Timer for API execution Time

    @MetricName(name = "execution_time_for_list_api_hit_count")
    public Timer itamPsAssetApiTimer;

    @MetricName(name = "execution_time_for_traffic_volume_api", tagName = "groupByAttribute")
    public TaggedTimer trafficVolumeApiTagTimer;

    @MetricName(name = "execution_time_for_traffic_table_api")
    public Timer trafficTableApiTimer;

    @MetricName(name = "execution_time_for_total_traffic_api", tagName = "groupByAttribute")
    public TaggedTimer totalTrafficApiTagTimer;

    @MetricName(name = "execution_time_for_network_information_api")
    public Timer networkInformationApiTimer;

    @MetricName(name = "execution_time_for_passive_scanner_api")
    public Timer passiveScannerApiTimer;

    @MetricName(name = "execution_time_for_caps_api")
    public Timer capsApiTimer;

    @MetricName(name = "execution_time_for_open_ports_api")
    public Timer openPortsApiTimer;

    @MetricName(name = "execution_time_for_system_information_api")
    public Timer systemInformationApiTimer;

    @MetricName(name = "execution_time_for_asset_summary_api")
    public Timer assetSummaryApiTimer;

    @MetricName(name = "execution_time_for_asset_details_api")
    public Timer assetDetailsApiTimer;

    @MetricName(name = "execution_time_for_count_api", tagName = "groupByAttribute")
    public TaggedTimer countApiTagTimer;

    @MetricName(name = "execution_time_for_groupBy_asset_info_api", tagName = "groupByAttribute")
    public TaggedTimer groupByAssetInfoTagTimer;

    @MetricName(name = "execution_time_for_submit_feedback_api_timer")
    public Timer submitFeedbackApiTimer;

    @MetricName(name = "execution_time_for_view_feedback_details_api_count")
    public Timer viewFeedbackDetailsApiTimer;

    @MetricName(name = "execution_time_for_get_feedback_status_api")
    public Timer getFeedbackStatusApiTimer;

    @MetricName(name = "execution_time_for_download_itam_ps_asset_api")
    public Timer downloadItamPsAssetApiTimer;

    @MetricName(name = "execution_time_for_download_group_by_api", tagName = "groupByAttribute")
    public TaggedTimer downloadGroupByInfoAssetApiTagTimer;


    // Timer and TaggedTimer for ELASTICSEARCH read execution time---------------------------------------------------------------------------


    @MetricName(name = "es_execution_time_for_list_api_hit_count")
    public Timer itamPsAssetApiEsTimer;

    @MetricName(name = "es_execution_time_for_traffic_volume_api", tagName = "trafficVolumeApi")
    public TaggedTimer trafficVolumeApiTagEsTimer;

    @MetricName(name = "es_execution_time_for_traffic_table_api")
    public Timer trafficTableApiEsTimer;

    @MetricName(name = "es_execution_time_for_total_traffic_api", tagName = "groupByAttribute")
    public TaggedTimer totalTrafficApiTagEsTimer;


    @MetricName(name = "es_execution_time_for_open_ports_api")
    public Timer openPortsApiEsTimer;


    @MetricName(name = "es_execution_time_for_asset_details_api")
    public Timer assetDetailsApiEsTimer;

    @MetricName(name = "es_execution_time_for_groupBy_asset_info_and_count_api", tagName = "groupByAttribute")
    public TaggedTimer groupByAssetInfoAndCountApiTagEsTimer;

    @MetricName(name = "es_execution_timer_for_inner_hit_method_of_open_port_api")
    public Timer innerHitEsTimer;

    @MetricName(name = "es_processing_timer_for_inner_hit_method_of_open_port_api")
    public Timer innerHitEsProcessingTimer;

    @MetricName(name = "es_processing_time_for_traffic_table_api")
    public Timer esProcessingTimeForTrafficTableTimer;


    // Timer and TaggedTimer for CASSANDRA read execution time--------------------------------------------------------------

    @MetricName(name = "cassandra_execution_time_for_list_api_hit_count")
    public Timer itamPsAssetApiCassTimer;

    @MetricName(name = "cassandra_execution_time_for_traffic_volume_api", tagName = "groupByAttribute")
    public TaggedTimer trafficVolumeApiTagCassTimer;

    @MetricName(name = "cassandra_execution_time_for_traffic_table_api")
    public Timer trafficTableApiCassTimer;

    @MetricName(name = "cassandra_execution_time_for_total_traffic_api", tagName = "groupByAttribute")
    public TaggedTimer totalTrafficApiTagCassTimer;


    @MetricName(name = "cassandra_execution_time_for_open_ports_api")
    public Timer openPortsApiCassTimer;

    @MetricName(name = "cassandra_execution_time_for_network_information_api")
    public Timer networkInformationApiCassTimer;

    @MetricName(name = "cassandra_execution_time_for_passive_scanner_api")
    public Timer passiveScannerApiCassTimer;

    @MetricName(name = "cassandra_execution_time_for_caps_api")
    public Timer capsApiCassTimer;

    @MetricName(name = "cassandra_execution_time_for_system_information_api")
    public Timer systemInformationApiCassTimer;

    @MetricName(name = "cassandra_execution_time_for_asset_summary_api")
    public Timer assetSummaryApiCassTimer;

    @MetricName(name = "cassandra_execution_time_for_asset_details_api")
    public Timer assetDetailsApiCassTimer;

    @MetricName(name = "cassandra_execution_time_for_count_api", tagName = "groupByAttribute")
    public TaggedTimer countApiTagCassTimer;

    @MetricName(name = "cassandra_execution_time_for_groupBy_asset_info_api", tagName = "groupByAttribute")
    public TaggedTimer groupByAssetInfoTagCassTimer;


    // Timer and TaggedTimer for CACHE read execution time--------------------------------------------------------------
    @MetricName(name = "cache_execution_time_for_group_by_asset_info_api", tagName = "groupByAttribute")
    public TaggedTimer groupByAssetInfoTagCacheTimer;

    // ES EXCEPTION , CASSANDRA EXCEPTION, CACHE EXCEPTION , Tagged Counter and Counter

    @MetricName(name = "es_execution_exception_tagged_count", tagName = "groupByAttribute")
    public TaggedCounter esExceptionTagCounter;

    @MetricName(name = "es_execution_exception_count")
    public Counter esExceptionCounter;

    @MetricName(name = "cass_execution_exception_tagged_count", tagName = "methodName")
    public TaggedCounter cassExceptionTagCounter;


    @MetricName(name = "cache_execution_exception_tagged_count", tagName = "groupByAttribute")
    public TaggedCounter cacheExceptionTagCounter;

    @MetricName(name = "cache_execution_exception_count")
    public Counter cacheExceptionCounter;

    //Portal API Service exception
    @MetricName(name = "portal_bo_api_execution_exception_count")
    public Counter portalBoApiExecExcepionCount;

    // Timer and Tagged Timer of ProcessingTime for ES -----------------------------------------------
    @MetricName(name = "es_processing_timer", tagName = "groupByAttribute")
    public TaggedTimer esProcessingTagTimer;

    @MetricName(name = "asset_indexing_events_dropped_total")
    public Counter droppedMessagesIndexingTopic;
    @MetricName(name = "asset_indexing_events_total")
    public Counter sentMessagesIndexingTopic;
    @MetricName(name = "asset_activated_total")
    public Counter totalNumberOfAssetsActivated;
    @MetricName(name = "asset_activated_failed_total")
    public Counter totalNumberOfAssetsActivationFailed;

    /**
     * Traffic service metrics
     */

    //Counter and TaggedCounter on API level-------------------------------------------

    @MetricName(name = "list_api_hit_count")
    public Counter listApiCounter;

    @MetricName(name = "traffic_details_api_hit_count")
    public Counter trafficDetailsApiCounter;

    @MetricName(name = "active_asset_api_hit_count")
    public Counter activeAssetApiCounter;

    @MetricName(name = "unique_asset_api_hit_count", tagName = "groupByAttribute")
    public TaggedCounter totalUniqueAssetApiTagCounter;

    @MetricName(name = "groupBy_count_api_hit_count", tagName = "groupByAttribute")
    public TaggedCounter groupByCountApiTagCounter;

    @MetricName(name = "groupBy_api_hit_count", tagName = "groupByAttribute")
    public TaggedCounter groupByApiTagCounter;

    @MetricName(name = "serviceFamily_api_hit_count", tagName = "groupByAttribute")
    public TaggedCounter serviceFamilyApiTagCounter;

    //TaggedTimer and Timer On API Level----------------------------------------------------------------

    @MetricName(name = "execution_time_for_groupBy_count_api", tagName = "groupByAttribute")
    public TaggedTimer groupByCountApiTagTimer;

    @MetricName(name = "execution_time_for_groupBy_api", tagName = "groupByAttribute")
    public TaggedTimer groupByApiTagTimer;

    @MetricName(name = "execution_time_for_service_family_api", tagName = "groupByAttribute")
    public TaggedTimer serviceFamilyApiTagTimer;

    @MetricName(name = "execution_time_for_list_api")
    public Timer listApiTimer;

    @MetricName(name = "execution_time_for_traffic_details_api")
    public Timer trafficDetailsApiTimer;

    @MetricName(name = "execution_time_for_traffic_volume_api")
    public Timer trafficVolumeApiTimer;

    @MetricName(name = "execution_time_for_unique_assets_api", tagName = "groupByAttribute")
    public TaggedTimer totalUniqueAssetsApiTagTimer;

    @MetricName(name = "execution_time_for_active_asset_api")
    public Timer activeAssetApiTimer;

    //TaggedTimer and Timer for Es Execution Level

    @MetricName(name = "es_read_time_for_groupBy_count_api", tagName = "groupByAttribute")
    public TaggedTimer groupByCountApiTagEsTimer;

    @MetricName(name = "es_read_time_for_groupBy_api", tagName = "groupByAttribute")
    public TaggedTimer groupByApiTagEsTimer;

    @MetricName(name = "es_execution_time_for_service_family_api", tagName = "groupByAttribute")
    public TaggedTimer serviceFamilyApiTagEsTimer;

    @MetricName(name = "es_execution_time_for_list_api")
    public Timer listApiEsTimer;

    @MetricName(name = "es_execution_time_for_traffic_details_api")
    public Timer trafficDetailsApiEsTimer;

    @MetricName(name = "es_execution_time_for_traffic_volume_api")
    public Timer trafficVolumeApiEsTimer;

    @MetricName(name = "es_execution_time_for_unique_assets_api", tagName = "groupByAttribute")
    public TaggedTimer totalUniqueAssetsApiTagEsTimer;


    //ElasticSearch Exception Counter

    @MetricName(name = "es_query_execution_exception_counter", tagName = "methodName")
    public TaggedCounter esExecutionExceptionTagCounter;

    public ITAMPSApiMonitoringConfig() {
    }

    private SortedMap<String, HealthCheck.Result> results;


    @PostConstruct
    private void initServiceMetrics() {
        this.initialize(this.getClass().getFields());

    }

}
