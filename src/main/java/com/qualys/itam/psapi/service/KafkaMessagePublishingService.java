package com.qualys.itam.psapi.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualys.itam.psapi.callback.QKafkaProducerCallback;
import com.qualys.libraries.mom.QkafkaClient;
import com.qualys.platform.schema.indexing.IndexingEventCreator;
import com.qualys.platform.schema.indexing.event.Document;
import com.qualys.platform.schema.indexing.event.Operation;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
@Service
public class KafkaMessagePublishingService {
    @Value("${itam.topic.indexing:itam-ps-indexing}")
    private String itamIndexingTopic;
    @Getter
    @Value("${itam.doc-type.asset:na}")
    private String assetDocumentType;

    @Autowired
    private ObjectMapper jacksonObjectMapper;
    public void publishUpdateEvent(String index, Object dto, String id, QKafkaProducerCallback callback) {
        if (dto == null) {
            return;
        }
        List<Document> documents = new ArrayList<>();
        String json = this.getJSONString(dto, jacksonObjectMapper);
        if (StringUtils.isNotEmpty(json)) {
            Document document = new Document();
            document.setOperation(Operation.UPDATE);
            document.setIndex(index);
            document.setId(id);
            document.setType(assetDocumentType);
            document.setData(json);
            documents.add(document);
        }
        String indexingEventDocument = IndexingEventCreator.getInstance().getIndexingEventDocument(documents);
        QkafkaClient.getProducer(itamIndexingTopic).send(id, indexingEventDocument, callback);
    }

    public String getJSONString(Object object, ObjectMapper objectMapper) {
        String jsonString = null;

        try {
            jsonString = objectMapper.writeValueAsString(object);

        } catch (IOException e) {
        }
        return jsonString;
    }
}
