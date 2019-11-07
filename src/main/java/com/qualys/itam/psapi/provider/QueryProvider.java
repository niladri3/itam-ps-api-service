package com.qualys.itam.psapi.provider;

import com.qualys.elasticsearch.search.FilterProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * A Service to generate and provide query filters
 *
 * @author dkumar
 */

@Slf4j
@Component
public class QueryProvider {

    public FilterProvider getFilterComposerForTagExpansion(String customerUuid){
        return new TagCustomerUUIDFilterProvider(customerUuid);
    }

}
