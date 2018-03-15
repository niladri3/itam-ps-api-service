package com.qualys.itam.psapi.util;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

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
}
