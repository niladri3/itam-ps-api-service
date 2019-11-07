package com.qualys.itam.psapi.manager.impl;

import com.datastax.driver.mapping.MappingManager;
import com.qualys.itam.ps.datastore.accessors.AssetDetailsAccessor;
import com.qualys.itam.ps.datastore.accessors.FeedbackDetailsAccessor;
import com.qualys.itam.ps.datastore.accessors.TrafficDetailsAccessor;
import com.qualys.itam.psapi.manager.MappingManagerRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Repository;

@Repository
public class MappingManagerRepoImpl implements MappingManagerRepo {

    @Autowired
    MappingManager mappingManager;
    @Override
    @Bean
    @Qualifier("AssetDetailsAccessor")
    public AssetDetailsAccessor getAssetDetailsAccessor() {
        return (AssetDetailsAccessor)mappingManager.createAccessor(AssetDetailsAccessor.class);
    }

   /* @Override
    @Bean
    @Qualifier("TrafficDetailsAccessor")
    public TrafficDetailsAccessor getTrafficDetailsAccessor(){
        return mappingManager.createAccessor(TrafficDetailsAccessor.class);
    }
*/
    @Override
    @Bean
    @Qualifier("FeedbackDetailsAccessor")
    public FeedbackDetailsAccessor getFeedbackDetailAccessor() {
        return mappingManager.createAccessor(FeedbackDetailsAccessor.class);
    }
}
