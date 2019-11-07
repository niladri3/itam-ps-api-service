package com.qualys.itam.psapi.elasticsearch.transformer;

import com.qualys.itam.psapi.elasticsearch.transformer.entity.TransformableEntity;

/**
 * Created by dkumar on 11/05/2019(mm-dd-yyyy).
 */

public interface Transformer<T extends TransformableEntity>  {

    public String decorateGroupByField(String field);
    public T transformResult(T t);


}
