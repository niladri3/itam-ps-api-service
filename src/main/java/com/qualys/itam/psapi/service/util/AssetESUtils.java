package com.qualys.itam.psapi.service.util;

import com.qualys.itam.ps.datastore.provider.PSCustomerIndexProvider;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Created by shinge on 10/29/2018.
 */
@Component
public class AssetESUtils {

    @Autowired
    private ElasticSearchConfig esConfig;

    @Autowired
    private PSCustomerIndexProvider psCustomerIndexProvider;

    public String getIndexNameForCustomer(String customerUUID) {
        return psCustomerIndexProvider.getCustomerIndexName(customerUUID);
    }
}
