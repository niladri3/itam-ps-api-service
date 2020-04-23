package com.qualys.itam.psapi.elasticsearch.transformer.impl;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.qualys.itam.cache.caches.TagCache;
import com.qualys.itam.psapi.elasticsearch.response.ElasticResult;
import com.qualys.itam.psapi.elasticsearch.response.SubGroupByResponseEntry;
import com.qualys.itam.psapi.elasticsearch.transformer.Transformer;
import com.qualys.itam.psapi.elasticsearch.transformer.entity.TransformableEntity;
import com.qualys.itam.psapi.response.GenericGroupByIdResponseEntry;
import com.qualys.itam.psapi.response.ITAMGrpByResponse;
import com.qualys.itam.schema.dto.TagDto;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.*;

/**
 * Created by dkumar on 11/05/2019(mm-dd-yyyy).
 */

@RequiredArgsConstructor
@Slf4j
public class TagTransformerImpl<T extends TransformableEntity> implements Transformer<T> {


    @NonNull
    private TagCache tagCache;
    @NonNull
    private ObjectMapper objectMapper;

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

        if (tranformable instanceof ITAMGrpByResponse) {
            ITAMGrpByResponse groupResult = (ITAMGrpByResponse) tranformable;
            List<GenericGroupByIdResponseEntry> grpByEntries = groupResult.getGenericGroupByIdResponseEntries();

            Set<String> tgIds=new LinkedHashSet<>();

            populateIdsFromEntries(tgIds, grpByEntries);

            if (!tgIds.isEmpty()) {
                List<String> rawTagData = tagCache.getMultiple(tgIds);
                if (rawTagData != null) {
                    log.info("rawTagData from cache is [{}] for tagIds [{}] ",rawTagData,tgIds);
                    Map tagIdNameMap = populateTagIdNameMap(rawTagData);
                    transformITAMGrpByResponse(groupResult, tagIdNameMap);
                }

            }

            return (T) groupResult;
        } else if (tranformable instanceof ElasticResult) {

            ElasticResult elasticResult=transformElasticSearchResult((ElasticResult) tranformable);
            return (T) elasticResult;
        }

        return null;
    }

    private ElasticResult transformElasticSearchResult(ElasticResult groupResult) {
        Map<String,Long>  countMap= groupResult.getCount();
        if (countMap != null) {
            Set<String> tgIds=new LinkedHashSet<>();
            tgIds.addAll(countMap.keySet());
            if (tgIds != null && !tgIds.isEmpty()) {
                List<String> rawTagData = tagCache.getMultiple(tgIds);
                log.info(" ES rawTagData from cache is [{}] for tagIds [{}] ",rawTagData,tgIds);
                if(rawTagData != null) {
                    Map tagIdNameMap = populateTagIdNameMap(rawTagData);
                    for (String key : tgIds) {
                        Object tagName = tagIdNameMap.get(key);
                        Long count = countMap.get(key);
                        countMap.remove(key);
                        if (tagName != null) {
                            countMap.put(tagName.toString(), count);
                        }
                    }
                }else{
                    log.warn("Could not find data in cache for tagIds [{}]",tgIds);
                }
            }

        }


        return groupResult;

    }


    private ITAMGrpByResponse transformITAMGrpByResponse(ITAMGrpByResponse itamGrpByResponse, Map tagIdNameMap) {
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

    private Map populateTagIdNameMap(List<String> rawTagData) {
        HashMap<String, String> tagIdNameMap = new HashMap<>();


        for (String tagDataString : rawTagData) {
            try {
                TagDto tagDto = objectMapper.readValue(tagDataString, TagDto.class);

                tagIdNameMap.put(tagDto.getTagId() + "", tagDto.getName());
            } catch (IOException e) {
                log.error("Error while parsing tag data [{}] from cache",tagDataString,e);
            } catch (Exception e) {
                log.error("Error while parsing tag data [{}] from cache",tagDataString,e);
            }
        }

        return tagIdNameMap;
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
