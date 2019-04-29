package com.qualys.itam.psapi.kafka;

import com.codahale.metrics.Meter;
import com.qualys.itam.kafka.producer.callback.ITAMKafkaProducerCallback;
import com.qualys.itam.ps.common.cache.caches.AssetFeedbackCache;
import com.qualys.itam.ps.common.pojo.FeedbackStatus;
import com.qualys.itam.psapi.service.Constants;
import com.qualys.itam.psapi.service.util.AssetFeedbackUtils;
import com.qualys.libraries.mom.kafka.producer.ProducerCallback;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

@Component
@Scope("prototype")
public class ITAMKafkaFeedbackProducerCallback extends ProducerCallback {
    private static final Logger log = LoggerFactory.getLogger(ITAMKafkaProducerCallback.class);

    @Autowired
    private AssetFeedbackUtils assetFeedbackUtils;

    /*Meter meter;
    @Autowired
    public ITAMKafkaFeedbackProducerCallback(Meter meter) {
        this.meter = meter;
    }*/

    String assetUUID;

    public ITAMKafkaFeedbackProducerCallback(String assetUUID){
        this.assetUUID = assetUUID;
    }


    @Autowired
    private AssetFeedbackCache assetFeedbackCache;

    public void onCompletion(RecordMetadata metadata, Exception exception) {
        if (exception != null) {
            log.error("Error in sending message to Kafka broker : " + exception.getMessage() + " ::::: " + this.getRecord().key() + " ::::: " + this.getRecord().value(), exception);
            assetFeedbackUtils.updatingFeedbackWithRetryMechnism(assetUUID, FeedbackStatus.FAILED.toString());
           // this.meter.mark();

        }

        if (metadata != null) {
            log.debug("Kafka message sent to [{}]", new Object[]{this.getRecord().key(), metadata.partition(), metadata.offset()});
        }

    }
}
