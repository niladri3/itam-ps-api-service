package com.qualys.itam.psapi.provider;

import com.google.protobuf.ServiceException;
import com.qualys.elasticsearch.search.FilterProvider;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.exception.ValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.text.MessageFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;

@Slf4j
@Component
public class QueryProvider {

    public static final String QUERY_TEMPLATE = "customerUUID:`{0}`";
    public static final String QUERY_FILTER = " AND ({0})";
    public static final String LAST_MODIFIED_DATE_FILTER = " AND lastModifiedDate >= {0}";
    public static final String SOURCE_TAG_SCOPE_FILTER = " AND  sourceAsset.tagIds.tagId:[{0}] OR destinationAsset.tagIds.tagId: [{0}] ";
    public static final String ASSET_ID_FILTER = " AND asset.assetId > {0}";
    public static final String DATE_RANGE_FILTER = " AND startTime >= {0} AND endTime <= {1}";
    public static final String DATE_START_FILTER = " AND startTime >={0}";
    public static final String DATE_END_FILTER = " AND endTime <= {0}";

    @Autowired
    UserTagProvider userTagProvider;

    @Autowired
    ElasticSearchConfig config;


    private static String getDateRangeFilter(String startDate, String endDate) throws ValidationException, ServiceException {
         String formattedStartDate = "\"" + formatDateFromLong(startDate) + "\"";
         String formattedEndDate = "\"" + formatDateFromLong(endDate) + "\"";
        if (!StringUtils.isEmpty(startDate) && !StringUtils.isEmpty(endDate)) {
            return MessageFormat.format(DATE_RANGE_FILTER, formattedStartDate, formattedEndDate);
        } else if (!StringUtils.isEmpty(startDate) && StringUtils.isEmpty(endDate)) {
            return MessageFormat.format(DATE_START_FILTER, formattedStartDate);
        } else if (StringUtils.isEmpty(startDate) && !StringUtils.isEmpty(endDate)) {
            return MessageFormat.format(DATE_END_FILTER, formattedEndDate);
        }
        return "";
    }


    public String getScopedQuery(String customerUuid, String userUuid) throws ServiceException {
        StringBuilder query = new StringBuilder();
        query.append(MessageFormat.format(QUERY_TEMPLATE, customerUuid));
        if (config.isDisableTagScoping() || UserScopedTagsResponse.ALL_ACCESS.equalsIgnoreCase(userUuid) || userUuid == null || userUuid == "") {
            return query.toString();
        }
        String scopedTags = userTagProvider.getScopedTags(customerUuid, userUuid);
        query.append(UserScopedTagsResponse.ALL_ACCESS.equalsIgnoreCase(scopedTags) || scopedTags.isEmpty() ? "" : MessageFormat.format(SOURCE_TAG_SCOPE_FILTER, scopedTags));
        return query.toString();
    }

    public String getScopedQuery(String customerUuid, String userUuid, String filter) throws ServiceException {
        StringBuilder query = new StringBuilder();
        query.append(getScopedQuery(customerUuid, userUuid));
        query.append(filter == null || filter.trim().isEmpty() ? "" : MessageFormat.format(QUERY_FILTER, filter));
        return query.toString();
    }

    public String getScopedQuery(String customerUuid, String userUuid, String filter, String startDate, String endDate) throws ValidationException, ServiceException {
        StringBuilder query = new StringBuilder();
        validateDate(startDate);
        validateDate(endDate);
        query.append(getScopedQuery(customerUuid, userUuid, filter));
        query.append(getDateRangeFilter(startDate, endDate));
        log.info("QQL query for customer [{}] and user [{}] filter [{}] and startDate [{}] and endDate [{}] is ",customerUuid, userUuid, filter, startDate, endDate);
        return query.toString();
    }


    public String getScopedQuery(String customerUuid, long assetId, String filter, long lastModifiedDate) throws ValidationException, ServiceException {
        StringBuilder query = new StringBuilder();
        query.append(MessageFormat.format(QUERY_TEMPLATE, customerUuid));
        if (assetId > 0) {
            query.append(MessageFormat.format(ASSET_ID_FILTER, String.valueOf(assetId)));
        }
        if (lastModifiedDate > 0) {
            query.append(getLastModifiedDateFilter(String.valueOf(lastModifiedDate)));
        }
        query.append(filter == null || filter.trim().isEmpty() ? "" : MessageFormat.format(QUERY_FILTER, filter));
        return query.toString();
    }

    private static void validateDate(String date) throws ValidationException {
        try {
            if (!StringUtils.isEmpty(date)) {
                Long.parseLong(date);
            }
        } catch (NumberFormatException e) {
            // TODO : Some validation exception or an error code for validation failures
            throw new ValidationException("Failed to validate date [" + date + "].", e);
        }
    }

    private static String getLastModifiedDateFilter(String lastModifiedDate) throws ValidationException, ServiceException {
        String formattedLastModifiedDate = "\"" + formatDateFromLong(lastModifiedDate) + "\"";
        if (!StringUtils.isEmpty(lastModifiedDate))
            return MessageFormat.format(LAST_MODIFIED_DATE_FILTER, formattedLastModifiedDate);
        return "";
    }

    private static String formatDateFromLong(String dateInMillis) {
        if (!StringUtils.isEmpty(dateInMillis)) {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(Long.parseLong(dateInMillis));
            Date d = c.getTime();
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            format.setTimeZone(TimeZone.getTimeZone("UTC"));
            String time = format.format(d);
            return time;
        }
        return null;
    }

    public FilterProvider getFilterComposerForTagExpansion(String customerUuid){
        return new TagCustomerUUIDFilterProvider(customerUuid);
    }

}
