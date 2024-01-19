package com.qualys.itam.psapi.service.es;

import com.qualys.itam.psapi.response.ElasticSearchCrudResponse;

import java.util.List;

/*
* created by sbihade on 05/19/2020
*
* */
public interface ElasticSearchCrudService {
    ElasticSearchCrudResponse cleanOlderTrafficIndex(int startingDay, int daysToLookBack);
    ElasticSearchCrudResponse cleanTrafficIndexOlderThan(int days);
}
