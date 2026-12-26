package com.Mini_OTA.rebuild.service.base;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CrudService<ID, C, U, W, R> {
    W create(C request);

    W update(ID id, U request);

    void delete(ID id);

    R findById(ID id);

    Page<R> findAll(Pageable pageable);
}
