package com.Mini_OTA.rebuild.service.base;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Generic CRUD contract seen by controllers. The entity type is deliberately absent:
 * callers only deal with DTOs.
 *
 * @param <ID> primary key type
 * @param <C>  create request DTO
 * @param <U>  update request DTO
 * @param <W>  write response DTO (create / update)
 * @param <R>  read response DTO (findById / findAll)
 */
public interface CrudService<ID, C, U, W, R> {
    W create(C request);

    W update(ID id, U request);

    void delete(ID id);

    R findById(ID id);

    Page<R> findAll(Pageable pageable);
}
