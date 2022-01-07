package com.qualys.itam.psapi.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualys.itam.kafka.producer.ITAMKafkaProducer;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.platform.schema.protobuf.proto.singleFeedSchema.AssetChangeEventProto;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;


@Component
@Qualifier("PSAssetDataMigrationToGRCProcessor")
@Slf4j
@Data
public class PsAssetDataMigrationToGRCProcessor {

    @Autowired
    private ITAMKafkaProducer itamKafkaProducer;

    private static final String PRODUCER_NAME = "passive-scanner-asset-feed-itam-ps-api";
    private static final String ASSET_MIGRATION_TOPIC = "passive-scanner-asset-feed";

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;


    public String publishToTopic(String assetUUID, AssetChangeEventProto.AssetChangeEvent assetProto) throws JsonProcessingException {

        String result = null;
        String parsedString = "";
        if (assetProto != null ) {

            try {
                log.info("Publishing asset migration data for customer [{}] and  eventUUID [{}]  for asset [{}] to kafka topic  [{}]", assetProto.getCustomerUuid(),assetProto.getEventUuid(), assetUUID, ASSET_MIGRATION_TOPIC);
                AssetDataMigrationToGRCProducerCallback callback = new AssetDataMigrationToGRCProducerCallback(assetUUID);

                this.itamKafkaProducer.publish(this.PRODUCER_NAME, assetUUID,
                        assetProto, callback);
                monitoringConfig.getPublishFeedbackToKafkaCounter().increment();
                log.debug("Published migration asset data to topic: [{}] for assetUUID: [{}]", ASSET_MIGRATION_TOPIC, assetUUID);

            } catch (Exception e) {
                result = "Exception occurred while writing data into topic " + e.getMessage();
                log.error("Error is publishing asset migration data to topic [{}] for assetUUID: [{}] :", ASSET_MIGRATION_TOPIC,assetUUID,e);
            }
        }
        return result;
    }
}
