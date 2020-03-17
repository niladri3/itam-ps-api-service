package com.qualys.itam.psapi.response;

import com.qualys.itam.psapi.elasticsearch.response.ElasticResult;
import lombok.*;
import org.elasticsearch.search.SearchHits;
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Data
public class TrafficSearchResponse extends ElasticResult {
   protected SearchHits searchHits;
}
