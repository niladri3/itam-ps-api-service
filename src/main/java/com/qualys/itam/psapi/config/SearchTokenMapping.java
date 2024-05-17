package com.qualys.itam.psapi.config;

import com.qualys.itam.psapi.util.Constants;
import lombok.Data;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;


@Data
@Configuration
@ConfigurationProperties(prefix = "search")
@EnableConfigurationProperties
@Slf4j
public class SearchTokenMapping {

    @Getter
    private Map<String, String> searchTokens = new LinkedHashMap<>();

    public List<String> trafficValueTokens = new ArrayList<String>(){{
        add(Constants.trafficSummaryTokens.get("traffic.ingress"));
        add(Constants.trafficSummaryTokens.get("traffic.egress"));
    }};

    @Getter
    private Map<Pattern, String> tokenPatternMap = new LinkedHashMap<>();

    @Getter
    private Map<String, String> nestedSearchTokens = new LinkedHashMap<String, String>() {{
        put("(\\baccounts\\s*?:\\s*?\\()(?<replacegroup>.*?)(:.*?\\)\\s|:.*?\\)$)", "asset.$1 name $3");
        put("(\\binterfaces\\b)(.*?:.*?\\(.*?\\)\\s|.*?:.*?\\(.*?\\)$)", "interface $2");
        put("(\\bservices\\b)(.*?:.*?\\(.*?\\)\\s|.*?:.*?\\(.*?\\)$)", "service $2");
        put("(\\bprocessors\\b)(.*?:.*?\\(.*?\\)\\s|.*?:.*?\\(.*?\\)$)", "processor $2");
        put("(\\bopenPorts\\b)(.*?:.*?\\(.*?\\)\\s|.*?:.*?\\(.*?\\)$)", "openPort $2");
        // cloudProvider fields manipulation (ITAM-1509)
        put("(\\baws\\s*?:\\s*?\\()(?<replacegroup>.*?)(:.*?\\)\\s|:.*?\\)$)", "cloudProvider.$1 $2 $3");
        // put("((?<!\\.)\\baws\\.\\w+(\\.\\w+)*\\b)(\\s*?:\\s*?)(\\w+\\b)", "cloudProvider.$1 $3 $4");
        put("((?<!\\.)\\baws\\.\\w+(\\.\\w+)*\\b)(\\s*?:\\s*?)", "cloudProvider.$1 $3");
        put("(\\bazure\\s*?:\\s*?\\()(?<replacegroup>.*?)(:.*?\\)\\s|:.*?\\)$)", "cloudProvider.$1 $2 $3");
        //put("((?<!\\.)\\bazure\\.\\w+(\\.\\w+)*\\b)(\\s*?:\\s*?)(\\w+\\b)", "cloudProvider.$1 $3 $4");
        put("((?<!\\.)\\bazure\\.\\w+(\\.\\w+)*\\b)(\\s*?:\\s*?)", "cloudProvider.$1 $3 ");
        put("(\\bgcp\\s*?:\\s*?\\()(?<replacegroup>.*?)(:.*?\\)\\s|:.*?\\)$)", "cloudProvider.$1 $2 $3");
        //put("((?<!\\.)\\bgcp\\.\\w+(\\.\\w+)*\\b)(\\s*?:\\s*?)(\\w+\\b)", "cloudProvider.$1 $3 $4");
        put("((?<!\\.)\\bgcp\\.\\w+(\\.\\w+)*\\b)(\\s*?:\\s*?)" ,"cloudProvider.$1 $3 " );
        // ITAM-1619/ITAM-2528/ITAM-2559/ITAM-2526 : Replace 'name' with 'searchName' in software queries.
        //put("(\\b(software\\s*:\\s*(\\(((.*)\\b((name\\s*:\\s*)+)(.*))\\))))", "software:($5 fullName:$8)");
    }};


    public String getESToken(String searchToken) {
        return searchTokens.get(searchToken);
    }

    @PostConstruct
    public void initPatterns() {
        for (Map.Entry<String, String> entry : nestedSearchTokens.entrySet()) {
            tokenPatternMap.put(Pattern.compile(entry.getKey()), entry.getValue());
        }
    }
}