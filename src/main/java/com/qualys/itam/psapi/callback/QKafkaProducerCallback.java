package com.qualys.itam.psapi.callback;

import com.qualys.common.logging.service.LoggingService;
import com.qualys.libraries.mom.kafka.producer.ProducerCallback;
import io.micrometer.core.instrument.Counter;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

/**
 * Created by sambhore on 7/12/2017.
 */
@Slf4j
@Component
@Scope("prototype")
public class QKafkaProducerCallback extends ProducerCallback {
    Counter sentMessagesCounter;
    Counter droppedMessagesCounter;

    public QKafkaProducerCallback() {
    }

    @Autowired
    public QKafkaProducerCallback(Counter droppedMessages) {
        this.droppedMessagesCounter = droppedMessages;
    }

    @Autowired
    public QKafkaProducerCallback(Counter sentMessages, Counter droppedMessages) {
        this.sentMessagesCounter = sentMessages;
        this.droppedMessagesCounter = droppedMessages;
    }

    @Override
    public void onCompletion(RecordMetadata metadata, Exception exception) {
        if (exception != null) {
            if (droppedMessagesCounter != null)
                droppedMessagesCounter.increment();
            log.error("Error in sending message to Kafka broker : " + exception.getMessage() + " ::::: " + this.getRecord().key() + " ::::: " + this.getRecord().value(), exception);
        } else if (metadata != null) {
            log.debug("Kafka message sent to [{}]", new Object[]{this.getRecord().key(), metadata.partition(), metadata.offset()});
        }

    }
}
