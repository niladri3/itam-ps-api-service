package com.qualys.itam.psapi.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualys.itam.kafka.producer.ITAMKafkaProducer;
import com.qualys.itam.kafka.producer.callback.ITAMKafkaProducerCallback;
import com.qualys.itam.ps.common.pojo.AssetFeedbackPojo;
import com.qualys.itam.ps.common.schema.dto.PSAssetDetails;
import com.qualys.itam.service.aop.count.LogMethodCount;
import com.qualys.itam.service.aop.time.LogMethodExecutionTime;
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

    @Autowired
    private ITAMKafkaProducer itamKafkaProducer;

    private static final String PRODUCER_NAME = "itam-asset-feedback";
    private static final String FEEDBACK_TOPIC = "itam-asset-feedback";
    /*@Autowired
    AssetMapperServiceMonitoringConfig monitoringConfig;*/
    @Autowired
    private ObjectMapper objectMapper;

   /* @Autowired
    @Qualifier("ITAMKafkaFeedbackProducerCallback")
    ITAMKafkaProducerCallback callback;*/

    public String publishToTopic(String assetUUID, AssetFeedbackPojo assetFeedbackPojo) throws JsonProcessingException {

        String result = null;
        String parsedString = "";
        if (assetFeedbackPojo != null ) {

            try {

                parsedString = objectMapper.writeValueAsString(assetFeedbackPojo);


                ITAMKafkaFeedbackProducerCallback callback = new ITAMKafkaFeedbackProducerCallback(assetUUID);

                this.itamKafkaProducer.publish(this.PRODUCER_NAME, assetUUID,
                        parsedString, callback);

                log.info("Published feedback asset data to topic: [{}] for assetUUID: [{}]", FEEDBACK_TOPIC, assetUUID);

            }catch (JsonProcessingException jpe){
                result = "Exception occurred while Process object into json " + jpe.getMessage();
            } catch (Exception e) {
                result = "Exception occurred while writing data into topic " + e.getMessage();
                log.error("Error is publishing feedback data to topic [{}] for assetUUID: [{}] :", FEEDBACK_TOPIC,assetUUID,e);
            }
        }
        return result;
    }
}
