package com.Mini_OTA.rebuild.services.Discount;

import com.Mini_OTA.rebuild.component.DiscountRoomTypeMigration;
import com.Mini_OTA.rebuild.domain.Discounts;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Tag("mysql")
@ExtendWith(OutputCaptureExtension.class)
class DiscountRoomTypeMigrationIntegrationTest extends DiscountFixture {
    @Autowired
    private DiscountRoomTypeMigration migration;

    private Room room101;
    private Room room102;

    @BeforeEach
    void buildLegacyTable() {
        room101 = a1;
        room102 = sameTypeRoom(room101, "102");
        createLegacyTable();
    }

    @AfterEach
    void dropLegacyTable() {
        jdbc.execute("DROP TABLE IF EXISTS discount_rooms");
    }

    private void createLegacyTable() {
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS discount_rooms (
                    discount_id BIGINT NOT NULL,
                    room_id BIGINT NOT NULL,
                    PRIMARY KEY (discount_id, room_id))
                """);
    }

    private Room sameTypeRoom(Room sibling, String number) {
        Room room = new Room();
        room.setRoomNumber(number);
        room.setRoomType(sibling.getRoomType());
        room.setHotel(sibling.getHotel());
        return roomRepository.save(room);
    }

    private Discounts legacyDiscount(String label, Room... rooms) {
        Discounts discount = insertDiscount(hotelA, uname(label), DiscountUnit.PERCENT, "20", D, D.plusDays(1), true);
        linkLegacy(discount, rooms);
        return discount;
    }

    private void linkLegacy(Discounts discount, Room... rooms) {
        for (Room room : rooms) {
            jdbc.update("INSERT INTO discount_rooms (discount_id, room_id) VALUES (?, ?)", discount.getId(), room.getId());
        }
    }

    private List<Long> migratedRoomTypes(Discounts discount) {
        return jdbc.queryForList("SELECT room_type_id FROM discount_room_types WHERE discount_id = ? ORDER BY room_type_id",
                Long.class, discount.getId());
    }

    private boolean legacyTableExists() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.TABLES "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'discount_rooms'", Long.class) > 0;
    }

    private String partialWarning(Discounts discount) {
        return "discount " + discount.getId() + " covered only";
    }

    @Test
    void discountOnRoom101_movesToItsRoomType_andAppliesToTheOtherRooms(CapturedOutput output) throws Exception {
        Discounts discount = legacyDiscount("only 101", room101);

        migration.run();

        assertEquals(roomTypeIds(room101), migratedRoomTypes(discount));
        assertFalse(legacyTableExists());
        assertTrue(output.getOut().contains(partialWarning(discount) + " 1 of 2 rooms of room type "
                + room101.getRoomType().getId()), "missing warning");

        JsonNode tags = get("/api/v1/rooms/" + room102.getId(), null).data().get("discounts");
        assertEquals(List.of(discount.getId()), idList(tags));
        assertEquals(0, get("/api/v1/rooms/" + a2.getId(), null).data().get("discounts").size());

        JsonNode booking = book(D, D.plusDays(1), room102);
        assertMoney("1000000", booking.get("subtotalAmount"), "subtotalAmount");
        assertMoney("800000", booking.get("payableAmount"), "payableAmount");
    }

    @Test
    void fullyCoveredRoomType_migratesOnce_withoutWarning(CapturedOutput output) {
        Discounts discount = legacyDiscount("whole type", room101, room102);

        migration.run();

        assertEquals(roomTypeIds(room101), migratedRoomTypes(discount));
        assertFalse(output.getOut().contains(partialWarning(discount)));
    }

    @Test
    void hotelWideDiscount_staysEmpty_andAppliesToEveryRoomTypeOfTheHotel() throws Exception {
        Discounts discount = legacyDiscount("hotel wide");

        migration.run();

        assertEquals(List.of(), migratedRoomTypes(discount));
        for (Room room : List.of(room101, room102, a2)) {
            assertEquals(List.of(discount.getId()),
                    idList(get("/api/v1/rooms/" + room.getId(), null).data().get("discounts")));
        }
        assertEquals(0, get("/api/v1/rooms/" + b1.getId(), null).data().get("discounts").size());
    }

    @Test
    void runningTwice_givesTheSameRows() {
        Discounts discount = legacyDiscount("twice", room101, a2);
        List<Long> expected = roomTypeIds(room101, a2).stream().sorted().toList();

        migration.run();
        assertEquals(expected, migratedRoomTypes(discount));

        migration.run();
        assertEquals(expected, migratedRoomTypes(discount));

        createLegacyTable();
        linkLegacy(discount, room101, room102, a2);
        migration.run();
        assertEquals(expected, migratedRoomTypes(discount));
        assertFalse(legacyTableExists());
    }
}
