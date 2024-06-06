package com.qualys.itam.psapi.helper;


import com.qualys.itam.psapi.response.helper.GroupByFamily;
import com.qualys.itam.psapi.response.helper.GroupByServer;
import com.qualys.itam.psapi.response.helper.GroupByService;

import java.util.Comparator;

public class TotalTrafficComparator implements Comparator<Object> {
    @Override
    public int compare(Object o1, Object o2) {
        Class<? extends Number> c = (Class<? extends Number>) o1.getClass();
        System.out.print("class name is " + c);
        if (o1.getClass().getName().equalsIgnoreCase("com.qualys.itam.api.response.helper.GroupByServer")) {
            GroupByServer obj1 = (GroupByServer) o1;
            GroupByServer obj2 = (GroupByServer) o2;
            if (obj2.getTotalVolume() > obj1.getTotalVolume()) {
                return 1;
            } else if (obj2.getTotalVolume() < obj1.getTotalVolume()) {
                return -1;
            } else {
                return 0;
            }
        } else if (o1.getClass().getName().equalsIgnoreCase("com.qualys.itam.api.response.helper.GroupByService")) {
            GroupByService obj1 = (GroupByService) o1;
            GroupByService obj2 = (GroupByService) o2;
            if (obj2.getTotal() > obj1.getTotal()) {
                return 1;
            } else if (obj2.getTotal() < obj1.getTotal()) {
                return -1;
            } else {
                return 0;
            }
        } else if (o1.getClass().getName().equalsIgnoreCase("com.qualys.itam.api.response.helper.GroupByFamily")) {
            GroupByFamily obj1 = (GroupByFamily) o1;
            GroupByFamily obj2 = (GroupByFamily) o2;
            if (obj2.getTotal() > obj1.getTotal()) {
                return 1;
            } else if (obj2.getTotal() < obj1.getTotal()) {
                return -1;
            } else {
                return 0;
            }
        }

        return 0;
    }
}
