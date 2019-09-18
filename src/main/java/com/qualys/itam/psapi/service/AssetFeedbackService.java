package com.qualys.itam.psapi.service;

import com.qualys.itam.ps.common.cache.caches.AssetFeedbackCache;
import com.qualys.itam.ps.common.pojo.*;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetFeedbackDetails;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.kafka.PSAssetDataFeedbackProcessor;
import com.qualys.itam.psapi.repository.PSAssetDetailsRepository;
import com.qualys.itam.psapi.repository.PSAssetFeedbackDetailsRepository;
import com.qualys.itam.psapi.response.AssetFeedbackStatusResponse;
import com.qualys.itam.psapi.service.util.AssetFeedbackUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.format.DateTimeParseException;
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
    private AssetFeedbackUtils assetFeedbackUtils;



    public AssetFeedbackStatusResponse submitFeedback( String assetUUID, AssetFeedbackPojo assetFeedbackPojo) throws ParseException {

        String res = "";
        AssetFeedbackStatusResponse  assetFeedbackStatusResponse = new AssetFeedbackStatusResponse();

         try{

             //getting the current time in utc format
             final SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
             sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
             String strDateTime = sdf.format(new Date());

             assetFeedbackPojo.setTimestamp(sdf.parse(strDateTime).getTime());

             // Updating the cache with feedback status
            assetFeedbackUtils.updatingFeedbackWithRetryMechnism(assetUUID, FeedbackStatus.INPROGRESS.toString());

            res = psAssetDataFeedbackProcessor.publishToTopic(assetUUID, assetFeedbackPojo);

            if(res != null){
                assetFeedbackUtils.updatingFeedbackWithRetryMechnism(assetUUID, FeedbackStatus.FAILED.toString());
            }

             assetFeedbackStatusResponse.setStatus(FeedbackStatus.INPROGRESS.toString());

        }catch (DateTimeParseException dtpr){

        }catch (ParseException pe){
            assetFeedbackStatusResponse.setStatus(FeedbackStatus.FAILED.toString());
             log.error("error occurred while fetching feedback status for customerUUID [{}] and assetUUID [{}] and error msg [{}]",assetFeedbackPojo.getCustomerUUID(), assetUUID, pe);

        }catch(Exception e){
             assetFeedbackStatusResponse.setStatus(FeedbackStatus.FAILED.toString());
             log.error("error occurred while fetching feedback status for customerUUID [{}] and assetUUID [{}] and error msg [{}]",assetFeedbackPojo.getCustomerUUID(), assetUUID, e);
        }

        return assetFeedbackStatusResponse;
    }


    public AssetFeedbackStatusResponse getAssetFeedbackStatus(String customerUUID, String assetUUID)  {

        AssetFeedbackStatusResponse assetFeedbackStatusResponse = new AssetFeedbackStatusResponse();

        try {
            AssetFeedbackDetails assetFeedbackDetails = psAssetFeedbackDetailsRepository.getAssetFeedbackDetails(customerUUID, assetUUID);
            String status = assetFeedbackCache.get(assetUUID);

            if(assetFeedbackDetails != null ){
                assetFeedbackStatusResponse.setStatus(FeedbackStatus.SUBMITTED.toString());
                //removing value from cache once feedback details captured into cassandra successfully
                assetFeedbackCache.delete(assetUUID);
            }else if(status != null) {
                if (assetFeedbackDetails == null && status.equals(FeedbackStatus.INPROGRESS.toString())) {
                    assetFeedbackStatusResponse.setStatus(FeedbackStatus.INPROGRESS.toString());
                } else if (assetFeedbackDetails == null && status.equals(FeedbackStatus.FAILED.toString())) {
                    assetFeedbackStatusResponse.setStatus(FeedbackStatus.NOT_AVAILABLE.toString());
                }
            }else if (assetFeedbackDetails == null && status == null){
                assetFeedbackStatusResponse.setStatus(FeedbackStatus.NOT_AVAILABLE.toString());
            }


        }catch (ITAMCassandraException e){
            log.error("error occurred while fetching feedback status for customerUUID [{}] and assetUUID [{}] and error msg [{}]",customerUUID, assetUUID, e);
        }catch (Exception e){
            log.error("error occurred while fetching feedback status for customerUUID [{}] and assetUUID [{}] and error msg [{}]",customerUUID, assetUUID, e);
        }
        return assetFeedbackStatusResponse;
    }


}
