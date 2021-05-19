package com.qualys.itam.psapi.elasticsearch.response;

import com.qualys.itam.psapi.elasticsearch.transformer.entity.TransformableEntity;
import lombok.*;

import java.util.*;


/**
 * A POJO to hold ES Query response data
 */
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
@Data
public class ElasticResult  implements TransformableEntity {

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

    public static String COUNT = "count";

}
