package com.inttra.mercury.database;

import com.google.common.base.Strings;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.jdbc.SQL;

import java.util.Collections;
import java.util.List;

@Slf4j
public class DatabaseUtils {

    /**
     * Prep function for queries with sort order.
     * Current SQL implementation does not support adding sort order, here 'asc' or 'desc' is added as sort column at the last
     * and then "," (comma) is removed.
     * @param sqlStatement
     * @return
     */
    public static String addSortFeatureAndGenerateSQLString(SQL sqlStatement, List<String> sortByFieldNames, String sortOrder) {
        if (sqlStatement == null) {
            throw new IllegalArgumentException("SQL Statement cannot be null");
        }

        if(sortByFieldNames != null && !sortByFieldNames.isEmpty()) {
            String sortOrd = "desc".equalsIgnoreCase(sortOrder) ? "desc" : "asc";

            sortByFieldNames.stream()
                    .filter(str -> !Strings.isNullOrEmpty(str))
                    .forEach(field -> {
                        sqlStatement.ORDER_BY(field);
                    });

            sqlStatement.ORDER_BY(sortOrd); // adding sort order as column
        }

        return sqlStatement.toString().replace(", asc", " asc").replace(", desc", " desc");
    }

    /**
     *  Returns the paginated result set.
     * @param sourceList
     * @param offSet
     * @param limit
     * @param <T>
     * @return
     */
    public static <T> List<T> paginate(List<T> sourceList, int offSet, int limit) {
        if(sourceList == null || offSet > sourceList.size()) {
            return Collections.emptyList();
        }

        int toIndex = offSet + limit > sourceList.size() ? sourceList.size() : offSet + limit;
        return sourceList.subList(offSet, toIndex);
    }

}
