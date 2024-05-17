package com.qualys.itam.psapi.response;

import lombok.*;
import org.elasticsearch.search.SearchHits;
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Data
public class TrafficSearchResponse extends ElasticResult {
   protected SearchHits searchHits;
}
