package com.qualys.itam.psapi.config;

import com.codahale.metrics.Meter;
import com.codahale.metrics.Timer;
import com.codahale.metrics.health.HealthCheck;
import com.qualys.itam.service.monitoring.MonitoringConfig;
import com.qualys.itam.service.monitoring.MonitoringConstants;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import javax.annotation.PostConstruct;
import java.util.SortedMap;

/**
 * Created by shinge on 06/08/2018.
 */
@Configuration
@Slf4j
public class ITAMPSApiMonitoringConfig extends MonitoringConfig {

    private static final String SERVICE_SPECIFIC_METRIC_PREFIX = "ps.api";
    private static final String ASSET_METRIC_PREFIX = "asset";

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "data.meter")
    @Getter
    public Meter assetDataMeter;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "data.timer")
    @Getter
    public Timer assetDataTimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "count.meter")
    @Getter
    public Meter assetCountAPIMeter;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "count.timer")
    @Getter
    public Timer assetCountAPITimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "groupby.meter")
    @Getter
    public Meter assetGroupByMeter;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "groupby.timer")
    @Getter
    public Timer assetGroupByTimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "data.download.meter")
    @Getter
    public Meter assetDataDownloadMeter;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "data.download.timer")
    @Getter
    public Timer assetDataDownloadTimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "groupby.download.meter")
    @Getter
    public Meter assetGroupByDownloadMeter;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "groupby.download.timer")
    @Getter
    public Timer assetGroupByDownloadTimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "summary.meter")
    @Getter
    public Meter assetSummaryAPIMeter;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "summary.timer")
    @Getter
    public Timer assetSummaryAPITimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "systeminfo.meter")
    @Getter
    public Meter assetSystemInfoAPIMeter;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "systeminfo.timer")
    @Getter
    public Timer assetSystemInfoTimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "networkinfo.meter")
    @Getter
    public Meter assetNetworkInfoAPIMeter;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "networkinfo.timer")
    @Getter
    public Timer assetNetworkInfoTimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "openports.meter")
    @Getter
    public Meter assetOpenPortsAPIMeter;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "openports.timer")
    @Getter
    public Timer assetOpenPortsAPITimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "trafficvolume.meter")
    @Getter
    public Meter assetTrafficVolumeAPIMeter;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "trafficvolume.timer")
    @Getter
    public Timer assetTrafficVolumeAPITimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "traffictable.meter")
    @Getter
    public Meter assetTrafficTableAPIMeter;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "traffictable.timer")
    @Getter
    public Timer assetTrafficTableAPITimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "scannerinfo.meter")
    @Getter
    public Meter assetScannerInfoAPIMeter;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "scannerinfo.timer")
    @Getter
    public Timer assetScannerInfoAPITimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + "cassandra" + MonitoringConstants.NAME_SEPARATOR
            + MonitoringConstants.EXCEPTION_READ + MonitoringConstants.NAME_SEPARATOR + "meter")
    @Getter
    public Meter cassandraReadExceptionMeter;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + "elasticSearch" + MonitoringConstants.NAME_SEPARATOR
            + MonitoringConstants.EXCEPTION_READ + MonitoringConstants.NAME_SEPARATOR + "meter")
    @Getter
    public Meter esReadExceptionMeter;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + "cache" + MonitoringConstants.NAME_SEPARATOR
            + MonitoringConstants.EXCEPTION_READ + MonitoringConstants.NAME_SEPARATOR + "meter")
    @Getter
    public Meter cacheReadExceptionMeter;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "ESItamPSAsset.timer")
    @Getter
    public Timer esItamPSAssetTimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "CassItamPSAsset.timer")
    @Getter
    public Timer cassItamPSAssetTimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "ESCount.timer")
    @Getter
    public Timer esItamPSAssetCountTimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "ESGroupByPSAssetInfo.timer")
    @Getter
    public Timer esGroupByPSAssetInfoTimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "CatalogCacheGroupByPSAssetInfo.timer")
    @Getter
    public Timer catalogCacheGroupByPSAssetInfoTimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "ESInnerHitsOpenPorts.timer")
    @Getter
    public Timer esInnerHitsOpenPostsTimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "ESTrafficVolume.timer")
    @Getter
    public Timer esTrafficVolumeTimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "ESTrafficTable.timer")
    @Getter
    public Timer esTrafficTableTimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "CassTrafficTable.timer")
    @Getter
    public Timer cassTrafficTableTimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "ESToalTraffic.timer")
    @Getter
    public Timer esTotalTrafficTimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "groupbyopenPorts.timer")
    @Getter
    public Timer esAssetGroupByOpenPortsAPITimer;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "feedback.meter")
    @Getter
    public Meter assetFeedbackMeter;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "assetFeedbackReceived.meter")
    @Getter
    public Meter assetFeedbackReceivedMeter;

    @MetricName(MonitoringConstants.METRIC_PREFIX + SERVICE_SPECIFIC_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR
            + ASSET_METRIC_PREFIX + MonitoringConstants.NAME_SEPARATOR + "assetFeedbackSubmit.meter")
    @Getter
    public Meter assetFeedbackSubmitMeter;

    public ITAMPSApiMonitoringConfig() {
    }
    private SortedMap<String, HealthCheck.Result> results;


    @PostConstruct
    private void initServiceMetrics() {
        this.initialize(this.getClass().getFields());

    }

}
