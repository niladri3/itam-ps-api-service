package com.qualys.itam.psapi.callback;

import com.qualys.itam.ps.common.cache.caches.AssetFeedbackCache;
import com.qualys.itam.ps.common.pojo.FeedbackStatus;
import com.qualys.itam.psapi.service.AssetFeedbackService;
import com.qualys.libraries.mom.kafka.producer.ProducerCallback;
import io.micrometer.core.instrument.Counter;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

@Component
@Scope("prototype")
@Slf4j
public class ITAMKafkaFeedbackProducerCallback extends ProducerCallback {


    @Autowired
    private AssetFeedbackService assetFeedbackService;

    String assetUUID;

    public Counter counter;

    public ITAMKafkaFeedbackProducerCallback(String assetUUID, Counter counter) {
        this.assetUUID = assetUUID;
        this.counter = counter;
    }


    @Autowired
    private AssetFeedbackCache assetFeedbackCache;

    public void onCompletion(RecordMetadata metadata, Exception exception) {
        if (exception != null) {
            log.error("Error in sending message to Kafka broker : " + exception.getMessage() + " ::::: " + this.getRecord().key() + " ::::: " + this.getRecord().value(), exception);
            assetFeedbackService.updatingFeedbackWithRetryMechnism(assetUUID, FeedbackStatus.FAILED.toString());
            if (null != counter) {
                counter.increment();
            }

        }

        if (metadata != null) {
            log.debug("Kafka message sent to [{}]", new Object[]{this.getRecord().key(), metadata.partition(), metadata.offset()});
        }

    }
}
