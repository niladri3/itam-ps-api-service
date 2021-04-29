package com.qualys.itam.psapi.response.activate.unmanaged.assets;

import lombok.Data;
import sun.nio.ch.Net;

@Data
public class Network {
    Long id;
    String name;
    Boolean assigned=false;
    @Override
    public boolean equals(Object o){
        if(o instanceof Network && ((Network) o).getId().equals(this.getId()))
            return true;
        return false;
    }
    @Override
    public int hashCode(){
        return this.getId().hashCode();
    }
}
