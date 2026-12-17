package uk.co.bbr.services.framework.sql;

import lombok.experimental.UtilityClass;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;

@UtilityClass
public class SqlExec {
    public static <T extends AbstractSqlDto> List<T> execute(EntityManager entityManager, String sql, Object param1, Object param2, Object param3, Object param4, Class<T> clazz) {
        List<T> returnData = new ArrayList<>();
        try {
            Query query = entityManager.createNativeQuery(sql);
            if (param1 != null) {
                query.setParameter(1, param1);
            }
            if (param2 != null) {
                query.setParameter(2, param2);
            }
            if (param3 != null) {
                query.setParameter(3, param3);
            }
            if (param4 != null) {
                query.setParameter(4, param4);
            }
            List<Object[]> queryResults = query.getResultList();

            for (Object[] columnList : queryResults) {
                Constructor<T> ctor = clazz.getConstructor(Object[].class);
                Object[] constructorParams = new Object[1];
                constructorParams[0] = columnList;
                T eachReturnObject = ctor.newInstance(constructorParams);
                returnData.add(eachReturnObject);
            }

            return returnData;
        } catch (Exception e) {
            throw new RuntimeException("SQL Failure, " + e.getMessage(), e);
        }
    }

    public static <T extends AbstractSqlDto> List<T> execute(EntityManager entityManager, String sql, Object param1, Object param2, Object param3, Class<T> clazz) {
        return execute(entityManager, sql, param1, param2, param3, null, clazz);
    }

    public static <T extends AbstractSqlDto> List<T> execute(EntityManager entityManager, String sql, Object param1, Object param2, Class<T> clazz) {
        return execute(entityManager, sql, param1, param2, null, null, clazz);
    }

    public static <T extends AbstractSqlDto> List<T> execute(EntityManager entityManager, String sql, Object param1, Class<T> clazz) {
            return execute(entityManager, sql, param1, null, null, null, clazz);
    }

    public static <T extends AbstractSqlDto> List<T> execute(EntityManager entityManager, String sql, Class<T> clazz) {
        return execute(entityManager, sql, null, null, null, null, clazz);
    }

    public static <T extends AbstractSqlDto> List<T> execute(EntityManager entityManager, String sql, Object[] params, Class<T> clazz) {
        List<T> returnData = new ArrayList<>();
        try {
            Query query = entityManager.createNativeQuery(sql);
            for (int i = 0; i < params.length; i++) {
                if (params[i] != null) {
                    query.setParameter(i + 1, params[i]);
                }
            }
            List<Object[]> queryResults = query.getResultList();

            for (Object[] columnList : queryResults) {
                Constructor<T> ctor = clazz.getConstructor(Object[].class);
                Object[] constructorParams = new Object[1];
                constructorParams[0] = columnList;
                T eachReturnObject = ctor.newInstance(constructorParams);
                returnData.add(eachReturnObject);
            }

            return returnData;
        } catch (Exception e) {
            throw new RuntimeException("SQL Failure, " + e.getMessage(), e);
        }
    }
}
