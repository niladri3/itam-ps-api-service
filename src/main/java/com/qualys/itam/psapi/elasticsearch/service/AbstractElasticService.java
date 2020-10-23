package com.qualys.itam.psapi.elasticsearch.service;

import com.google.common.collect.ImmutableMap;
import com.qualys.elasticsearch.QueryQqlFactory;
import com.qualys.elasticsearch.service.ElasticSearchFactory;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.config.SearchTokenMapping;
import com.qualys.itam.psapi.service.Constants;
import com.qualys.qql.QqlInterpreter;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.client.Client;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


@Slf4j
public class AbstractElasticService {

    @Autowired
    protected QueryQqlFactory queryQqlFactory;

    @Autowired
    protected Client client;

    @Autowired
    protected RetryTemplate elasticRetryTemplate;

    protected static Map<String, Map<String, Object>> fieldMappings = new HashMap<>();

    @Autowired
    protected ElasticSearchConfig esConfig;

    @Autowired
    protected ElasticSearchFactory elasticSearchFactory;

    @Autowired
    private SearchTokenMapping searchTokenMappingConfig;

    @Autowired
    protected ITAMPSApiMonitoringConfig monitoringConfig;

    /**
     * TODO : Move to ESService?
     *
     * @param filter
     * @return
     * @throws org.elasticsearch.ElasticsearchException
     */
    public boolean isValidQQLFilter(String filter) throws org.elasticsearch.ElasticsearchException {
        try {
            if (StringUtils.isEmpty(filter))
                return false;
            //qqlInterpreter.parse(filter);
            //qqlInterpreter.parse(filter, ImmutableMap.of("platform.entityClass", "itam-idx1-v2"));
            //qqlInterpreter.parse(filter, ImmutableMap.of("platform.entityClass", esIndexName));

            // TODO : This works only for asset index.
            // Obtain the index name
            String indexName = esConfig.getEsPSAssetStaticIndexName();
            QqlInterpreter qqlInterpreter = getQQLInterpreter();
            String tempFilter = new String(filter);
            tempFilter = replaceUserTokens(tempFilter);
            qqlInterpreter.parse(tempFilter, esConfig.qqlParserContext(esConfig.getEsPSAssetDocumentType()).getCtx());
            return true;
        } catch (Exception e) {
            log.error("Invalid filter:" +filter + " :" + e.getMessage(), e);
            throw new org.elasticsearch.ElasticsearchException("Invalid filter:" + e.getMessage(), e);
        }
    }


    public String replaceUserTokens(String query) {
        String updatedQuery = query;

        for (Map.Entry<String, String> searchTokenMapping : searchTokenMappingConfig.getSearchTokens().entrySet()) {
            updatedQuery = updatedQuery.replaceAll(searchTokenMapping.getKey() + "\\s*:(?!\\s*\\()", searchTokenMapping.getValue() + ":")
                    .replaceAll(searchTokenMapping.getKey() + " \\s*is null\\s*", searchTokenMapping.getValue() + " is null ")
                    .replaceAll(searchTokenMapping.getKey() + "\\s*[<(!=)]\\s*", searchTokenMapping.getValue() + " <")
                    .replaceAll(searchTokenMapping.getKey() + "\\s*[>(!=)]\\s*", searchTokenMapping.getValue() + " >");
        }
        return updatedQuery;
    }

    public String replaceTrafficSummaryTokens(String query) {
        String updatedQuery = query;

        if (!StringUtils.isEmpty(updatedQuery)) {
            for (Map.Entry<String, String> tokenMapping : Constants.trafficSummaryTokens.entrySet()) {
                updatedQuery = updatedQuery.replaceAll(tokenMapping.getKey() + "\\s*:(?!\\s*\\()", tokenMapping.getValue() + ":")
                        .replaceAll(tokenMapping.getKey() + " \\s*is null\\s*", tokenMapping.getValue() + " is null ")
                        .replaceAll(tokenMapping.getKey() + "\\s*[<(!=)]\\s*", tokenMapping.getValue() + " <")
                        .replaceAll(tokenMapping.getKey() + "\\s*[>(!=)]\\s*", tokenMapping.getValue() + " >");
            }
        }
        return updatedQuery;
    }

    /**
     * Note : It is static
     * @param query
     * @return
     */
    public static String replaceOpenPortsSummaryTokens(String query) {
        String updatedQuery = query;

        if (!StringUtils.isEmpty(updatedQuery)) {
            for (Map.Entry<String, String> tokenMapping : Constants.openPortsSummaryTokens.entrySet()) {
                updatedQuery = updatedQuery.replaceAll(tokenMapping.getKey() + "\\s*:(?!\\s*\\()", tokenMapping.getValue() + ":")
                        .replaceAll(tokenMapping.getKey() + " \\s*is null\\s*", tokenMapping.getValue() + " is null ");
            }
        }
        return updatedQuery;
    }

    /**
     * This method is used to convert query provided on open ports details tab
     * on asset into the one with equivalent tokens on traffic indices.
     * THis is done while searching port information on traffic indices.
     * Note : It is static.
     * @param query
     * @return
     */
    public static String translateOpenPortsIntoTraffic(String query) {
        String updatedQuery = query;

        if (!StringUtils.isEmpty(updatedQuery)) {
            for (Map.Entry<String, String> tokenMapping : Constants.portsTrafficTokensV2.entrySet()) {
                updatedQuery = updatedQuery.replaceAll(tokenMapping.getKey() + "\\s*:(?!\\s*\\()", tokenMapping.getValue() + ":")
                        .replaceAll(tokenMapping.getKey() + " \\s*is null\\s*", tokenMapping.getValue() + " is null ");
            }
        }
        return updatedQuery;
    }

    /**
     * Ingress and Egress values provided by user are in MBs. Before searching on ES, they are converted into bytes.
     * @param query
     * @return
     */
    public String manipulateTrafficValues(String query) {
        String finalString = query;
        if(!StringUtils.isEmpty(query)) {
            for (String searchToken : searchTokenMappingConfig.getTrafficValueTokens()) {
                Pattern p = Pattern.compile("(\\b" + searchToken + "\\b\\s*)((:)|(>=)|(<=)|(>)|(<))((\\s*)(([0-9]*['.']?[0-9]*)(.*?\\s*))((\\s|$)))");

                Matcher matcher = p.matcher(finalString);
                if (matcher.find()) {
                    long mbs = new Double(Double.parseDouble(matcher.group(11)) * 1024 * 1024).longValue();
                    finalString = matcher.replaceFirst("$1$2$9" + mbs + "$12$13");
                }
            }
        }
        return finalString;
    }

    //This is for searching with operatingSystem:linux should work irrespective of child fields for ex if fullName does not contain Linux and category or product contain then also it should be fetched into the search result.
    public String appendQryCondForOperatingSystemLinuxSearch(String modifiedFilterQuery , String filterQuery ){

        if(filterQuery != null) {

               /*if(filterQryArr.length == 2){
                   filterQuery = filterQryArr[0].trim() + ":" +filterQryArr[1].trim();
               }*/
            String qryCondStr = "";
            if (filterQuery.contains("operatingSystem:linux")) {
                qryCondStr = "(operatingSystem.fullName:linux OR operatingSystem.product:linux OR  operatingSystem.category:linux )";
                modifiedFilterQuery = modifiedFilterQuery.replace("operatingSystem.fullName:linux", qryCondStr);
            } else if (filterQuery.contains("operatingSystem:Linux")) {
                qryCondStr = "(operatingSystem.fullName:Linux OR operatingSystem.product:Linux OR  operatingSystem.category:Linux )";
                modifiedFilterQuery = modifiedFilterQuery.replace("operatingSystem.fullName:Linux", qryCondStr);
            } else if (filterQuery.contains("operatingSystem:'Linux'")) {
                qryCondStr = "(operatingSystem.fullName:'Linux' OR operatingSystem.product:'Linux' OR  operatingSystem.category:'Linux' )";
                modifiedFilterQuery = modifiedFilterQuery.replace("operatingSystem.fullName:'Linux'", qryCondStr);
            }else if (filterQuery.contains("operatingSystem:'linux'")) {
                qryCondStr = "(operatingSystem.fullName:'linux' OR operatingSystem.product:'linux' OR  operatingSystem.category:'linux' )";
                modifiedFilterQuery = modifiedFilterQuery.replace("operatingSystem.fullName:'linux'", qryCondStr);
            } else if (filterQuery.contains("operatingSystem:`linux`")) {
                qryCondStr = "(operatingSystem.fullName:`linux` OR operatingSystem.product:`linux` OR  operatingSystem.category:`linux` OR  operatingSystem.token1:`linux` OR  operatingSystem.category1:`linux`)";
                modifiedFilterQuery = modifiedFilterQuery.replace("operatingSystem.fullName:`linux`", qryCondStr);
            } else if (filterQuery.contains("operatingSystem:`Linux`")) {
                qryCondStr = "(operatingSystem.fullName:`Linux` OR operatingSystem.product:`Linux` OR  operatingSystem.category:`Linux` OR  operatingSystem.token1:`Linux` OR  operatingSystem.category1:`Linux`)";
                modifiedFilterQuery = modifiedFilterQuery.replace("operatingSystem.fullName:`Linux`", qryCondStr);
            } else if (filterQuery.contains("operatingSystem:\"Linux\"")) {
                qryCondStr = "(operatingSystem.fullName:'Linux' OR operatingSystem.product:'Linux' OR  operatingSystem.category:'Linux' )";
                modifiedFilterQuery = modifiedFilterQuery.replace("operatingSystem.fullName:\"Linux\"", qryCondStr);
            }else if (filterQuery.contains("operatingSystem:\"linux\"")) {
                qryCondStr = "(operatingSystem.fullName:'linux' OR operatingSystem.product:'linux' OR  operatingSystem.category:'linux' )";
                modifiedFilterQuery = modifiedFilterQuery.replace("operatingSystem.fullName:\"linux\"", qryCondStr);
            }

        }

        return modifiedFilterQuery;

    }

    /*
     * This method is to modify the filter query to handle hw.typingConfidence: HIGH/LOW/MEDIUM case insensitivity and unidentified bucket.
     */
    public String modifyFiltQryToHandleUnidentifiedBkt(String filter){
        String regex = "(and)|(AND)|(OR)|(And)|(OR not)|(and not)|(AND not)|(And not)|(or)|(or not)|(not)|(NOT)|(Not)";
        String finalFilt = "";

        String andSplitArr[] = filter.split(regex);
        int confidenceFilterCount=0;
        // System.out.print(str);
        for(String tempFiltStr : andSplitArr){
            String colonSplitArr[] = tempFiltStr.split(":");
            if(colonSplitArr.length > 1) {
                String filterKeyStr = colonSplitArr[0].trim();
                String filterValueStr = colonSplitArr[1].trim().toUpperCase();
                if ((filterKeyStr.equals( "hardware.typingConfidence" ) && (Constants.HIGH_LOW_MEDIUM_ARTIFACT_VALUES.contains(filterValueStr))) || (filterKeyStr.equals( "operatingSystem.typingConfidence" ) && (Constants.HIGH_LOW_MEDIUM_ARTIFACT_VALUES.contains(filterValueStr))) ) {
                    finalFilt = " " + filterKeyStr + ":"+ filterValueStr + " ";
                    filter = filter.replace(tempFiltStr,finalFilt);
                }else if(filterKeyStr.equals("operatingSystem.typingConfidence") && Constants.UNIDENTIFIED_ARTIFACT_VALUES.contains(filterValueStr)){
                    finalFilt=" operatingSystem is null ";
                    filter = filter.replace(tempFiltStr,finalFilt);
                }else if(filterKeyStr.equals("operatingSystem.typingConfidence") && Constants.STAR_ARTIFACT_VALUES.contains(filterValueStr) && andSplitArr.length == 1){
                    finalFilt=" operatingSystem is null ";
                    filter = filter + " OR "+finalFilt;
                }/*else if(filterKeyStr.equals("operatingSystem.typingConfidence") && Constants.STAR_ARTIFACT_VALUES.contains(filterValueStr) && andSplitArr.length > 1){
                    finalFilt=" operatingSystem is null ";
                    filter = filter.replace(tempFiltStr,finalFilt);
                }*/
                if(filterKeyStr.equals("operatingSystem.typingConfidence")) {
                    confidenceFilterCount++;
                }
            }
        }

        if(confidenceFilterCount>1){
            for(String token: Constants.FILTER_QRY_STR_ARTIFACT_VALUE)
                if(filter.contains(token)){
                    filter = filter.replace(token,"");
                }
        }

        return filter;

    }


    protected QqlInterpreter getQQLInterpreter() {
        return new QqlInterpreter(queryQqlFactory);
    }

}

