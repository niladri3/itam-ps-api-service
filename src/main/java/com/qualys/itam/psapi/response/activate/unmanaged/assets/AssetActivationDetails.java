package com.qualys.itam.psapi.response.activate.unmanaged.assets;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class AssetActivationDetails {

    List<AssetInfo> assetDetails=new ArrayList<>();

    List<Network> networks;

    List<AssetGroup> assetGroups;

    Map<String,Integer> modulesIpCount;
//    @Getter
//    private static final Map<String,String> ACTIVATION_MODULES=new HashMap(){{
//        put("VM SCANNER","Vulnerability Management");
//        put("PC SCANNER","Policy Compliance");
//        put("CERT_VIEW","CertView");
//        put("SECURECONFIG","Security Configuration Assessment");
//    }};
//    Map<String,String> availableActivationModules;
    List<String> availableTrackingMethods;

    String defaultTrackingMethod;



}
