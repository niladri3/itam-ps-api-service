package com.qualys.itam.psapi.kafka;

import com.qualys.libraries.mom.kafka.producer.ProducerCallback;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

@Component
@Scope("prototype")
public class AssetDataMigrationToGRCProducerCallback extends ProducerCallback {
    private static final Logger log = LoggerFactory.getLogger(AssetDataMigrationToGRCProducerCallback.class);

    String assetUUID;

    public AssetDataMigrationToGRCProducerCallback(String assetUUID){
        this.assetUUID = assetUUID;
    }



    public void onCompletion(RecordMetadata metadata, Exception exception) {
        if (exception != null) {
            log.error("Error in sending message to Kafka broker : " + exception.getMessage() + " ::::: " + this.getRecord().key() + " ::::: " + this.getRecord().value(), exception);
        }

        if (metadata != null) {
            log.debug("Kafka message sent to [{}]", new Object[]{this.getRecord().key(), metadata.partition(), metadata.offset()});
        }

    }
}
