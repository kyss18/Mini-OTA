package com.Mini_OTA.rebuild.service.base;

import com.Mini_OTA.rebuild.error.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Template-method base for CRUD services.
 * <pre>
 * create  : validateCreate(C) → toEntity(C) → save → afterCreate(E) → toWriteResponse(E)
 * update  : getEntity(id) → validateUpdate(E, U) → updateEntity(E, U) → save → afterUpdate(E) → toWriteResponse(E)
 * delete  : getEntity(id) → validateDelete(E) → beforeDelete(E) → repository.delete(E) → afterDelete(E)
 * findById: getEntity(id) → validateRead(E) → toReadResponse(E)
 * findAll : repository.findAll(pageable).map(toReadResponse)
 * </pre>
 * Rules:
 * <ol>
 *   <li>Hooks are resolved by runtime polymorphism: the template calls the subclass override.</li>
 *   <li>A hook rejects a request by throwing an unchecked {@code AppException}
 *       (BadRequest/NotFound/Conflict/Forbidden...); it escapes the {@code @Transactional}
 *       template, so Spring rolls the whole operation back.</li>
 *   <li>{@code after*} hooks run inside the transaction, i.e. before commit; work that must
 *       only happen after commit has to register a transaction synchronization itself.</li>
 *   <li>Template methods are not final: override them (e.g. {@code findAll} when filtering
 *       by hotel/owner is needed, {@code update} when the "before" state matters).</li>
 *   <li>Audit fields (createdAt/By, updatedAt/By) are filled by JPA auditing — never set
 *       them in {@code toEntity} / {@code updateEntity}.</li>
 * </ol>
 *
 * @param <E>  entity type
 * @param <ID> primary key type
 * @param <C>  create request DTO
 * @param <U>  update request DTO
 * @param <W>  write response DTO
 * @param <R>  read response DTO
 */
public abstract class BaseCrudService<E, ID, C, U, W, R> implements CrudService<ID, C, U, W, R> {

    protected final JpaRepository<E, ID> repository;

    protected BaseCrudService(JpaRepository<E, ID> repository) {
        this.repository = repository;
    }

    // ---- template methods ----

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

    /**
     * Loads the entity or throws 404 "Resource not found". Override to use a scoped/fetching
     * query or a resource-specific message/status.
     */
    protected E getEntity(ID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found"));
    }

    // ---- optional validation hooks (default: no-op) ----

    protected void validateCreate(C request) {
    }

    protected void validateUpdate(E entity, U request) {
    }

    protected void validateDelete(E entity) {
    }

    protected void validateRead(E entity) {
    }

    // ---- optional business hooks (default: no-op, run before commit) ----

    /** Clean up related data (detach relations, delete media/children) before the row is deleted. */
    protected void beforeDelete(E entity) {
    }

    protected void afterCreate(E entity) {
    }

    protected void afterUpdate(E entity) {
    }

    protected void afterDelete(E entity) {
    }

    // ---- required mapping methods ----

    protected abstract E toEntity(C request);

    protected abstract void updateEntity(E entity, U request);

    protected abstract W toWriteResponse(E entity);

    protected abstract R toReadResponse(E entity);
}
