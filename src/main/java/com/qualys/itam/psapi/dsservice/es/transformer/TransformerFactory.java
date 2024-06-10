package com.qualys.itam.psapi.dsservice.es.transformer;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.dsservice.es.transformer.entity.TransformableEntity;
import com.qualys.itam.psapi.dsservice.es.transformer.impl.TagTransformerImpl;
import com.qualys.itam.psapi.provider.TagMetadataProvider;
import com.qualys.itam.psapi.provider.cache.TagCacheV2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Created by dkumar on 11/05/2020(mm-dd-yyyy).
 */

@Component
public class TransformerFactory {

    @Autowired
    private TagCacheV2 tagCacheV2;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private TagMetadataProvider tagMetadataProvider;

    @Autowired
    private ElasticSearchConfig elasticSearchConfig;

    public <T extends TransformableEntity> TagTransformerImpl<T> getGroupResultTransformer(String fieldName) {
        switch (fieldName) {
            case "tagIds.name":
            case "asset.tag.name":
            case "tags.name":
            case "destinationAsset.tagIds":
            case "sourceAsset.tagIds":
                return new TagTransformerImpl<T>(tagCacheV2, objectMapper, tagMetadataProvider, elasticSearchConfig);
        }

        return null;
    }

}

