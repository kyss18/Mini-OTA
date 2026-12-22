package com.Mini_OTA.rebuild.services.Crud;

import com.Mini_OTA.rebuild.error.exception.BadRequestException;
import com.Mini_OTA.rebuild.error.exception.ConflictException;
import com.Mini_OTA.rebuild.error.exception.ForbiddenException;
import com.Mini_OTA.rebuild.error.exception.ResourceNotFoundException;
import com.Mini_OTA.rebuild.service.base.BaseCrudService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// CrudServicesTest.md §11 BASE-01..09 — pure Mockito, no Spring context (runs with -PunitOnly).
// A recording subclass of BaseCrudService logs every hook call; the repository is a mock that
// logs save / delete into the same journal, so the exact order of the template is asserted.
// BASE-07 (rollback) and BASE-10 (context wiring) need Spring: BaseCrudContextTest.
class BaseCrudServiceTest {

    // ---- tiny domain for the template ----
    static final class Item {
        Long id;
        String name;

        Item(Long id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    record CreateReq(String name) {
    }

    record UpdateReq(String name) {
    }

    record WriteRes(Long id, String name) {
    }

    record ReadRes(Long id, String name) {
    }

    @SuppressWarnings("unchecked")
    private final JpaRepository<Item, Long> repository = mock(JpaRepository.class);
    private final List<String> journal = new ArrayList<>();

    // Overrides EVERY optional hook and records it; each can be told to throw.
    class RecordingService extends BaseCrudService<Item, Long, CreateReq, UpdateReq, WriteRes, ReadRes> {
        RuntimeException failValidateCreate, failValidateUpdate, failValidateDelete, failValidateRead;
        RuntimeException failAfterCreate, failAfterUpdate, failAfterDelete;

        RecordingService(JpaRepository<Item, Long> repo) {
            super(repo);
        }

        @Override
        protected Item getEntity(Long id) {
            journal.add("getEntity");
            return super.getEntity(id);
        }

        @Override
        protected void validateCreate(CreateReq request) {
            journal.add("validateCreate");
            if (failValidateCreate != null) throw failValidateCreate;
        }

        @Override
        protected void validateUpdate(Item entity, UpdateReq request) {
            journal.add("validateUpdate");
            if (failValidateUpdate != null) throw failValidateUpdate;
        }

        @Override
        protected void validateDelete(Item entity) {
            journal.add("validateDelete");
            if (failValidateDelete != null) throw failValidateDelete;
        }

        @Override
        protected void validateRead(Item entity) {
            journal.add("validateRead");
            if (failValidateRead != null) throw failValidateRead;
        }

        @Override
        protected void beforeDelete(Item entity) {
            journal.add("beforeDelete");
        }

        @Override
        protected void afterCreate(Item entity) {
            journal.add("afterCreate");
            if (failAfterCreate != null) throw failAfterCreate;
        }

        @Override
        protected void afterUpdate(Item entity) {
            journal.add("afterUpdate");
            if (failAfterUpdate != null) throw failAfterUpdate;
        }

        @Override
        protected void afterDelete(Item entity) {
            journal.add("afterDelete");
            if (failAfterDelete != null) throw failAfterDelete;
        }

        @Override
        protected Item toEntity(CreateReq request) {
            journal.add("toEntity");
            return new Item(null, request.name());
        }

        @Override
        protected void updateEntity(Item entity, UpdateReq request) {
            journal.add("updateEntity");
            entity.name = request.name();
        }

        @Override
        protected WriteRes toWriteResponse(Item entity) {
            journal.add("toWriteResponse");
            return new WriteRes(entity.id, entity.name);
        }

        @Override
        protected ReadRes toReadResponse(Item entity) {
            journal.add("toReadResponse");
            return new ReadRes(entity.id, entity.name);
        }
    }

    // Overrides ONLY the abstract mapping methods (BASE-09).
    class MinimalService extends BaseCrudService<Item, Long, CreateReq, UpdateReq, WriteRes, ReadRes> {
        MinimalService(JpaRepository<Item, Long> repo) {
            super(repo);
        }

        @Override
        protected Item toEntity(CreateReq request) {
            return new Item(null, request.name());
        }

        @Override
        protected void updateEntity(Item entity, UpdateReq request) {
            entity.name = request.name();
        }

        @Override
        protected WriteRes toWriteResponse(Item entity) {
            return new WriteRes(entity.id, entity.name);
        }

        @Override
        protected ReadRes toReadResponse(Item entity) {
            return new ReadRes(entity.id, entity.name);
        }
    }

    private RecordingService service;
    private final Item stored = new Item(1L, "stored");

    @BeforeEach
    void setUp() {
        service = new RecordingService(repository);
        when(repository.save(any(Item.class))).thenAnswer(inv -> {
            journal.add("save");
            Item item = inv.getArgument(0);
            if (item.id == null) item.id = 42L;
            return item;
        });
        doAnswer(inv -> {
            journal.add("delete");
            return null;
        }).when(repository).delete(any(Item.class));
        when(repository.findById(1L)).thenReturn(Optional.of(stored));
        when(repository.findById(404L)).thenReturn(Optional.empty());
    }

    @Test
    void BASE_01_create_valid_callsHooksInOrder() {
        WriteRes res = service.create(new CreateReq("new"));
        assertEquals(List.of("validateCreate", "toEntity", "save", "afterCreate", "toWriteResponse"), journal);
        assertEquals(new WriteRes(42L, "new"), res);
    }

    @Test
    void BASE_02_create_validateCreateThrows_noToEntitySaveAfterCreate() {
        service.failValidateCreate = new ConflictException("dup");
        assertThrows(ConflictException.class, () -> service.create(new CreateReq("dup")));
        assertEquals(List.of("validateCreate"), journal);
        verify(repository, never()).save(any());
    }

    @Test
    void BASE_03_update_valid_callsHooksInOrder() {
        WriteRes res = service.update(1L, new UpdateReq("renamed"));
        assertEquals(List.of("getEntity", "validateUpdate", "updateEntity", "save", "afterUpdate", "toWriteResponse"), journal);
        assertEquals(new WriteRes(1L, "renamed"), res);
        verify(repository).save(stored);
    }

    @Test
    void BASE_04_update_validateUpdateThrows_noUpdateEntityNoSave() {
        service.failValidateUpdate = new ForbiddenException("no");
        assertThrows(ForbiddenException.class, () -> service.update(1L, new UpdateReq("x")));
        assertEquals(List.of("getEntity", "validateUpdate"), journal);
        assertEquals("stored", stored.name, "entity must not be modified");
        verify(repository, never()).save(any());
    }

    @Test
    void BASE_05_delete_valid_callsHooksInOrder() {
        service.delete(1L);
        assertEquals(List.of("getEntity", "validateDelete", "beforeDelete", "delete", "afterDelete"), journal);
        verify(repository).delete(stored);
    }

    @Test
    void BASE_06_delete_validateDeleteThrows_notDeleted() {
        service.failValidateDelete = new ConflictException("in use");
        assertThrows(ConflictException.class, () -> service.delete(1L));
        assertEquals(List.of("getEntity", "validateDelete"), journal);
        verify(repository, never()).delete(any());
        verify(repository, never()).deleteById(any());
    }

    // BASE-07 at unit level: an after* failure propagates out of the template (so the
    // surrounding @Transactional rolls back — proven against MySQL in BaseCrudContextTest).
    @Test
    void BASE_07_afterHookThrows_exceptionPropagates_noResponseBuilt() {
        service.failAfterCreate = new BadRequestException("after create");
        assertThrows(BadRequestException.class, () -> service.create(new CreateReq("x")));
        assertFalse(journal.contains("toWriteResponse"));

        journal.clear();
        service.failAfterUpdate = new BadRequestException("after update");
        assertThrows(BadRequestException.class, () -> service.update(1L, new UpdateReq("x")));
        assertFalse(journal.contains("toWriteResponse"));

        journal.clear();
        service.failAfterDelete = new BadRequestException("after delete");
        assertThrows(BadRequestException.class, () -> service.delete(1L));
        assertEquals("afterDelete", journal.get(journal.size() - 1));
    }

    @Test
    void BASE_08_findById_callsValidateRead_returnsR() {
        ReadRes res = service.findById(1L);
        assertEquals(List.of("getEntity", "validateRead", "toReadResponse"), journal);
        assertEquals(new ReadRes(1L, "stored"), res);
    }

    @Test
    void BASE_08b_findById_validateReadThrows_noResponse() {
        service.failValidateRead = new ResourceNotFoundException("hidden");
        assertThrows(ResourceNotFoundException.class, () -> service.findById(1L));
        assertEquals(List.of("getEntity", "validateRead"), journal);
    }

    @Test
    void BASE_08c_getEntity_missing_resourceNotFound() {
        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> service.findById(404L));
        assertEquals("Resource not found", ex.getMessage());
        assertEquals(List.of("getEntity"), journal);
    }

    @Test
    void BASE_09_noOptionalHooksOverridden_stillWorks() {
        MinimalService minimal = new MinimalService(repository);
        assertEquals(new WriteRes(42L, "a"), minimal.create(new CreateReq("a")));
        assertEquals(new WriteRes(1L, "b"), minimal.update(1L, new UpdateReq("b")));
        assertEquals(new ReadRes(1L, "b"), minimal.findById(1L));
        minimal.delete(1L);
        verify(repository).delete(stored);

        Pageable page = PageRequest.of(0, 10);
        when(repository.findAll(page)).thenReturn(new PageImpl<>(List.of(stored), page, 1));
        Page<ReadRes> all = minimal.findAll(page);
        assertEquals(List.of(new ReadRes(1L, "b")), all.getContent());
    }
}
