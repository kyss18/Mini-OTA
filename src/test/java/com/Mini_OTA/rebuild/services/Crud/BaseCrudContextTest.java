package com.Mini_OTA.rebuild.services.Crud;

import com.Mini_OTA.rebuild.controller.*;
import com.Mini_OTA.rebuild.domain.View;
import com.Mini_OTA.rebuild.error.exception.BadRequestException;
import com.Mini_OTA.rebuild.repository.ViewRepository;
import com.Mini_OTA.rebuild.search.repository.HotelSearchRepository;
import com.Mini_OTA.rebuild.service.*;
import com.Mini_OTA.rebuild.service.base.BaseCrudService;
import com.Mini_OTA.rebuild.service.crud.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Field;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// CrudServicesTest.md §11:
//   BASE-07 — an exception thrown by afterCreate / afterUpdate / afterDelete rolls the WHOLE
//             operation back (real Spring @Transactional proxy, real MySQL). A test-only
//             BaseCrudService over ViewRepository is registered for this.
//   BASE-10 — the Spring context starts and every controller receives the right service
//             (through its <X>Crud interface).
@Tag("mysql")
@SpringBootTest
@Import(BaseCrudContextTest.FailingConfig.class)
class BaseCrudContextTest {

    @MockitoBean
    private HotelSearchRepository hotelSearchRepository;
    @MockitoBean(name = "checkElasticsearch")
    private CommandLineRunner checkElasticsearch;

    @Autowired private ApplicationContext context;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ViewRepository viewRepository;
    @Autowired private FailingViewService failing;

    private String tag;

    // ---- test-only service: every after* hook can be switched to throw ----
    public static class FailingViewService extends BaseCrudService<View, Long, String, String, View, View> {
        boolean failAfterCreate, failAfterUpdate, failAfterDelete;

        public FailingViewService(ViewRepository repository) {
            super(repository);
        }

        @Override
        protected View toEntity(String name) {
            View v = new View();
            v.setName(name);
            v.setIcon("icon-base07");
            return v;
        }

        @Override
        protected void updateEntity(View entity, String name) {
            entity.setName(name);
        }

        @Override
        protected View toWriteResponse(View entity) {
            return entity;
        }

        @Override
        protected View toReadResponse(View entity) {
            return entity;
        }

        @Override
        protected void afterCreate(View entity) {
            if (failAfterCreate) throw new BadRequestException("afterCreate failed");
        }

        @Override
        protected void afterUpdate(View entity) {
            if (failAfterUpdate) throw new BadRequestException("afterUpdate failed");
        }

        @Override
        protected void afterDelete(View entity) {
            if (failAfterDelete) throw new BadRequestException("afterDelete failed");
        }
    }

    @TestConfiguration
    static class FailingConfig {
        @Bean
        FailingViewService failingViewService(ViewRepository viewRepository) {
            return new FailingViewService(viewRepository);
        }
    }

    @BeforeEach
    void setUp() {
        tag = UUID.randomUUID().toString().substring(0, 8);
        target().failAfterCreate = target().failAfterUpdate = target().failAfterDelete = false;
        cleanup();
    }

    @AfterEach
    void cleanup() {
        jdbc.update("DELETE FROM room_views WHERE view_id IN (SELECT id FROM views WHERE name LIKE 'CRUDIT\\_B07\\_%')");
        jdbc.update("DELETE FROM views WHERE name LIKE 'CRUDIT\\_B07\\_%'");
    }

    // Hook flags must be set on the TARGET: a CGLIB proxy has its own (unused) copy of the fields.
    private FailingViewService target() {
        return org.springframework.test.util.AopTestUtils.getTargetObject(failing);
    }

    private String name(String label) {
        return "CRUDIT_B07_" + tag + "_" + label;
    }

    private long viewsNamed(String n) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM views WHERE name = ?", Long.class, n);
    }

    // ------------------------------------------------------------------ BASE-07

    @Test
    void BASE_07_afterCreateThrows_rollsBack() {
        assertTrue(AopUtils.isAopProxy(failing), "the test service must be a transactional proxy");
        target().failAfterCreate = true;
        assertThrows(BadRequestException.class, () -> failing.create(name("C")));
        assertEquals(0, viewsNamed(name("C")), "insert must be rolled back");

        target().failAfterCreate = false;
        failing.create(name("C2"));
        assertEquals(1, viewsNamed(name("C2")), "control: without the failure the row is committed");
    }

    @Test
    void BASE_07_afterUpdateThrows_rollsBack() {
        View v = new View();
        v.setName(name("U"));
        v.setIcon("i");
        v = viewRepository.save(v);
        target().failAfterUpdate = true;
        Long id = v.getId();
        assertThrows(BadRequestException.class, () -> failing.update(id, name("U2")));
        assertEquals(name("U"), jdbc.queryForObject("SELECT name FROM views WHERE id = ?", String.class, id));
    }

    @Test
    void BASE_07_afterDeleteThrows_rollsBack() {
        View v = new View();
        v.setName(name("D"));
        v.setIcon("i");
        v = viewRepository.save(v);
        target().failAfterDelete = true;
        Long id = v.getId();
        assertThrows(BadRequestException.class, () -> failing.delete(id));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM views WHERE id = ?", Long.class, id), "delete must be rolled back");
    }

    // ------------------------------------------------------------------ BASE-10

    private void assertWired(Class<?> controllerType, String field, Class<?> crudInterface, Class<?> serviceType) throws Exception {
        Object controller = context.getBean(controllerType);
        Field f = AopUtils.getTargetClass(controller).getDeclaredField(field);
        assertEquals(crudInterface, f.getType(), controllerType.getSimpleName() + "." + field + " must be declared as " + crudInterface.getSimpleName());
        Object bean = ReflectionTestUtils.getField(AopUtils.isAopProxy(controller)
                ? org.springframework.test.util.AopTestUtils.getTargetObject(controller) : controller, field);
        assertNotNull(bean, controllerType.getSimpleName() + "." + field + " is null");
        assertEquals(serviceType, AopUtils.getTargetClass(bean), controllerType.getSimpleName() + " got the wrong service");
        assertTrue(crudInterface.isInstance(bean));
        assertSame(context.getBean(serviceType), bean, "controller must use the singleton service bean");
    }

    @Test
    void BASE_10_contextStarts_eachControllerGetsItsService() throws Exception {
        assertWired(RoomTypeController.class, "roomTypeService", RoomTypeCrud.class, RoomTypeService.class);
        assertWired(RoleController.class, "roleService", RoleCrud.class, RoleService.class);
        assertWired(DiscountController.class, "discountService", DiscountCrud.class, DiscountService.class);
        assertWired(UserController.class, "userService", UserCrud.class, UserService.class);
        assertWired(HotelController.class, "hotelService", HotelCrud.class, HotelService.class);
        assertWired(RoomController.class, "roomService", RoomCrud.class, RoomService.class);
        assertWired(ReviewController.class, "reviewService", ReviewCrud.class, ReviewService.class);
        assertWired(AmenityController.class, "amenityService", AmenityCrud.class, AmenityService.class);
        assertWired(ViewController.class, "viewService", ViewCrud.class, ViewService.class);
    }
}
