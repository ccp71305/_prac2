package com.inttra.mercury.converter;

import com.google.common.base.Strings;
import com.inttra.mercury.util.JsonSupport;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Json to contract Type handler.
 * This Handler can be used to Persist data as Json/String in DB and can be retrieved as Object during read.
 * @param <T>
 */
public abstract class JsonToContractTypeHandler<T> extends BaseTypeHandler<T> {

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, T parameter, JdbcType jdbcType) throws SQLException {
        String jsonString = JsonSupport.toJsonString(parameter);
        ps.setString(i, jsonString);
    }

    /**
     * Gets the nullable result.
     *
     * @param rs         the rs
     * @param columnName Colunm name, when configuration <code>useColumnLabel</code> is <code>false</code>
     * @return the nullable result
     * @throws SQLException the SQL exception
     */
    @Override
    public T getNullableResult(ResultSet rs, String columnName) throws SQLException {
        String resultStr = rs.getString(columnName);
        resultStr = Strings.isNullOrEmpty(resultStr) ? JsonSupport.EMPTY_OBJ : resultStr;
        return JsonSupport.fromJson(resultStr, getType());
    }

    @Override
    public T getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        String resultStr = rs.getString(columnIndex);
        resultStr = Strings.isNullOrEmpty(resultStr) ? JsonSupport.EMPTY_OBJ : resultStr;
        return JsonSupport.fromJson(resultStr, getType());
    }

    @Override
    public T getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        String resultStr = cs.getString(columnIndex);
        resultStr = Strings.isNullOrEmpty(resultStr) ? JsonSupport.EMPTY_OBJ : resultStr;
        return JsonSupport.fromJson(resultStr, getType());
    }

    /**
     * Implements the class type
     * @return
     */
    public abstract Class<T> getType();
}
