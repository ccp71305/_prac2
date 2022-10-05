package com.inttra.mercury.database.mapper.aurora;

import org.apache.ibatis.annotations.Select;

/**
 *
 */
public interface DatabaseHealthCheckMapper {

    @Select("select 1 from dual")
    int ping();
}
