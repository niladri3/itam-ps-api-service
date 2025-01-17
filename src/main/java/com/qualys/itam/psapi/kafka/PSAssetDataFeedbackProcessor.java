package com.qualys.itam.psapi.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualys.itam.ps.common.pojo.AssetFeedbackPojo;
import com.qualys.itam.psapi.callback.ITAMKafkaFeedbackProducerCallback;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.libraries.mom.QkafkaClient;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

@Component
@Qualifier("PSReconciledDataProcessor")
@Slf4j
@Data
public class PSAssetDataFeedbackProcessor {

    private static final String FEEDBACK_TOPIC = "itam-asset-feedback";

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;


    public String publishToTopic(String assetUUID, AssetFeedbackPojo assetFeedbackPojo) {

        String result = null;
        String parsedString = "";
        if (assetFeedbackPojo != null) {

            try {

                parsedString = objectMapper.writeValueAsString(assetFeedbackPojo);
                log.info("Publishing feedback   [{}]  for asset [{}] to kafka topic  [{}]", parsedString, assetUUID, FEEDBACK_TOPIC);
                ITAMKafkaFeedbackProducerCallback callback = new ITAMKafkaFeedbackProducerCallback(assetUUID, monitoringConfig.droppedFeedbackMessageToTopic);
                QkafkaClient.getProducer(FEEDBACK_TOPIC).send(assetUUID, parsedString, callback);
                monitoringConfig.getPublishFeedbackToKafkaCounter().increment();
                log.info("Published feedback asset data to topic: [{}] for assetUUID: [{}]", FEEDBACK_TOPIC, assetUUID);

            } catch (JsonProcessingException jpe) {
                result = "Exception occurred while Process object into json " + jpe.getMessage();
            } catch (Exception e) {
                result = "Exception occurred while writing data into topic " + e.getMessage();
                log.error("Error is publishing feedback data to topic [{}] for assetUUID: [{}] , Error Message: [{}]:", FEEDBACK_TOPIC, assetUUID, e.getMessage(), e);
            }
        }
        return result;
    }
}
