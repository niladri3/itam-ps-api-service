package com.qualys.itam.psapi.provider;

import com.qualys.elasticsearch.search.FilterProvider;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.TermQueryBuilder;

import static com.qualys.itam.psapi.config.ElasticSearchConfig.TAG_CUSTOMERUUID_FIELD;
import static com.qualys.itam.psapi.config.ElasticSearchConfig.TAG_ES_TYPE;

public class TagCustomerUUIDFilterProvider extends FilterProvider {


    private final String customerUuid;

    public TagCustomerUUIDFilterProvider(String customerUuid) {
        super();
        this.customerUuid=customerUuid;
    }


    @Override
    public boolean isFiltered(String indexTypeIdentifier) {
        if ("tag".equalsIgnoreCase(indexTypeIdentifier))
            return true;
        return false;
    }

    @Override
    public QueryBuilder getFilter(String indexTypeIdentifier) {
        if (TAG_ES_TYPE.equalsIgnoreCase(indexTypeIdentifier))
            return new TermQueryBuilder(TAG_CUSTOMERUUID_FIELD, customerUuid);
        else
            return null;
    }
}
