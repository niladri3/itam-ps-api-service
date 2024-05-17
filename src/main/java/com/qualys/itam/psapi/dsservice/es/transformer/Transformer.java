package com.qualys.itam.psapi.dsservice.es.transformer;

import com.qualys.itam.psapi.dsservice.es.transformer.entity.TransformableEntity;


/**
 * Created by dkumar on 11/05/2020(mm-dd-yyyy).
 */

public interface Transformer<T extends TransformableEntity> {

    public String decorateGroupByField(String field);

    public T transformResult(T t);


}
