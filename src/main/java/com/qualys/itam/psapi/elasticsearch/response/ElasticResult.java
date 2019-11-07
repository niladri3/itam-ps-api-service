package com.qualys.itam.psapi.elasticsearch.response;

import com.qualys.itam.psapi.elasticsearch.transformer.entity.TransformableEntity;
import lombok.*;

import java.util.*;

/*
@ToString
public class ElasticResult {
    private String scrollId;
    private LinkedHashMap<String, Long> count;
    private LinkedList<Map<String,Object>> data;
    private long totalCount;
    public static String COUNT = "count";

    public ElasticResult() {
        count = new LinkedHashMap<>();
        totalCount = 0l;
    }

    public Map<String, Long> getCount() {
        return count;
    }

    public void setCount(LinkedHashMap<String, Long> count) {
        this.count = count;
    }

    public List<Map<String, Object>> getData() {
        return data;
    }

    public void setData(LinkedList<Map<String, Object>> data) {
        this.data = data;
    }

    public long getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(long totalCount) {
        this.totalCount = totalCount;
    }

    public String getScrollId() {
        return scrollId;
    }

    public void setScrollId(String scrollId) {
        this.scrollId = scrollId;
    }
}
*/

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
