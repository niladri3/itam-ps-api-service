package com.qualys.itam.psapi.provider;

import com.qualys.elasticsearch.search.FilterProvider;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.exception.ServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.text.MessageFormat;

/**
 * A Service to generate and provide query filters
 *
 * @author dkumar
 */

@Slf4j
@Component
public class QueryProvider {

    public static final String QUERY_TEMPLATE = "customerUUID:`{0}`";
    public static final String TAG_SCOPE_FILTER = " AND tagIds.tagId:[{0}]";
    public static final String QUERY_FILTER = " AND ({0})";

    @Autowired
    UserTagProvider userTagProvider;
    @Autowired
    ElasticSearchConfig config;

    public FilterProvider getFilterComposerForTagExpansion(String customerUuid){
        return new TagCustomerUUIDFilterProvider(customerUuid);
    }

    /*public String getScopedQuery(String customerUuid, String userUuid, String filter) throws ServiceException {
        StringBuilder query = new StringBuilder();
        query.append(getScopedQuery(customerUuid, userUuid));
        query.append(filter == null || filter.trim().isEmpty() ? "" : MessageFormat.format(QUERY_FILTER, filter));
        return query.toString();
    }*/

    public String getScopedQuery(String modifiableQuery , String customerUuid, String userUuid) throws ServiceException {
        StringBuilder query = new StringBuilder(modifiableQuery);
        //query.append(MessageFormat.format(QUERY_TEMPLATE, customerUuid));
        if (config.isDisableTagScoping() || UserScopedTagsResponse.ALL_ACCESS.equalsIgnoreCase(userUuid) || userUuid == null) {
            return query.toString();
        }
        String scopedTags = userTagProvider.getScopedTags(customerUuid, userUuid);
        query.append(UserScopedTagsResponse.ALL_ACCESS.equalsIgnoreCase(scopedTags) || scopedTags.isEmpty() ? "" : MessageFormat.format(TAG_SCOPE_FILTER, scopedTags));
        return query.toString();
    }

}
