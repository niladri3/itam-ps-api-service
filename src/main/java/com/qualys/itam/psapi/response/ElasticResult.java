package com.qualys.itam.psapi.response;

import com.qualys.itam.psapi.dsservice.es.transformer.entity.TransformableEntity;
import com.qualys.itam.psapi.response.groupBy.GroupByServerFinalResponse;
import com.qualys.itam.psapi.response.groupBy.GroupByServiceFamilyFinalResponse;
import com.qualys.itam.psapi.response.groupBy.GroupByServiceFinalResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

/**
 * A POJO to hold ES Query response data
 */
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
@Data
public class ElasticResult implements TransformableEntity {

    /**
     * Not used in current Impl.
     * For future use cases.
     */
    private String scrollId;

    /**
     * Map of bucket name versus bucket count
     * Populated for Group Bys
     */
    private LinkedHashMap<String, Long> count = new LinkedHashMap<>();

    /**
     * List of attribute name versus attribute data.
     */
    private LinkedList<Map<String, Object>> data = new LinkedList<>();

    private Map<String, List<List>> histogramESResults = new HashMap<>();

    private LinkedHashMap<String, Object> genericCount = new LinkedHashMap<>();

    /**
     * Total count of matching records
     */
    private long totalCount = 0l;

    /**
     * Total count of buckets
     */
    private long bucketCount = 0l;

    /**
     * for storing result of group by family , doc count and total bytes
     */
    private List<FamilyTotalBytesGrpByResponse> familyTotalBytesList = new ArrayList<>();

    /**
     * for storing result of traffic details api
     */
    private List<TrafficDetailsEsResponse> trafficDetailsList = new ArrayList<>();

    /**
     * for storing result of traffic volume api
     */
    private List<TrafficVolumeEsResponse> trafficVolumeList = new ArrayList<>();

    /**
     * for storing result of group by detectedService , doc count
     */
    private List<DetectedServiceGrpByResponse> detectedServiceGrpByResList = new ArrayList<>();

    /**
     * for active asset Response
     */

    private List<ActiveAssetResponse> activeAssetResponses = new ArrayList<>();

    /**
     * GroupByServer Response
     */
    private GroupByServerFinalResponse groupByServerFinalResponse = new GroupByServerFinalResponse();

    /**
     * groupByDetectedService Response for groupBy API
     */

    private GroupByServiceFinalResponse groupByServiceFinalResponse = new GroupByServiceFinalResponse();

    /**
     * groupByServiceFamily Response for groupBy API
     */

    private GroupByServiceFamilyFinalResponse groupByServiceFamilyFinalResponse = new GroupByServiceFamilyFinalResponse();
}
