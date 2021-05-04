package com.qualys.itam.psapi.response.agms;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ModuleIPCountResponse {
    Integer subscriptionId;
    List<Response> countResponseList;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Response {
        protected String moduleName;
        protected int ipsPurchasedInternal;
        protected int ipsPurchasedExternal;
        protected int ipsInSubscriptionInternal;
        protected int ipsInSubscriptionExternal;
        protected int ipsPurchased;
        protected int ipsInSubscription;
        public int getRemainingIPCount(){
            int totalIpsPurchased=ipsPurchased+ipsPurchasedInternal+ipsPurchasedExternal;
            int totalIpsInSubscription=this.ipsInSubscription+ipsInSubscriptionInternal+ipsInSubscriptionExternal;
            return totalIpsPurchased-totalIpsInSubscription;
        }
        public int getTotalIpCount(){
            int totalIpsPurchased=ipsPurchased+ipsPurchasedInternal+ipsPurchasedExternal;
            return totalIpsPurchased;
        }
        public int getIpsInUse(){
            int totalIpsInSubscription=this.ipsInSubscription+ipsInSubscriptionInternal+ipsInSubscriptionExternal;
            return totalIpsInSubscription;
        }
    }




}
