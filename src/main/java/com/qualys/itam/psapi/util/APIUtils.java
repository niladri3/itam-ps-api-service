package com.qualys.itam.psapi.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualys.itam.cache.caches.TagCache;
import com.qualys.itam.psapi.model.elasticsearch.TagInfo;
import com.qualys.itam.psapi.service.Constants;
import com.qualys.itam.schema.dto.TagDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Utility class
 */
@Slf4j
@Component
public class APIUtils {

    @Autowired
    TagCache tagCache;

    @Autowired
    private ObjectMapper objectMapper;

    public static final Long DEFAULT_DATE_LONG = new Long(-1);

    public static Long getDate(Long value) {
        if (value == null || value == 0 || value == -1)
            return DEFAULT_DATE_LONG;
        return value;
    }

    public static boolean isEmpty(String value){
        return value==null|| StringUtils.isEmpty(value)||"null".equalsIgnoreCase(value)?true:false;
    }

    public static String checkAndHandleNA(String value) {

        if (Constants.NA_ARTIFACT_VALUE.equals(value)) {
            value = Constants.EMPTY_ARTIFACT_VALUE;
        }
        return value;
    }

    // TODO : Validate pattern ?
    public static String formatDateFromLong(String dateInMillis, String pattern) {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        if (!org.springframework.util.StringUtils.isEmpty(dateInMillis)) {
            Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            c.setTimeInMillis(Long.parseLong(dateInMillis));
            Date d = (Date) c.getTime();
            SimpleDateFormat format = new SimpleDateFormat(pattern);
            String time = format.format(d);
            return time;
        }
        return null;
    }

    public List<TagInfo> getTagDetailsForTagIds(Set<Integer> tgids){

        List<TagInfo> tagInfos = new ArrayList<>();

        if (!tgids.isEmpty()) {

            Set<String> tgIdsString = tgids.stream().map(tgid -> Long.toString(tgid)).collect(Collectors.toSet());
            List<String> rawTagData = tagCache.getMultiple(tgIdsString);

            if (rawTagData != null && !rawTagData.isEmpty()) {
                for (String tagDataString : rawTagData) {
                    try {
                        TagDto tagDto = objectMapper.readValue(tagDataString, TagDto.class);
                        TagInfo tagInfo = new TagInfo();
                        tagInfo.setTagId(tagDto.getTagId());
                        tagInfo.setTagName(tagDto.getName());
                        /*tagInfo.setBackgroundColor(tagDto.getBackgroundColor());
                        tagInfo.setForegroundColor(tagDto.getForegroundColor());*/
                        tagInfos.add(tagInfo);

                    } catch (Exception e) {
                        log.error("Error while getting tag data from cache for tagids [{}] :", tgIdsString, e);

                    }
                }
            }

        }

        return tagInfos;

    }

}
