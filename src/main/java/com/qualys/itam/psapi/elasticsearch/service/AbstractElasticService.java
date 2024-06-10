package com.qualys.itam.psapi.elasticsearch.service;

import com.qualys.elasticsearch.QueryQqlFactory;
import com.qualys.elasticsearch.service.ElasticSearchFactory;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.config.SearchTokenMapping;
import com.qualys.itam.psapi.util.Constants;
import com.qualys.qql.QqlInterpreter;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.client.Client;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;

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
    protected ElasticSearchConfig esConfig;

    @Autowired
    protected ElasticSearchFactory elasticSearchFactory;

    @Autowired
    private SearchTokenMapping searchTokenMappingConfig;

    @Autowired
    protected ITAMPSApiMonitoringConfig monitoringConfig;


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
    protected QqlInterpreter getQQLInterpreter() {
        return new QqlInterpreter(queryQqlFactory);
    }

}

