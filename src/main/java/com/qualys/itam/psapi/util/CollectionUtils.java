package com.qualys.itam.psapi.util;

import java.util.*;

public class CollectionUtils {
    public static <T> T[] getArray(T... tArr) {
        return tArr;
    }

    public static <T> List<T> getList(T... tArr) {
        return Arrays.asList(tArr);
    }

    public static <T> boolean isNullOrEmpty(Collection<T> collection) {
        return collection == null || collection.isEmpty();
    }

    // function to sort hashmap by values
    public static LinkedHashMap<String, Long> sortByValue(LinkedHashMap<String, Long> hm)
    {
        // Create a list from elements of LinkedHashMap
        List<Map.Entry<String, Long> > list =
                new LinkedList<Map.Entry<String, Long> >(hm.entrySet());

        // Sort the list
        Collections.sort(list, new Comparator<Map.Entry<String, Long> >() {
            public int compare(Map.Entry<String, Long> o1,
                               Map.Entry<String, Long> o2)
            {
                return (o2.getValue()).compareTo(o1.getValue());
            }
        });

        // put data from sorted list to hashmap
        LinkedHashMap<String, Long> temp = new LinkedHashMap<String, Long>();
        for (Map.Entry<String, Long> aa : list) {
            temp.put(aa.getKey(), aa.getValue());
        }
        return temp;
    }

}
