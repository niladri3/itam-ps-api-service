package com.qualys.itam.psapi.service;

import com.qualys.itam.ps.common.cache.caches.AssetFeedbackCache;
import com.qualys.itam.ps.common.cache.caches.CacheConfiguration;
import com.qualys.itam.ps.common.pojo.AssetFeedbackPojo;
import com.qualys.itam.ps.common.pojo.FeedbackStatus;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetFeedbackDetails;
import com.qualys.itam.psapi.kafka.PSAssetDataFeedbackProcessor;
import com.qualys.itam.psapi.repository.PSAssetFeedbackDetailsRepository;
import com.qualys.itam.psapi.response.AssetFeedbackStatusResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.TimeZone;

@Service
@Slf4j
public class AssetFeedbackService {

    @Autowired
    private PSAssetDataFeedbackProcessor psAssetDataFeedbackProcessor;

    @Autowired
    private AssetFeedbackCache assetFeedbackCache;

    @Autowired
    private PSAssetFeedbackDetailsRepository psAssetFeedbackDetailsRepository;

    @Autowired
    private CacheConfiguration cacheConfiguration;


    public AssetFeedbackStatusResponse submitFeedback(String assetUUID, AssetFeedbackPojo assetFeedbackPojo) throws ParseException {

        String res = "";
        AssetFeedbackStatusResponse assetFeedbackStatusResponse = new AssetFeedbackStatusResponse();

        try {

            //getting the current time in utc format
            final SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
            String strDateTime = sdf.format(new Date());

            assetFeedbackPojo.setTimestamp(sdf.parse(strDateTime).getTime());

            // Updating the cache with feedback status
            updatingFeedbackWithRetryMechnism(assetUUID, FeedbackStatus.INPROGRESS.toString());

            res = psAssetDataFeedbackProcessor.publishToTopic(assetUUID, assetFeedbackPojo);

            if (res != null) {
                updatingFeedbackWithRetryMechnism(assetUUID, FeedbackStatus.FAILED.toString());
            }

            assetFeedbackStatusResponse.setStatus(FeedbackStatus.INPROGRESS.toString());

        } catch (Exception e) {
            assetFeedbackStatusResponse.setStatus(FeedbackStatus.FAILED.toString());
            log.error("error occurred while fetching feedback status for customerUUID [{}] and assetUUID [{}] and error msg [{}]", assetFeedbackPojo.getCustomerUUID(), assetUUID, e.getMessage(), e);
        }

        return assetFeedbackStatusResponse;
    }


    public AssetFeedbackStatusResponse getAssetFeedbackStatus(String customerUUID, String assetUUID) {

        AssetFeedbackStatusResponse assetFeedbackStatusResponse = new AssetFeedbackStatusResponse();

        try {
            AssetFeedbackDetails assetFeedbackDetails = psAssetFeedbackDetailsRepository.getAssetFeedbackDetails(customerUUID, assetUUID);
            String status = assetFeedbackCache.get(assetUUID);

            if (assetFeedbackDetails != null) {
                assetFeedbackStatusResponse.setStatus(FeedbackStatus.SUBMITTED.toString());
                //removing value from cache once feedback details captured into cassandra successfully
                assetFeedbackCache.delete(assetUUID);
            } else if (status != null) {
                if (assetFeedbackDetails == null && status.equals(FeedbackStatus.INPROGRESS.toString())) {
                    assetFeedbackStatusResponse.setStatus(FeedbackStatus.INPROGRESS.toString());
                } else if (assetFeedbackDetails == null && status.equals(FeedbackStatus.FAILED.toString())) {
                    assetFeedbackStatusResponse.setStatus(FeedbackStatus.NOT_AVAILABLE.toString());
                }
            } else if (assetFeedbackDetails == null && status == null) {
                assetFeedbackStatusResponse.setStatus(FeedbackStatus.NOT_AVAILABLE.toString());
            }


        } catch (Exception e) {
            log.error("error occurred while fetching feedback status for customerUUID [{}] and assetUUID [{}] and error msg [{}]", customerUUID, assetUUID, e.getMessage(), e);
        }
        return assetFeedbackStatusResponse;
    }

    public void updatingFeedbackWithRetryMechnism(String assetUUID, String status) {

        cacheConfiguration.getRetryTemplate().execute(retryContext -> {
            // updating cache for given asset
            assetFeedbackCache.put(assetUUID, status);
            return false;

        });

    }


}
