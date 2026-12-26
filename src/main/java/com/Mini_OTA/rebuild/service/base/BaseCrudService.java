package com.Mini_OTA.rebuild.service.base;

import com.Mini_OTA.rebuild.error.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

public abstract class BaseCrudService<E, ID, C, U, W, R> implements CrudService<ID, C, U, W, R> {

    protected final JpaRepository<E, ID> repository;

    protected BaseCrudService(JpaRepository<E, ID> repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public W create(C request) {
        validateCreate(request);
        E entity = toEntity(request);
        E saved = repository.save(entity);
        afterCreate(saved);
        return toWriteResponse(saved);
    }

    @Override
    @Transactional
    public W update(ID id, U request) {
        E entity = getEntity(id);
        validateUpdate(entity, request);
        updateEntity(entity, request);
        E saved = repository.save(entity);
        afterUpdate(saved);
        return toWriteResponse(saved);
    }

    @Override
    @Transactional
    public void delete(ID id) {
        E entity = getEntity(id);
        validateDelete(entity);
        beforeDelete(entity);
        repository.delete(entity);
        afterDelete(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public R findById(ID id) {
        E entity = getEntity(id);
        validateRead(entity);
        return toReadResponse(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<R> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(this::toReadResponse);
    }

    protected E getEntity(ID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found"));
    }

    protected void validateCreate(C request) {
    }

    protected void validateUpdate(E entity, U request) {
    }

    protected void validateDelete(E entity) {
    }

    protected void validateRead(E entity) {
    }

    protected void beforeDelete(E entity) {
    }

    protected void afterCreate(E entity) {
    }

    protected void afterUpdate(E entity) {
    }

    protected void afterDelete(E entity) {
    }

    protected abstract E toEntity(C request);

    protected abstract void updateEntity(E entity, U request);

    protected abstract W toWriteResponse(E entity);

    protected abstract R toReadResponse(E entity);
}
