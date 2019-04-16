package com.qualys.itam.psapi.service;

import com.qualys.itam.ps.common.cache.caches.AssetFeedbackCache;
import com.qualys.itam.ps.common.pojo.*;
import com.qualys.itam.psapi.kafka.PSAssetDataFeedbackProcessor;
import com.qualys.itam.psapi.service.util.AssetFeedbackUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.format.DateTimeParseException;
import java.util.Date;
import java.util.TimeZone;

@Service
public class AssetFeedbackService {

    @Autowired
    private PSAssetDataFeedbackProcessor psAssetDataFeedbackProcessor;

    @Autowired
    private AssetFeedbackCache assetFeedbackCache;

    @Autowired
    private AssetFeedbackUtils assetFeedbackUtils;


    public String submitFeedback(String customerUUID, String assetUUID, boolean agress, String  scannedOperatingSystem, String scannedHardware,String suggestedOperatingSystem, String suggestedHardware, String website, String comments, boolean pcapCaptured, String pcapCommand) throws ParseException {

        AssetFeedbackPojo assetFeedbackPojo = new AssetFeedbackPojo();
        FeedbackSuggestedChanges feedbackSuggestedChanges = new FeedbackSuggestedChanges();
        FeedbackSystemValues feedbackSystemValues = new FeedbackSystemValues();
        PCapInfo pCapInfo = new PCapInfo();
        String res = "";

        try {

            //getting the current time in utc format
            final SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
            String strDateTime = sdf.format(new Date());

            //Setting up changes suggested by user via feedback
            feedbackSuggestedChanges.setOperatingSystem(suggestedOperatingSystem);
            feedbackSuggestedChanges.setHardware(suggestedHardware);
            feedbackSuggestedChanges.setWebsite(website);
            feedbackSuggestedChanges.setComments(comments);

            //setting up scanned value by qualys scanner
            feedbackSystemValues.setSystemOperatingSystem(scannedOperatingSystem);
            feedbackSystemValues.setSystemHardware(scannedHardware);

            //setting up pcap info
            pCapInfo.setCapture(pcapCaptured);
            pCapInfo.setCommand(pcapCommand);

            //setting the main model or parent pojo for writing into topic
            assetFeedbackPojo.setCustomerUUID(customerUUID);
            assetFeedbackPojo.setAgrees(agress);
            assetFeedbackPojo.setSuggestedChanges(feedbackSuggestedChanges);
            assetFeedbackPojo.setSystemValues(feedbackSystemValues);
            assetFeedbackPojo.setPCapInfo(pCapInfo);
            assetFeedbackPojo.setTimestamp(sdf.parse(strDateTime).getTime());

            //Updating cache with status in progress

            assetFeedbackUtils.updatingFeedbackWithRetryMechnism(assetUUID, FeedbackStatus.INPROGRESS.toString());

            res = psAssetDataFeedbackProcessor.publishToTopic(assetUUID, assetFeedbackPojo);

            if(res != null){
                assetFeedbackUtils.updatingFeedbackWithRetryMechnism(assetUUID, FeedbackStatus.FAILED.toString());
            }

            res = Constants.FEEDBACK_SUCCESS_MSG_STR;

        }catch (DateTimeParseException dtpr){

        }catch (ParseException p){
            res = p.getMessage();


        }catch(Exception e){
            res = e.getMessage();

        }

        return res;
    }


}
