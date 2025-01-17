package com.qualys.itam.psapi.service.es.impl;

import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.elasticsearch.response.ResponseStatus;
import com.qualys.itam.psapi.response.ElasticSearchCrudResponse;
import com.qualys.itam.psapi.service.es.ElasticSearchCrudService;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.action.admin.indices.delete.DeleteIndexRequest;
import org.elasticsearch.action.admin.indices.delete.DeleteIndexResponse;
import org.elasticsearch.action.admin.indices.get.GetIndexRequest;
import org.elasticsearch.action.support.IndicesOptions;
import org.elasticsearch.client.Client;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/*
 * created by sbihade on 05/19/2020
 *
 * */
@Service
@Slf4j
public class ElasticSearchCrudServiceImpl implements ElasticSearchCrudService {

    @Autowired
    ElasticSearchConfig config;
    @Autowired
    Client client;
    DecimalFormat doubleDigitFormatter;

    @PostConstruct
    void init() {
        doubleDigitFormatter = new DecimalFormat("00");
    }

    @Override
    public ElasticSearchCrudResponse cleanOlderTrafficIndex(int startingDay, int daysToLookBack) {
        if (startingDay < 10 || daysToLookBack > 100) {
            throw new IllegalArgumentException("Invalid values for startingDay/daysToLookBack, startingDay should be > 10 and " +
                    "daysToLookBack should be < 100");
        }
        String[] indexNames = this.buildIndexNames(startingDay, daysToLookBack);
        ElasticSearchCrudResponse response = new ElasticSearchCrudResponse();
        try {
            IndicesOptions indicesOptions = IndicesOptions.fromOptions(true,
                    true, true, true);
            DeleteIndexRequest deleteIndexRequest = new DeleteIndexRequest(indexNames);
            deleteIndexRequest.indicesOptions(indicesOptions);
            DeleteIndexResponse deleteResponse = (DeleteIndexResponse) client.admin().indices().delete(deleteIndexRequest).actionGet();
            response.setIndexNames(indexNames);
            response.setStatus(ResponseStatus.SUCCESS);
            response.setResponse(deleteResponse);
            response.setMessage("Successfully deleted indices!");
        } catch (Exception e) {
            response.setStatus(ResponseStatus.FAILURE);
            response.setMessage("Error while deleting traffic indices:" + e.getMessage());
            log.error("Error while deleting traffic indices:[{}], Error Message: [{}]", indexNames, e.getMessage(), e);
        }
        return response;
    }

    @Override
    public ElasticSearchCrudResponse cleanTrafficIndexOlderThan(int days) {
        if (days < 10) {
            throw new IllegalArgumentException("Invalid values for days should be >= 10");
        }
        ElasticSearchCrudResponse response = new ElasticSearchCrudResponse();
        String[] indicesToBeDeleted = null;
        try {
            String[] indexNames = client.admin().indices()
                    .getIndex(new GetIndexRequest().indices(config.getEsTrafficIndexNamePrefixV2()))
                    .actionGet().getIndices();
            if (null == indexNames || indexNames.length == 0) {
                log.info("Indices with regex {} are not found. No need to delete.", config.getEsTrafficIndexNamePrefixV2());
                response.setStatus(ResponseStatus.SUCCESS);
                response.setMessage("No indices found!");
                return response;
            }


            log.info("Total {} indices found with regex {}. Deleting indices older than {} days if found.", indexNames.length, config.getEsTrafficIndexNamePrefixV2(), days);

            //filter indices to be deleted
            LocalDate deleteOlderThanEqual = LocalDate.now().minusDays(days);

            indicesToBeDeleted = Stream.of(indexNames)
                    .filter(index -> {
                        String[] s = index.split("-");
                        LocalDate date = LocalDate.of(Integer.parseInt(s[2]), Integer.parseInt(s[3]), Integer.parseInt(s[4]));
                        return date.isBefore(deleteOlderThanEqual) || date.isEqual(deleteOlderThanEqual);
                    }).toArray(String[]::new);

            if (indicesToBeDeleted.length == 0) {
                log.info("Indices with regex {} and less than {} are not found. No need to delete.", config.getEsTrafficIndexNamePrefixV2(), days);
                response.setStatus(ResponseStatus.SUCCESS);
                response.setMessage("No indices found!");
                return response;
            }

            IndicesOptions indicesOptions = IndicesOptions.fromOptions(true,
                    true, true, true);

            DeleteIndexRequest deleteIndexRequest = new DeleteIndexRequest(indicesToBeDeleted);
            deleteIndexRequest.indicesOptions(indicesOptions);
            DeleteIndexResponse deleteResponse = client.admin().indices().delete(deleteIndexRequest).actionGet();
            response.setIndexNames(indicesToBeDeleted);
            response.setStatus(ResponseStatus.SUCCESS);
            response.setResponse(deleteResponse);
            response.setMessage("Successfully deleted indices!");
        } catch (Exception e) {
            response.setStatus(ResponseStatus.FAILURE);
            response.setMessage("Error while deleting traffic indices:" + e.getMessage());
            log.error("Error while deleting traffic indices:[{}], Error Message: [{}]", indicesToBeDeleted, e.getMessage(), e);
        }
        return response;
    }

    private String[] buildIndexNames(int startingDay, int daysToLookBack) {
        LocalDate now = LocalDate.now();
        List<String> indexNames = new ArrayList<>();
        for (int day = startingDay; day <= (daysToLookBack + startingDay); day++) {
            LocalDate localDate = now.minusDays(day);
            indexNames.add(config.getEsTrafficIndexNamePrefixV2().replace("*", doubleDigitFormatter.format(localDate.getYear()) + "-" +
                    doubleDigitFormatter.format(localDate.getMonthValue()) + "-" +
                    doubleDigitFormatter.format(localDate.getDayOfMonth())));
            indexNames.add(config.getEsTrafficIndexNamePrefix() + "-" + doubleDigitFormatter.format(localDate.getYear()) + "-" +
                    doubleDigitFormatter.format(localDate.getMonthValue()) + "-" +
                    doubleDigitFormatter.format(localDate.getDayOfMonth()));/* TODO: remove this in next release. this one for older pattern of traffic index */
        }
        return indexNames.toArray(new String[indexNames.size()]);
    }

}

