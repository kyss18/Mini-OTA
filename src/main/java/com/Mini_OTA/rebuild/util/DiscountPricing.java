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

public final class DiscountPricing {
    public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private DiscountPricing() {
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }

    public record AppliedDiscount(Discounts discount, int nights, BigDecimal amount) {
    }

    public record NightPrice(LocalDate date, BigDecimal price, BigDecimal discountAmount,
                             BigDecimal finalPrice, Discounts discount) {
    }

    public record RoomPrice(Room room, BigDecimal pricePerNight, int nights,
                            BigDecimal subtotal, BigDecimal discountAmount, BigDecimal total,
                            List<AppliedDiscount> applied, List<NightPrice> nightly) {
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

    public static RoomPrice priceRoom(Room room, LocalDate checkIn, LocalDate checkOut, Collection<Discounts> candidates) {
        BigDecimal typePrice = room.getRoomType() == null ? null : room.getRoomType().getPrice();
        BigDecimal price = typePrice == null ? BigDecimal.ZERO : typePrice;
        Collection<Discounts> pool = candidates == null ? List.of() : candidates;
        int nights = 0;
        BigDecimal discountTotal = BigDecimal.ZERO;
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
