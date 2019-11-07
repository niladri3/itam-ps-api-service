package com.qualys.itam.psapi.elasticsearch.transformer;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualys.itam.cache.caches.TagCache;
import com.qualys.itam.psapi.elasticsearch.transformer.entity.TransformableEntity;
import com.qualys.itam.psapi.elasticsearch.transformer.impl.TagTransformerImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Created by dkumar on 11/05/2019(mm-dd-yyyy).
 */

@Component
public class TransformerFactory {
    @Autowired
    private TagCache tagCache;
    @Autowired
    private ObjectMapper objectMapper;

    public <T extends TransformableEntity> Transformer<T> getGroupResultTransformer(String fieldName) {
        switch (fieldName) {
            case "tag.name":
            case "asset.tag.name":
            case "tags.name":
            case "asset.tag":
                case "tagIds":
                return new TagTransformerImpl<T>(tagCache,objectMapper);
          }

        return null;
    }

}

