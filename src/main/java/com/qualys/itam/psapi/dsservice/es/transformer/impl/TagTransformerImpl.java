package com.qualys.itam.psapi.dsservice.es.transformer.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.dsservice.es.transformer.Transformer;
import com.qualys.itam.psapi.dsservice.es.transformer.entity.TransformableEntity;
import com.qualys.itam.psapi.elasticsearch.response.SubGroupByResponseEntry;
import com.qualys.itam.psapi.provider.TagMetadataProvider;
import com.qualys.itam.psapi.provider.cache.TagCacheV2;
import com.qualys.itam.psapi.response.ElasticResult;
import com.qualys.itam.psapi.response.GenericGroupByIdResponseEntry;
import com.qualys.itam.psapi.response.TagMetadata;
import com.qualys.itam.psapi.response.TrafficGrpByResponse;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Created by dkumar on 11/05/2020(mm-dd-yyyy).
 */

@RequiredArgsConstructor
@Slf4j
public class TagTransformerImpl<T extends TransformableEntity> implements Transformer<T> {

    @NonNull
    private TagCacheV2 tagCacheV2;

    @NonNull
    private ObjectMapper objectMapper;

    @NonNull
    private TagMetadataProvider tagMetadataProvider;

    @NonNull
    private ElasticSearchConfig elasticSearchConfig;

    private String fromField = "tagIds";
    private String toField = "tagIds";


    @Override
    public String decorateGroupByField(String field) {
        if (fromField.equals(field)) {
            return toField;
        }

        return field;

    }

    @Override
    public T transformResult(T tranformable) {

        if (tranformable instanceof TrafficGrpByResponse) {
            TrafficGrpByResponse groupResult = (TrafficGrpByResponse) tranformable;
            List<GenericGroupByIdResponseEntry> grpByEntries = groupResult.getGenericGroupByIdResponseEntries();

            Set<String> tgIds = new LinkedHashSet<>();

            populateIdsFromEntries(tgIds, grpByEntries);

            if (!tgIds.isEmpty()) {
                // List<String> rawTagData = tagCache.getMultiple(tgIds);
                Map<String, String> tagsIdNameMap = new HashMap<>();
                Set<String> tagsNotFoundInCache = new HashSet<>();
                /** fetch tag data from cache. **/
                fetchTagFromTagCache(tgIds, tagsIdNameMap, tagsNotFoundInCache);
                /** fetch tag data from grc for tags data nor present in cache. **/
                if (tagsNotFoundInCache != null && tagsNotFoundInCache.size() > 0) {
                    List<TagMetadata> tagMetadataList = tagMetadataProvider.fetchTagMetadataFromGRC(tagsNotFoundInCache);
                    putTagDataIntoTagCache(tagMetadataList);
                }
                List<String> rawTagData = new ArrayList<>();
                if (rawTagData != null) {
                    log.info("rawTagData from cache is [{}] for tagIds [{}] ", rawTagData, tgIds);
                    //Map tagIdNameMap = populateTagIdNameMap(rawTagData, tgIds);
                    transformITAMGrpByResponse(groupResult, tagsIdNameMap);
                }

            }

            return (T) groupResult;
        } else if (tranformable instanceof ElasticResult) {

            ElasticResult elasticResult = transformElasticSearchResult((ElasticResult) tranformable);
            return (T) elasticResult;
        }

        return null;
    }

    private void putTagDataIntoTagCache(List<TagMetadata> tagMetadataList) {
        try {
            for (TagMetadata tagMetadata : tagMetadataList) {
                tagCacheV2.put(tagMetadata.getTagId(), tagMetadata.getTagName(), elasticSearchConfig.getTagIdNameTtl());
            }
        } catch (Exception e) {
            log.error("Error occurred while putting tag data in tag cache, Error Message: [{}] : ", e.getMessage(), e);
        }
    }

    private ElasticResult transformElasticSearchResult(ElasticResult groupResult) {
        Map<String, Long> countMap = groupResult.getCount();
        if (countMap != null) {
            Set<String> tgIds = new LinkedHashSet<>();
            tgIds.addAll(countMap.keySet());
            if (tgIds != null && !tgIds.isEmpty()) {

                //List<String> rawTagData = tagCache.getMultiple(tgIds);
                Map<String, String> tagsIdNameMap = new HashMap<>();
                Set<String> tagsNotFoundInCache = new HashSet<>();

                fetchTagFromTagCache(tgIds, tagsIdNameMap, tagsNotFoundInCache);

                if (tagsNotFoundInCache != null && tagsNotFoundInCache.size() > 0) {
                    List<TagMetadata> tagMetadataList = tagMetadataProvider.fetchTagMetadataFromGRC(tagsNotFoundInCache);
                    prepareTagIdNameMap(tagsIdNameMap, tagMetadataList);
                    putTagDataIntoTagCache(tagMetadataList);
                }

                log.info(" ES tagId name  map from cache is [{}] for tagIds [{}] ", tagsIdNameMap, tgIds);
                if (tagsIdNameMap != null && tagsIdNameMap.size() > 0) {
                    //Map tagIdNameMap = populateTagIdNameMap(rawTagData, tgIds);
                    for (String key : tgIds) {
                        Object tagName = tagsIdNameMap.get(key);
                        Long count = countMap.get(key);
                        countMap.remove(key);
                        if (tagName != null) {
                            countMap.put(tagName.toString(), count);
                        }
                    }
                } else {
                    log.warn("Could not find data in cache for tagIds [{}]", tgIds);
                }
            }

        }


        return groupResult;

    }

    private void prepareTagIdNameMap(Map<String, String> tagsIdNameMap, List<TagMetadata> tagMetadataList) {
        for (TagMetadata tagMetadata : tagMetadataList) {
            try {
                tagsIdNameMap.put(tagMetadata.getTagId(), tagMetadata.getTagName());
            } catch (Exception e) {
                log.error("Error occurred while putting tag data in map for key [{}] and value [{}] , Error Message: [{}], Error : ", tagMetadata.getTagId(), tagMetadata.getTagName(), e.getMessage(), e);
            }
        }
    }

    private void fetchTagFromTagCache(Set<String> tgIds, Map<String, String> tagsIdNameMap, Set<String> tagsNotFoundInCache) {
        for (String tagId : tgIds) {
            String tagName = tagCacheV2.get(tagId);
            if (tagName == null) {
                tagsNotFoundInCache.add(tagId);
            }
            if (tagName != null) {
                tagsIdNameMap.put(tagId, tagName);
            }
        }
    }


    private TrafficGrpByResponse transformITAMGrpByResponse(TrafficGrpByResponse itamGrpByResponse, Map tagIdNameMap) {
        List<GenericGroupByIdResponseEntry> grpByEntries = itamGrpByResponse.getGenericGroupByIdResponseEntries();


        for (GenericGroupByIdResponseEntry entry : grpByEntries) {
            if (entry.getFields() instanceof Map) {
                Object tagId = ((Map) entry.getFields()).get(toField);
                if (tagId != null) {
                    Object tagName = tagIdNameMap.get(tagId);
                    ((Map) entry.getFields()).remove(toField);
                    ((Map) entry.getFields()).put(fromField, tagName);
                }
            }

            List<SubGroupByResponseEntry> subEntries = entry.getSubFields();

            if (subEntries != null && !subEntries.isEmpty())
                transFormSubGrpFields(subEntries, tagIdNameMap);

        }


        return itamGrpByResponse;
    }


    private void populateIdsFromSubEntries(Set<String> tagIds, List<SubGroupByResponseEntry> subEntries) {
        for (SubGroupByResponseEntry entry : subEntries) {
            if (entry.getFields() instanceof Map) {
                Object tagId = ((Map) entry.getFields()).get(toField);
                if (tagId != null)
                    tagIds.add(tagId.toString());
            }
            List<SubGroupByResponseEntry> subSubEntries = entry.getSubFields();

            if (subEntries != null && !subEntries.isEmpty())
                populateIdsFromSubEntries(tagIds, subSubEntries);


        }


    }

    private void populateIdsFromEntries(Set<String> tagIds, List<GenericGroupByIdResponseEntry> grpByEntries) {

        for (GenericGroupByIdResponseEntry entry : grpByEntries) {
            if (entry.getFields() instanceof Map) {
                Object tagId = ((Map) entry.getFields()).get(toField);
                if (tagId != null)
                    tagIds.add(tagId.toString());
            }

            List<SubGroupByResponseEntry> subEntries = entry.getSubFields();

            if (subEntries != null && !subEntries.isEmpty())
                populateIdsFromSubEntries(tagIds, subEntries);

        }

    }

    private void transFormSubGrpFields(List<SubGroupByResponseEntry> subEntries, Map tagIdNameMap) {
        for (SubGroupByResponseEntry entry : subEntries) {
            if (entry.getFields() instanceof Map) {
                Object tagId = ((Map) entry.getFields()).get(toField);
                if (tagId != null) {
                    Object tagname = tagIdNameMap.get(tagId);
                    ((Map) entry.getFields()).remove(toField);
                    ((Map) entry.getFields()).put(fromField, tagname.toString());
                }
            }
            List<SubGroupByResponseEntry> subSubEntries = entry.getSubFields();

            if (subEntries != null && !subEntries.isEmpty())
                transFormSubGrpFields(subSubEntries, tagIdNameMap);


        }


    }
}
