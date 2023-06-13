package com.inttra.mercury.dynamo.respository;

import com.inttra.mercury.dynamo.respository.exception.DBRecordNotFoundException;

import java.util.List;
import java.util.Optional;

public interface CrudRepository<T, ID> {

    Optional<T> findOne(ID id);

    List<T> findAll(Iterable<ID> ids);

    <S extends T> S save(S entity);

    <S extends T> S saveIfNotExist(S entity);

    <S extends T> List<S> save(Iterable<S> entities);

    boolean exists(ID id);

    List<T> findAll();

    long count();

    void deleteById(ID id) throws DBRecordNotFoundException;

    void delete(T entity);

    void delete(Iterable<? extends T> entities);

    void deleteAll();

}
