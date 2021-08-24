package com.qualys.itam.psapi.config;

import com.qualys.itam.kafka.producer.callback.ITAMKafkaProducerCallback;
import lombok.Data;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.Scope;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Configuration
@Data
public class ActivateAssetConfig {

    @Getter
    @Value("${itam.ps.api.agms.base:http://qagmsweb01.p09.eng.in03.qualys.com:50845/agms/1.0/}")
    private String agmsBaseUrl;
    @Getter
    @Value("${itam.ps.api.agms.networklist.limit:100}")
    private Integer networkListLimit;
    @Getter
    @Value("${itam.ps.api.agms.assetgroup.limit:100}")
    private Integer assetGroupLimit;
    public static final String MANAGER_ROLE="MANAGER";
    public static final String  NETWORK_LIST_API="/user/networklist";
    public static final String  AG_LIST_API="/user/assetgroups";
    public static final String  IP_COUNT_INFO="/asset/ipCountInfo";
    public static final String  ADD_IP_API="/asset";
    ITAMPSApiMonitoringConfig monitoringConfig;
    public ActivateAssetConfig(@Autowired ITAMPSApiMonitoringConfig monitoringConfig){
        this.monitoringConfig=monitoringConfig;
    }
    public static final Map<String,String> MODULE_NAME_MAPPING_IP_COUNT_INFO_API=new HashMap(){{
        put("SCA","SECURECONFIG");
        put("VM","VM+SCANNER");
        put("PC","PC+SCANNER");
        put("PC_SCA","PC+SCANNER");
        put("CERTVIEW","CERT_VIEW");
    }};
    public static final Map<String,String> MODULE_NAME_MAPPING_ADD_IP_API=new HashMap(){{
        put("SCA","SECURECONFIG");
        put("VM","VM SCANNER");
        put("PC","PC SCANNER");
        put("PC_SCA","PC SCANNER");
        put("CERTVIEW","CERT_VIEW");
    }};
    public static final Map<String,String> REVERSE_MODULE_NAME_MAPPING=new HashMap(){{
        put("SECURECONFIG","SCA");
        put("SCA","SCA");
        put("VM SCANNER","VM");//TODO: is it correct to have + here? this is done
        put("VM","VM");
        put("PC SCANNER","PC");// since %20 (Space) doesn't work for AGMS API
        put("PC_SCA","PC");
        put("CERT_VIEW","CERTVIEW");
    }};
     public enum TRACKING_METHODS{
         IP ("IP"),
         DNS ("DNS"),
         NETBIOS ("NETBIOS"),
         QAGENT ("QAGENT"),
         EC2 ("EC2");
         private String trackingMethodName;
         TRACKING_METHODS(String name){
             this.trackingMethodName=name;
         }
         public String toString() {
             return this.trackingMethodName;
         }
         public static List<String> getValues(){
             List<String> values=new ArrayList<>();
             for (TRACKING_METHODS value : TRACKING_METHODS.values()) {
                 values.add(value.trackingMethodName);
             }
             return values;
         }
     }

    @Bean("ITAMKafkaProducerCallbackMeterIndexing")
    @Scope("prototype")
    public ITAMKafkaProducerCallback callback(){
        return new ITAMKafkaProducerCallback(monitoringConfig.getSentMessagesIndexingTopic(),monitoringConfig.getDroppedMessagesIndexingTopic());
    }
}

