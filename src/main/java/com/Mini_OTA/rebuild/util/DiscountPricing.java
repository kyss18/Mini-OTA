package com.Mini_OTA.rebuild.util;

import com.Mini_OTA.rebuild.domain.Discounts;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.util.constant.DiscountUnit;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

// Tính giá sau khuyến mãi theo docs/modules/Discount/DISCOUNT_API.md mục 1 —
// nguồn DUY NHẤT cho phép tính (BookingService.create gọi lúc tạo booking).
// Hàm thuần (static, không đụng DB/Spring) để test trực tiếp:
//   - Mỗi phòng × mỗi đêm D trong [checkIn, checkOut) chỉ áp 1 discount: trong
//     các discount active, startDate <= D <= endDate, cùng hotel với phòng và
//     (rooms rỗng hoặc chứa phòng), chọn cái giảm NHIỀU TIỀN nhất; hoà ->
//     startDate sớm hơn, rồi id nhỏ hơn.
//   - PERCENT: round(price × value / 100) HALF_UP về 0 chữ số thập phân.
//     FIXED_AMOUNT: min(value, price) — giá 1 đêm không bao giờ âm.
public final class DiscountPricing {
    // "Hôm nay" của mọi rule discount (tag hết hạn, validate endDate).
    public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private DiscountPricing() {
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }

    // 1 discount đã áp cho 1 phòng: áp mấy đêm, giảm tổng bao nhiêu.
    public record AppliedDiscount(Discounts discount, int nights, BigDecimal amount) {
    }

    // Giá 1 đêm của 1 phòng: price = giá gốc, discount = số tiền giảm đêm đó,
    // finalPrice = price - discount. discount = null nếu đêm đó không được giảm.
    public record NightPrice(LocalDate date, BigDecimal price, BigDecimal discountAmount,
                             BigDecimal finalPrice, Discounts discount) {
    }

    // Kết quả 1 phòng cho cả kỳ ở. total = subtotal - discountAmount.
    // applied theo thứ tự đêm đầu tiên được áp; nightly theo thứ tự ngày.
    public record RoomPrice(Room room, BigDecimal pricePerNight, int nights,
                            BigDecimal subtotal, BigDecimal discountAmount, BigDecimal total,
                            List<AppliedDiscount> applied, List<NightPrice> nightly) {
        // Discount "chính" = giảm nhiều tiền nhất (hoà -> cái áp trước). null nếu không có.
        public AppliedDiscount primary() {
            AppliedDiscount best = null;
            for (AppliedDiscount a : applied) {
                if (best == null || a.amount().compareTo(best.amount()) > 0) {
                    best = a;
                }
            }
            return best;
        }
    }

    // Số tiền 1 discount giảm cho 1 đêm giá price.
    public static BigDecimal nightAmount(BigDecimal price, Discounts discount) {
        if (price == null || discount == null || discount.getDiscountValue() == null || discount.getDiscountUnit() == null) {
            return BigDecimal.ZERO;
        }
        if (discount.getDiscountUnit() == DiscountUnit.PERCENT) {
            return price.multiply(discount.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
        }
        return discount.getDiscountValue().min(price);
    }

    // Discount có áp cho phòng này vào đêm D không (active + khoảng ngày + phạm vi).
    public static boolean appliesTo(Discounts discount, Room room, LocalDate night) {
        if (discount == null || !Boolean.TRUE.equals(discount.getActive())) {
            return false;
        }
        if (discount.getStartDate() == null || discount.getEndDate() == null
                || night.isBefore(discount.getStartDate()) || night.isAfter(discount.getEndDate())) {
            return false;
        }
        if (discount.getHotel() == null || room.getHotel() == null
                || !Objects.equals(discount.getHotel().getId(), room.getHotel().getId())) {
            return false;
        }
        return discount.getRooms() == null || discount.getRooms().isEmpty()
                || discount.getRooms().stream().anyMatch(r -> Objects.equals(r.getId(), room.getId()));
    }

    // Chọn discount tốt nhất cho 1 đêm, null nếu không có cái nào áp được.
    public static Discounts pickBest(BigDecimal price, Room room, LocalDate night, Collection<Discounts> candidates) {
        Comparator<Discounts> order = Comparator
                .comparing((Discounts d) -> nightAmount(price, d), Comparator.reverseOrder())
                .thenComparing(Discounts::getStartDate)
                .thenComparing(Discounts::getId, Comparator.nullsLast(Comparator.naturalOrder()));
        Discounts best = null;
        for (Discounts d : candidates) {
            if (!appliesTo(d, room, night)) {
                continue;
            }
            if (best == null || order.compare(d, best) < 0) {
                best = d;
            }
        }
        return best;
    }

    // Giá 1 phòng cho cả kỳ [checkIn, checkOut) với giá/đêm = room.roomType.price
    // (giá nằm ở loại phòng; roomType LAZY -> gọi trong transaction).
    public static RoomPrice priceRoom(Room room, LocalDate checkIn, LocalDate checkOut, Collection<Discounts> candidates) {
        BigDecimal typePrice = room.getRoomType() == null ? null : room.getRoomType().getPrice();
        BigDecimal price = typePrice == null ? BigDecimal.ZERO : typePrice;
        Collection<Discounts> pool = candidates == null ? List.of() : candidates;
        int nights = 0;
        BigDecimal discountTotal = BigDecimal.ZERO;
        // key = discount instance (cùng persistence context -> cùng instance cho cùng id)
        Map<Discounts, int[]> nightsBy = new LinkedHashMap<>();
        Map<Discounts, BigDecimal> amountBy = new LinkedHashMap<>();
        List<NightPrice> nightly = new ArrayList<>();
        for (LocalDate night = checkIn; night.isBefore(checkOut); night = night.plusDays(1)) {
            nights++;
            Discounts best = pickBest(price, room, night, pool);
            BigDecimal amount = best == null ? BigDecimal.ZERO : nightAmount(price, best);
            if (amount.signum() <= 0) {
                nightly.add(new NightPrice(night, price, BigDecimal.ZERO, price, null));
                continue;
            }
            nightly.add(new NightPrice(night, price, amount, price.subtract(amount), best));
            discountTotal = discountTotal.add(amount);
            nightsBy.computeIfAbsent(best, k -> new int[1])[0]++;
            amountBy.merge(best, amount, BigDecimal::add);
        }
        List<AppliedDiscount> applied = new ArrayList<>();
        for (Map.Entry<Discounts, int[]> e : nightsBy.entrySet()) {
            applied.add(new AppliedDiscount(e.getKey(), e.getValue()[0], amountBy.get(e.getKey())));
        }
        BigDecimal subtotal = price.multiply(BigDecimal.valueOf(nights));
        return new RoomPrice(room, price, nights, subtotal, discountTotal, subtotal.subtract(discountTotal), applied, nightly);
    }
}
