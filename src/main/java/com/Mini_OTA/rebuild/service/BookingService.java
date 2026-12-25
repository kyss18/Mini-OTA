package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.config.CustomUserDetailloading;
import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Booking.ReqCreateBookingDTO;
import com.Mini_OTA.rebuild.domain.response.Booking.ResBookingDTO;
import com.Mini_OTA.rebuild.domain.response.Booking.ResBookingRoomDTO;
import com.Mini_OTA.rebuild.domain.response.Booking.ResBookingRoomDiscountDTO;
import com.Mini_OTA.rebuild.domain.response.Booking.ResBookingRoomNightDTO;
import com.Mini_OTA.rebuild.domain.response.Booking.ResManagerBookingDTO;
import com.Mini_OTA.rebuild.repository.*;
import com.Mini_OTA.rebuild.util.AuthorizeUtil;
import com.Mini_OTA.rebuild.util.CurrentUserHotel;
import com.Mini_OTA.rebuild.util.DiscountPricing;
import com.Mini_OTA.rebuild.util.HashUtils;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import com.Mini_OTA.rebuild.util.constant.SePayWebhookResult;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import javax.management.relation.Role;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Service
public class BookingService {
    private static final Logger log = LoggerFactory.getLogger(BookingService.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final BookingRoomRepository bookingRoomRepository;
    private final AuthorizeUtil authorizeUtil;
    private final TransactionTemplate transactionTemplate;
    private final RoomCalendarService roomCalendarService;
    private final CurrentUserHotel currentUserHotel;

    // Thời gian giữ phòng chờ thanh toán (phút); cấu hình qua BOOKING_EXPIRATION_MINUTES trong .env.
    @org.springframework.beans.factory.annotation.Value("${app.booking.expiration-minutes:15}")
    private long expirationMinutes = 15;

    public BookingService(BookingRepository bookingRepository,
                          RoomRepository roomRepository, UserRepository userRepository,
                          BookingRoomRepository bookingRoomRepository, AuthorizeUtil authorizeUtil,
                          TransactionTemplate transactionTemplate, RoomCalendarService roomCalendarService,
                          CurrentUserHotel currentUserHotel) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
        this.bookingRoomRepository = bookingRoomRepository;
        this.authorizeUtil = authorizeUtil;
        this.transactionTemplate = transactionTemplate;
        this.roomCalendarService = roomCalendarService;
        this.currentUserHotel = currentUserHotel;
    }
    // Kết quả POST /bookings: created = true -> 201 (booking mới), false ->
    // 200 (cùng Idempotency-Key, trả lại booking cũ).
    public record CreateResult(ResBookingDTO booking, boolean created) {
    }

    private static final int IDEMPOTENCY_KEY_MAX_LENGTH = 100;

    // docs/modules/Booking/Idempotency.md:
    // 1. Key đã có booking -> kiểm tra (403 / 422 / 410) rồi trả booking cũ (200).
    // 2. Chưa có -> transaction: khoá room, check overlap (bỏ qua Pending đã
    //    hết hạn), insert kèm key (201). Insert đụng UNIQUE (request cùng key
    //    chạy song song thắng trước) -> đọc lại theo key, quay về bước 1.
    public CreateResult create(String idempotencyKey, ReqCreateBookingDTO reqCreateBookingDTO) throws NotFound, Confict {
        if (idempotencyKey == null || idempotencyKey.isBlank()
                || idempotencyKey.length() > IDEMPOTENCY_KEY_MAX_LENGTH) {
            log.warn("Idempotency: rejected create booking, invalid key (length {})",
                    idempotencyKey == null ? null : idempotencyKey.length());
            throw new ExceptionMessageArrayList(List.of(
                    "Idempotency-Key header is required (max " + IDEMPOTENCY_KEY_MAX_LENGTH + " characters)"));
        }
        // Đặt phòng KHÔNG cần tài khoản: có JWT hợp lệ thì gắn vào user đó,
        // không có JWT (khách vãng lai) thì bắt buộc đủ 3 field guest*.
        String currentEmail = JwtUtils.getCurrentUserLogin().orElse("");
        Optional<User> optionalUser = currentEmail.isBlank()
                ? Optional.empty()
                : this.userRepository.findByEmail(currentEmail);
        String key = maskKey(idempotencyKey);
        String caller = callerOf(optionalUser);
        log.info("Idempotency: create booking key={} caller={} rooms={} dates={}..{}",
                key, caller, reqCreateBookingDTO.getRoomIds(),
                reqCreateBookingDTO.getCheckIn(), reqCreateBookingDTO.getCheckOut());

        if (this.bookingRepository.findByIdempotencyKey(idempotencyKey).isPresent()) {
            log.info("Idempotency: key={} already used, replaying for caller={}", key, caller);
            return replayInTransaction(idempotencyKey, optionalUser, reqCreateBookingDTO);
        }
        try {
            CreateResult result = createWithLockRetry(idempotencyKey, reqCreateBookingDTO, optionalUser);
            if (result != null) {
                log.info("Idempotency: key={} created booking {} (201) caller={}",
                        key, result.booking().getBookingId(), caller);
                return result;
            }
            // Request cùng key commit trong lúc chờ khoá room.
            log.info("Idempotency: key={} committed by a concurrent request while waiting for room lock, replaying", key);
        } catch (DataIntegrityViolationException e) {
            // Hit UNIQUE idempotency_key (same key, different rooms -> not
            // serialized by the room lock) -> replay. Any other integrity error
            // (e.g. room_calendar primary key clash, only on a bug) -> 409, not 500.
            if (this.bookingRepository.findByIdempotencyKey(idempotencyKey).isEmpty()) {
                log.warn("Idempotency: key={} insert failed with integrity violation unrelated to the key (409): {}",
                        key, e.getMostSpecificCause().getMessage());
                throw new Confict("Room is not available for the selected dates");
            }
            log.warn("Idempotency: key={} unique constraint hit (concurrent request with same key won), replaying", key);
        }
        return replayInTransaction(idempotencyKey, optionalUser, reqCreateBookingDTO);
    }

    private static final int CREATE_LOCK_ATTEMPTS = 2;

    // Runs createLocked in a transaction. On a lock failure (lock wait timeout /
    // deadlock loser) retries ONCE in a fresh transaction; if the key got a
    // booking meanwhile, returns null so create() takes the replay path. Second
    // lock failure -> 409 instead of 500.
    private CreateResult createWithLockRetry(String idempotencyKey, ReqCreateBookingDTO reqCreateBookingDTO,
                                             Optional<User> optionalUser) {
        String key = maskKey(idempotencyKey);
        for (int attempt = 1; ; attempt++) {
            try {
                return this.transactionTemplate.execute(status ->
                        createLocked(idempotencyKey, reqCreateBookingDTO, optionalUser));
            } catch (PessimisticLockingFailureException e) {
                log.warn("Idempotency: key={} lock failure on attempt {}/{}: {}",
                        key, attempt, CREATE_LOCK_ATTEMPTS, e.getMostSpecificCause().getMessage());
                if (attempt >= CREATE_LOCK_ATTEMPTS) {
                    throw new Confict("Room is being booked by another request, please try again");
                }
                if (this.bookingRepository.findByIdempotencyKey(idempotencyKey).isPresent()) {
                    return null;
                }
            }
        }
    }

    // Đọc booking của key + build DTO (lazy bookingRooms/hotel) trong 1
    // transaction ngắn — không phụ thuộc open-in-view.
    private CreateResult replayInTransaction(String idempotencyKey, Optional<User> optionalUser,
                                             ReqCreateBookingDTO reqCreateBookingDTO) {
        return this.transactionTemplate.execute(status -> {
            Booking booking = this.bookingRepository.findByIdempotencyKey(idempotencyKey)
                    .orElseThrow(() -> new IllegalStateException("Booking for idempotency key disappeared"));
            return replay(booking, optionalUser, reqCreateBookingDTO);
        });
    }

    // Chạy trong transaction: khoá room -> check overlap -> insert. null = key
    // vừa được request khác dùng (caller quay về nhánh replay).
    private CreateResult createLocked(String idempotencyKey, ReqCreateBookingDTO reqCreateBookingDTO,
                                      Optional<User> optionalUser) {
        List<String> error = new ArrayList<>();

        LocalDate checkIn = reqCreateBookingDTO.getCheckIn();
        LocalDate checkOut = reqCreateBookingDTO.getCheckOut();
        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        LocalDate today = LocalDate.now();
        if (checkIn.isBefore(today)) {
            error.add("Check-in cannot be before today");
        }
        if (!checkOut.isAfter(checkIn)) {
            error.add("Check-out must be after check-in");
        }
        if (!error.isEmpty()) {
            throw new NotFound(error);
        }

        // Dedupe roomId qua Set trước khi tra DB. Khoá room (FOR UPDATE) ngay
        // lúc đọc: request khác đặt chung room phải chờ tới khi commit.
        List<Long> roomIds = new ArrayList<>(new HashSet<>(reqCreateBookingDTO.getRoomIds()));
        List<Room> rooms = this.roomRepository.findAllByIdForUpdate(roomIds);
        Set<Long> foundRoomIds = new HashSet<>();
        for (Room room : rooms) {
            foundRoomIds.add(room.getId());
        }
        for (Long roomId : roomIds) {
            if (!foundRoomIds.contains(roomId)) {
                error.add("Room not found: " + roomId);
            }
        }
        if (!error.isEmpty()) {
            throw new NotFound(error);
        }

        // Đã chờ khoá room -> request cùng key có thể vừa commit; không check
        // lại thì nó sẽ tự đụng overlap với chính booking đó và trả 409 sai.
        if (this.bookingRepository.findByIdempotencyKey(idempotencyKey).isPresent()) {
            return null;
        }

        Set<Long> hotelIds = new HashSet<>();
        for (Room room : rooms) {
            hotelIds.add(room.getHotel().getId());
        }
        if (hotelIds.size() > 1) {
            throw new NotFound("All rooms must belong to the same hotel");
        }
        Hotel bookingHotel = rooms.isEmpty() ? null : rooms.get(0).getHotel();

        // Phòng đang bảo trì (RoomStatus.MAINTENANCE) không nhận khách — cùng
        // quy tắc với RoomRepository.findAvailable (không tính vào phòng trống).
        List<String> maintenanceErrors = new ArrayList<>();
        for (Room room : rooms) {
            if (room.getStatus() == RoomStatus.MAINTENANCE) {
                maintenanceErrors.add("Room " + room.getId() + " is under maintenance and cannot be booked");
            }
        }
        if (!maintenanceErrors.isEmpty()) {
            throw new Confict(maintenanceErrors);
        }

        // Loại phòng chưa có giá: không được để rơi xuống DiscountPricing (null -> 0),
        // vì payable = 0 sẽ tự thành Completed = khách ở miễn phí.
        Set<String> unpricedErrors = new LinkedHashSet<>();
        for (Room room : rooms) {
            if (room.getRoomType().getPrice() == null) {
                unpricedErrors.add("Room type " + room.getRoomType().getName() + " has no price yet");
            }
        }
        if (!unpricedErrors.isEmpty()) {
            throw new Confict(new ArrayList<>(unpricedErrors));
        }

        // Room calendar (docs/modules/Booking/RoomCalendar.md section 3): first
        // reclaim expired temporary holds (bookings without a Stripe intent), then
        // check. Any active row in [checkIn, checkOut) rejects the whole booking
        // (no partial booking of the rooms that are still free).
        LocalDateTime now = LocalDateTime.now();
        int reclaimed = this.roomCalendarService.reclaimExpired(roomIds, checkIn, checkOut, now);
        if (reclaimed > 0) {
            log.info("Idempotency: key={} reclaimed {} expired calendar nights of rooms {}",
                    maskKey(idempotencyKey), reclaimed, roomIds);
        }
        List<RoomCalendar> conflicts = this.roomCalendarService.findActive(roomIds, checkIn, checkOut, now);
        if (!conflicts.isEmpty()) {
            log.info("Idempotency: key={} rooms {} not available for {}..{} (409)",
                    maskKey(idempotencyKey), roomIds, checkIn, checkOut);
            // One error per room, not one per night.
            Set<Long> conflictRoomIds = new LinkedHashSet<>();
            for (RoomCalendar conflict : conflicts) {
                conflictRoomIds.add(conflict.getId().getRoomId());
            }
            List<String> conflictErrors = new ArrayList<>();
            for (Long conflictRoomId : conflictRoomIds) {
                conflictErrors.add("Room " + conflictRoomId + " is not available for the selected dates");
            }
            throw new Confict(conflictErrors);
        }

        boolean isGuest = optionalUser.isEmpty();
        if (isGuest) {
            if (reqCreateBookingDTO.getGuestFullName() == null || reqCreateBookingDTO.getGuestFullName().isBlank()) {
                error.add("Guest full name is required when booking without an account");
            }
            if (reqCreateBookingDTO.getGuestEmail() == null || reqCreateBookingDTO.getGuestEmail().isBlank()) {
                error.add("Guest email is required when booking without an account");
            }
            if (reqCreateBookingDTO.getGuestPhone() == null || reqCreateBookingDTO.getGuestPhone().isBlank()) {
                error.add("Guest phone is required when booking without an account");
            }
        }
        if (!error.isEmpty()){
            throw new NotFound(error);
        }

        Booking booking = new Booking();
        booking.setIdempotencyKey(idempotencyKey);
        booking.setCheckIn(checkIn);
        booking.setCheckOut(checkOut);
        booking.setHotel(bookingHotel);
        if (isGuest) {
            booking.setGuestFullName(reqCreateBookingDTO.getGuestFullName());
            booking.setGuestEmail(reqCreateBookingDTO.getGuestEmail());
            booking.setGuestPhone(reqCreateBookingDTO.getGuestPhone());
        } else {
            booking.setUser(optionalUser.get());
        }
        booking.setBookingDate(LocalDateTime.now());
        booking.setExpirationTime(LocalDateTime.now().plusMinutes(expirationMinutes));
        booking.setPaymentStatus(PaymentStatus.Pending);

        // Giảm giá theo từng đêm (docs/modules/Discount/DISCOUNT_API.md mục 1 + 5):
        // khách không nhập mã, BE tự áp. Lấy thô các discount có thể áp cho
        // [checkIn, checkOut - 1] (1 query), chọn từng đêm ở DiscountPricing.
        // Giá + giảm giá chốt (snapshot) vào booking ngay lúc này.
        Map<Long, List<Discounts>> candidatesByRoom = new HashMap<>();
        for (Object[] row : this.roomRepository.findApplicableDiscountsByRoomIds(
                roomIds, checkIn, checkOut.minusDays(1))) {
            candidatesByRoom.computeIfAbsent((Long) row[0], k -> new ArrayList<>()).add((Discounts) row[1]);
        }

        List<BookingRoom> bookingRooms = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal discountTotal = BigDecimal.ZERO;
        for (Room room : rooms) {
            DiscountPricing.RoomPrice price = DiscountPricing.priceRoom(
                    room, checkIn, checkOut, candidatesByRoom.getOrDefault(room.getId(), List.of()));
            BookingRoom bookingRoom = new BookingRoom();
            bookingRoom.setBooking(booking);
            bookingRoom.setRoom(room);
            // Giá/đêm lấy từ loại phòng (roomType.price, đã chặn null ở trên),
            // snapshot vào booking để đổi giá loại phòng sau này không ảnh hưởng booking cũ.
            // TODO: đặt phòng theo RoomType (khách chọn loại phòng, hệ thống tự xếp phòng trống).
            bookingRoom.setPricePerNight(price.pricePerNight());
            bookingRoom.setDiscountAmount(price.discountAmount());
            DiscountPricing.AppliedDiscount primary = price.primary();
            if (primary != null) {
                bookingRoom.setDiscount(primary.discount());
                bookingRoom.setDiscountName(primary.discount().getName());
            }
            for (DiscountPricing.AppliedDiscount applied : price.applied()) {
                BookingRoomDiscount snapshot = new BookingRoomDiscount();
                snapshot.setBookingRoom(bookingRoom);
                snapshot.setDiscount(applied.discount());
                snapshot.setOriginalDiscountId(applied.discount().getId());
                snapshot.setName(applied.discount().getName());
                snapshot.setDiscountValue(applied.discount().getDiscountValue());
                snapshot.setDiscountUnit(applied.discount().getDiscountUnit());
                snapshot.setNights(applied.nights());
                snapshot.setAmount(applied.amount());
                bookingRoom.getAppliedDiscounts().add(snapshot);
            }
            for (DiscountPricing.NightPrice night : price.nightly()) {
                BookingRoomNight nightSnapshot = new BookingRoomNight();
                nightSnapshot.setBookingRoom(bookingRoom);
                nightSnapshot.setNightDate(night.date());
                // scale 2 = scale cột DB: response lúc tạo và lúc lookup (đọc
                // lại từ DB) serialize y hệt nhau (200000.00, không lúc 200000 lúc 200000.00).
                nightSnapshot.setPrice(night.price().setScale(2, RoundingMode.HALF_UP));
                nightSnapshot.setDiscountAmount(night.discountAmount().setScale(2, RoundingMode.HALF_UP));
                nightSnapshot.setFinalPrice(night.finalPrice().setScale(2, RoundingMode.HALF_UP));
                nightSnapshot.setDiscountId(night.discount() != null ? night.discount().getId() : null);
                bookingRoom.getNights().add(nightSnapshot);
            }
            bookingRooms.add(bookingRoom);
            totalAmount = totalAmount.add(price.pricePerNight().multiply(BigDecimal.valueOf(nights)));
            discountTotal = discountTotal.add(price.discountAmount());
        }
        booking.setBookingRooms(bookingRooms);
        // amount giữ nghĩa cũ (tổng giá gốc cả kỳ ở) — trùng subtotalAmount.
        booking.setAmount(totalAmount);
        booking.setSubtotalAmount(totalAmount);
        booking.setDiscountAmount(discountTotal);
        booking.setPayableAmount(totalAmount.subtract(discountTotal));
        // Giảm hết tiền (vd. giảm cố định >= giá phòng): không có gì để thanh
        // toán -> xác nhận luôn, không tạo phiên thanh toán (create-payment-intent
        // từ chối vì không còn Pending).
        if (booking.getPayableAmount().signum() <= 0) {
            booking.setPaymentStatus(PaymentStatus.Completed);
        }

        // Khách vãng lai không có JWT -> cấp token ngẫu nhiên để authorize
        // /payments/{id}/sync; DB chỉ giữ hash, token gốc trả về đúng 1 lần.
        String guestAccessToken = isGuest ? issueGuestAccessToken(booking) : null;

        // saveAndFlush: đụng UNIQUE idempotency_key thì lỗi nổ ngay tại đây
        // (transaction rollback), create() bắt và chuyển sang replay.
        Booking saved = this.bookingRepository.saveAndFlush(booking);
        // Write the room calendar; an instantly Completed booking (payable <= 0) gets expires_at = NULL.
        this.roomCalendarService.hold(saved);
        ResBookingDTO res = toDTO(saved);
        res.setGuestAccessToken(guestAccessToken);
        return new CreateResult(res, true);
    }

    // Cùng Idempotency-Key gửi lại: chỉ đúng người, đúng phòng/ngày, booking
    // còn hiệu lực mới được trả lại booking cũ.
    private CreateResult replay(Booking booking, Optional<User> optionalUser, ReqCreateBookingDTO reqCreateBookingDTO) {
        boolean sameOwner;
        if (booking.getUser() != null) {
            sameOwner = optionalUser.isPresent()
                    && Objects.equals(booking.getUser().getId(), optionalUser.get().getId());
        } else {
            // Booking khách vãng lai: người gọi cũng không đăng nhập + cùng email.
            sameOwner = optionalUser.isEmpty()
                    && booking.getGuestEmail() != null
                    && booking.getGuestEmail().equalsIgnoreCase(reqCreateBookingDTO.getGuestEmail());
        }
        String key = maskKey(booking.getIdempotencyKey());
        if (!sameOwner) {
            log.warn("Idempotency: key={} belongs to booking {} of another owner, caller={} (403)",
                    key, booking.getId(), callerOf(optionalUser));
            throw new Forbidden("Idempotency-Key belongs to another booking owner");
        }

        Set<Long> bookedRoomIds = new HashSet<>();
        for (BookingRoom bookingRoom : booking.getBookingRooms()) {
            bookedRoomIds.add(bookingRoom.getRoom().getId());
        }
        boolean sameRequest = bookedRoomIds.equals(new HashSet<>(reqCreateBookingDTO.getRoomIds()))
                && booking.getCheckIn().equals(reqCreateBookingDTO.getCheckIn())
                && booking.getCheckOut().equals(reqCreateBookingDTO.getCheckOut());
        if (!sameRequest) {
            log.warn("Idempotency: key={} reused with different request for booking {}: stored rooms={} dates={}..{}, "
                            + "requested rooms={} dates={}..{} (422)",
                    key, booking.getId(), bookedRoomIds, booking.getCheckIn(), booking.getCheckOut(),
                    reqCreateBookingDTO.getRoomIds(), reqCreateBookingDTO.getCheckIn(), reqCreateBookingDTO.getCheckOut());
            throw new UnprocessableEntity("Idempotency-Key was already used for different rooms or dates");
        }

        boolean expired = booking.getPaymentStatus() == PaymentStatus.Cancelled
                || (booking.getPaymentStatus() == PaymentStatus.Pending
                && booking.getExpirationTime().isBefore(LocalDateTime.now()));
        if (expired) {
            log.info("Idempotency: key={} booking {} expired (status {}, expiration {}) (410)",
                    key, booking.getId(), booking.getPaymentStatus(), booking.getExpirationTime());
            throw new Gone("Booking for this Idempotency-Key has expired, please create a new booking");
        }

        // Token gốc không lưu (chỉ hash) -> cấp token mới cho lần trả lại
        // (response lần đầu có thể đã mất), token cũ hết hiệu lực.
        String guestAccessToken = null;
        if (booking.getUser() == null) {
            guestAccessToken = issueGuestAccessToken(booking);
            booking = this.bookingRepository.save(booking);
        }
        log.info("Idempotency: key={} replayed booking {} (200) status={}{}",
                key, booking.getId(), booking.getPaymentStatus(),
                guestAccessToken != null ? ", guest access token rotated" : "");
        ResBookingDTO res = toDTO(booking);
        res.setGuestAccessToken(guestAccessToken);
        return new CreateResult(res, false);
    }

    // Chỉ log 8 ký tự đầu: key + email khách đủ để lấy lại booking khách
    // vãng lai, không để nguyên key nằm trong log.
    private static String maskKey(String idempotencyKey) {
        if (idempotencyKey == null) {
            return "null";
        }
        return idempotencyKey.length() <= 8 ? "***" : idempotencyKey.substring(0, 8) + "***";
    }

    // Không log email khách (PII) — chỉ user id hoặc "guest".
    private static String callerOf(Optional<User> optionalUser) {
        return optionalUser.map(user -> "user:" + user.getId()).orElse("guest");
    }

    private String issueGuestAccessToken(Booking booking) {
        byte[] tokenBytes = new byte[32];
        SECURE_RANDOM.nextBytes(tokenBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        booking.setGuestAccessTokenHash(HashUtils.sha256Hex(token));
        return token;
    }
    // Dùng chung cho create() và lookup() — tránh lặp lại cách build
    // ResBookingDTO 2 lần. rooms.get(0).getRoom().getHotel() lấy đúng vì mọi
    // room trong 1 booking luôn cùng 1 hotel (ràng buộc ở create()).
    private ResBookingDTO toDTO(Booking booking) {
        ResBookingDTO res = new ResBookingDTO();
        res.setBookingId(booking.getId());
        res.setCheckIn(booking.getCheckIn());
        res.setCheckOut(booking.getCheckOut());
        res.setStatus(booking.getPaymentStatus());
        res.setPaymentStatus(booking.getPaymentStatus());
        res.setPaymentProvider(booking.getPaymentProvider());
        res.setStripePaymentIntentId(booking.getStripePaymentId());
        res.setExpirationTime(booking.getExpirationTime());
        // totalAmount = số tiền khách thực trả (đã trừ giảm giá) = payableAmount.
        res.setTotalAmount(booking.resolvePayableAmount());
        // 3 tổng tiền (docs/modules/Discount/DISCOUNT_API.md mục 5). Booking cũ
        // chưa có snapshot: payable = resolvePayableAmount(), giảm = 0.
        BigDecimal payable = booking.resolvePayableAmount();
        res.setPayableAmount(payable);
        res.setDiscountAmount(booking.getDiscountAmount() != null ? booking.getDiscountAmount() : BigDecimal.ZERO);
        res.setSubtotalAmount(booking.getSubtotalAmount() != null ? booking.getSubtotalAmount() : payable);
        long nights = booking.getCheckIn() != null && booking.getCheckOut() != null
                ? ChronoUnit.DAYS.between(booking.getCheckIn(), booking.getCheckOut())
                : 0;
        res.setNights(nights);
        List<ResBookingRoomDTO> roomsRes = new ArrayList<>();
        for (BookingRoom bookingRoom : booking.getBookingRooms()) {
            ResBookingRoomDTO roomRes = new ResBookingRoomDTO();
            roomRes.setRoomId(bookingRoom.getRoom().getId());
            roomRes.setRoomName(Room.displayName(bookingRoom.getRoom()));
            roomRes.setPricePerNight(bookingRoom.getPricePerNight());
            BigDecimal subtotal = bookingRoom.getPricePerNight() == null
                    ? BigDecimal.ZERO
                    : bookingRoom.getPricePerNight().multiply(BigDecimal.valueOf(nights));
            BigDecimal roomDiscount = bookingRoom.getDiscountAmount() != null ? bookingRoom.getDiscountAmount() : BigDecimal.ZERO;
            roomRes.setSubtotal(subtotal);
            roomRes.setDiscountAmount(roomDiscount);
            roomRes.setTotal(subtotal.subtract(roomDiscount));
            List<ResBookingRoomDiscountDTO> discountsRes = new ArrayList<>();
            if (bookingRoom.getAppliedDiscounts() != null) {
                for (BookingRoomDiscount applied : bookingRoom.getAppliedDiscounts()) {
                    ResBookingRoomDiscountDTO discountRes = new ResBookingRoomDiscountDTO();
                    discountRes.setDiscountId(applied.getOriginalDiscountId());
                    discountRes.setName(applied.getName());
                    discountRes.setDiscountValue(applied.getDiscountValue());
                    discountRes.setDiscountUnit(applied.getDiscountUnit());
                    discountRes.setNights(applied.getNights());
                    discountRes.setAmount(applied.getAmount());
                    discountsRes.add(discountRes);
                }
            }
            roomRes.setDiscounts(discountsRes);
            List<ResBookingRoomNightDTO> nightlyRes = new ArrayList<>();
            if (bookingRoom.getNights() != null) {
                for (BookingRoomNight night : bookingRoom.getNights()) {
                    ResBookingRoomNightDTO nightRes = new ResBookingRoomNightDTO();
                    nightRes.setDate(night.getNightDate());
                    nightRes.setPrice(night.getPrice());
                    nightRes.setDiscount(night.getDiscountAmount());
                    nightRes.setFinalPrice(night.getFinalPrice());
                    nightRes.setDiscountId(night.getDiscountId());
                    nightlyRes.add(nightRes);
                }
            }
            roomRes.setNightly(nightlyRes);
            roomsRes.add(roomRes);
        }
        res.setRooms(roomsRes);
        // Booking.hotel; booking cũ chưa được backfill thì lấy qua phòng đầu tiên.
        Hotel hotel = booking.getHotel();
        if (hotel == null && !booking.getBookingRooms().isEmpty()) {
            hotel = booking.getBookingRooms().get(0).getRoom().getHotel();
        }
        if (hotel != null) {
            res.setHotelName(hotel.getName());
            res.setHotelAddress(hotel.getAddress());
        }
        // Khách vãng lai: Booking tự lưu guestFullName/Email/Phone lúc tạo.
        // Đã đăng nhập: 3 field đó null (chỉ set khi KHÔNG có JWT, xem
        // create()) — lấy từ User liên kết thay. User là LAZY nhưng toDTO()
        // luôn chạy trong request HTTP bình thường (open-in-view=true, không
        // phải ApplicationRunner) nên load lazy ở đây an toàn, cùng lý do đã
        // áp dụng cho Hotel ở trên.
        if (booking.getUser() != null) {
            res.setGuestFullName(booking.getUser().getFullName());
            res.setGuestEmail(booking.getUser().getEmail());
            res.setGuestPhone(booking.getUser().getPhone());
        } else {
            res.setGuestFullName(booking.getGuestFullName());
            res.setGuestEmail(booking.getGuestEmail());
            res.setGuestPhone(booking.getGuestPhone());
        }
        return res;
    }
    public Booking fetch_id(Long id) throws ExceptMessage {
        //need to maintain
        //anyone have permission read booking all can see
        //user if don't have permission can see if id = booking.getuser.getid'
        Optional<Booking> optionalBooking = this.bookingRepository.findById(id);
        Optional<User> optionalUser = this.userRepository.findByEmail(JwtUtils.getCurrentUserLogin().orElse(""));
        if (optionalBooking.isPresent()) {
            Booking booking = optionalBooking.get();
            User user = optionalUser.get();
            // booking.getUser() null = booking của khách vãng lai (không tài
            // khoản) — chỉ ADMIN xem được qua API này, khách tra bằng
            // GET /bookings/lookup (id + email) thay vì endpoint cần đăng nhập.
            boolean isOwner = booking.getUser() != null && booking.getUser().getId() == user.getId();
            if (isOwner || user.isAdmin()) {
                return optionalBooking.get();
            }
        }
        throw new ExceptMessage("This booking is not exist");
    }
    // Giống fetch_id (chủ booking hoặc admin) nhưng trả DTO cho trang thanh toán,
    // không lộ entity thô (Booking + User + Room).
    public ResBookingDTO fetchDetail(Long id) throws ExceptMessage {
        Booking booking = this.bookingRepository.findById(id)
                .orElseThrow(() -> new ExceptMessage("This booking is not exist"));
        User user = this.userRepository.findByEmail(JwtUtils.getCurrentUserLogin().orElse(""))
                .orElseThrow(() -> new ExceptMessage("This booking is not exist"));
        boolean isOwner = booking.getUser() != null && Objects.equals(booking.getUser().getId(), user.getId());
        if (!isOwner && !user.isAdmin()) {
            throw new ExceptMessage("This booking is not exist");
        }
        return toDTO(booking);
    }
    // Gọi từ webhook SePay (không có JWT) — khác markPaid(id) ở chỗ SePay
    // không có khái niệm "payment intent" ràng buộc 1-1 với đúng booking như
    // Stripe (metadata.bookingId do chính mình đặt lúc tạo intent, đáng tin
    // tuyệt đối); khớp SePay chỉ dựa vào chuỗi trong nội dung chuyển khoản —
    // dễ bị khớp nhầm/giả mạo nếu ai đó cố tình ghi "DH<id>" vào nội dung
    // chuyển 1 khoản tiền khác. Vì vậy bắt buộc so thêm đúng SỐ TIỀN thật
    // (= payableAmount — xem SePayPayment) trước khi đánh dấu đã trả.
    // One transaction: the status change and the room calendar commit/roll back together.
    public SePayWebhookResult markPaidIfAmountMatches(Long id, BigDecimal transferredAmount) {
        return this.transactionTemplate.execute(status -> markPaidLocked(id, transferredAmount));
    }

    private SePayWebhookResult markPaidLocked(Long id, BigDecimal transferredAmount) {
        // Lock the booking row first (same order as CaptureTransactionService:
        // booking -> rooms -> room_calendar), then RoomCalendarService locks the rooms.
        Optional<Booking> optionalBooking = this.bookingRepository.findByIdForUpdate(id);
        if (optionalBooking.isEmpty()) {
            return SePayWebhookResult.BOOKING_NOT_FOUND;
        }
        Booking booking = optionalBooking.get();
        if (booking.getPaymentStatus() == PaymentStatus.Cancelled) {
            // Tiền về SAU khi booking đã huỷ (cron hết hạn thắng) — tiền thật đã
            // vào tài khoản nên phải hoàn, bất kể số tiền đủ hay thiếu.
            booking.setPaymentStatus(PaymentStatus.REFUND_PENDING);
            this.bookingRepository.save(booking);
            return SePayWebhookResult.REFUND_PENDING;
        }
        if (booking.getPaymentStatus() != PaymentStatus.Pending) {
            // Idempotent, giống markPaid: webhook gọi lại/trùng không coi là lỗi,
            // chỉ báo rõ "đã trả từ trước" thay vì giả vờ vừa xử lý xong.
            return booking.getPaymentStatus() == PaymentStatus.Completed
                    ? SePayWebhookResult.ALREADY_PAID
                    : SePayWebhookResult.NOT_PENDING;
        }
        // Số tiền phải trả sau giảm giá (snapshot lúc tạo booking) — cùng số
        // với QR SePay (SePayPayment). Không còn nhân số đêm ở đây.
        BigDecimal expected = booking.resolvePayableAmount();
        if (transferredAmount == null || expected == null || transferredAmount.compareTo(expected) != 0) {
            // Phải khớp ĐÚNG số tiền (docs/modules/Discount/DiscountTest.md
            // PAY-04): thiếu, thừa, hay chuyển theo giá gốc chưa giảm đều KHÔNG
            // đánh dấu đã trả, dù đúng mã tham chiếu.
            return SePayWebhookResult.AMOUNT_MISMATCH;
        }
        // Some nights were reclaimed by another booking (money arrived after
        // expiry) -> the room can no longer be held: REFUND_PENDING + release the rest.
        if (!this.roomCalendarService.confirm(booking)) {
            booking.setPaymentStatus(PaymentStatus.REFUND_PENDING);
            this.bookingRepository.save(booking);
            this.roomCalendarService.release(booking);
            log.error("INCONSISTENCY booking {}: SePay payment arrived but room nights were reclaimed -> REFUND_PENDING", id);
            return SePayWebhookResult.REFUND_PENDING;
        }
        booking.setPaymentStatus(PaymentStatus.Completed);
        this.bookingRepository.save(booking);
        return SePayWebhookResult.MARKED_PAID;
    }
    // Gọi từ ensurePayable cho booking chưa có PaymentIntent — khác cancel(id)
    // ở chỗ không check quyền. Chỉ huỷ khi vẫn còn Pending (tránh ghi đè Completed nếu
    // webhook vừa về giữa lúc cron query và lúc save).
    public void cancelExpired(Booking booking) {
        if (booking.getPaymentStatus() == PaymentStatus.Pending) {
            this.transactionTemplate.executeWithoutResult(status -> {
                // Lock the booking row first, re-check the CURRENT status, then
                // release the calendar (booking -> rooms -> room_calendar).
                Booking locked = this.bookingRepository.findByIdForUpdate(booking.getId()).orElse(null);
                if (locked == null || locked.getPaymentStatus() != PaymentStatus.Pending) {
                    return;
                }
                locked.setPaymentStatus(PaymentStatus.Cancelled);
                this.bookingRepository.save(locked);
                this.roomCalendarService.release(locked);
                booking.setPaymentStatus(PaymentStatus.Cancelled);
            });
        }
    }
    // Gọi trước khi tạo payment (create-payment-intent) — booking hết hạn mà
    // cron chưa kịp quét thì huỷ luôn ở đây rồi trả 409.
    public void ensurePayable(Booking booking) {
        if (booking.getPaymentStatus() == PaymentStatus.Completed) {
            throw new Confict("This booking is already paid");
        }
        if (booking.getPaymentStatus() != PaymentStatus.Pending) {
            throw new Confict("This booking is canceled");
        }
        if (booking.getExpirationTime().isBefore(LocalDateTime.now())) {
            // Đã có PaymentIntent thì KHÔNG huỷ ở đây (khách có thể đang trả
            // dở) — để cron hỏi Stripe rồi mới quyết định (BookingExpirationService).
            if (booking.getStripePaymentId() == null) {
                cancelExpired(booking);
            }
            throw new Confict("This booking is expired");
        }
    }
    public List<Booking> fetch_all(){
        return this.bookingRepository.findAll();
    }


    // Tra cứu công khai — không cần đăng nhập, đúng model "quản lý bằng
    // email, sđt, booking id" (xem GET /bookings/lookup, public).
    //
    // Bug thật vừa vấp khi thêm trang success/polling trạng thái thanh toán:
    // trước đây trả thẳng entity Booking thô. Booking.user KHÔNG @JsonIgnore,
    // nên response public/không xác thực này lộ toàn bộ User lồng bên trong
    // (email, phone, role/permission đầy đủ qua User.roleEntity, hotel...)
    // cho bất kỳ ai biết đúng id+email của 1 booking có tài khoản — rò rỉ dữ
    // liệu nghiêm trọng hơn nhiều so với mục đích ban đầu (chỉ để tra cứu
    // ngày/phòng/trạng thái). Đổi sang trả ResBookingDTO (dùng chung với
    // create(), xem toDTO()) — vừa vá lỗ hổng vừa đúng là dữ liệu trang
    // success cần (hoá đơn + trạng thái thanh toán để poll).
    public ResBookingDTO lookup(Long id, String email) throws ExceptMessage {
        Booking booking = this.bookingRepository.findByIdAndEmail(id, email)
                .orElseThrow(() -> new ExceptMessage("Không tìm thấy booking khớp với email đã nhập"));
        return toDTO(booking);
    }
    public List<Booking> user_booking() throws ExceptMessage{
        User user=this.userRepository.findByEmail(JwtUtils.getCurrentUserLogin().orElse("")).get();
        List<Booking> bookingList=user.getBookings();
        return bookingList;

    }
    // GET /api/v1/manager/bookings — mọi booking của hotel mà người gọi
    // (owner/staff) thuộc về; hotelId luôn lấy từ User.hotel, không nhận từ
    // request (403 nếu không thuộc hotel nào, xem CurrentUserHotel).
    public List<ResManagerBookingDTO> getManagerBookings(Long roomId, PaymentStatus paymentStatus) {
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        return this.bookingRepository.findAllByHotelForManager(hotelId, roomId, paymentStatus)
                .stream().map(BookingService::toManagerDTO).toList();
    }

    private static ResManagerBookingDTO toManagerDTO(Booking booking) {
        ResManagerBookingDTO res = new ResManagerBookingDTO();
        res.setBookingId(booking.getId());
        res.setCheckIn(booking.getCheckIn());
        res.setCheckOut(booking.getCheckOut());
        res.setNights(booking.getCheckIn() != null && booking.getCheckOut() != null
                ? ChronoUnit.DAYS.between(booking.getCheckIn(), booking.getCheckOut())
                : 0L);
        res.setPaymentStatus(booking.getPaymentStatus());
        res.setExpirationTime(booking.getExpirationTime());
        res.setPayableAmount(booking.resolvePayableAmount());
        res.setPaymentProvider(booking.getPaymentProvider());
        // Cùng quy tắc với toDTO: có tài khoản thì lấy từ User, vãng lai thì Booking.guest*.
        if (booking.getUser() != null) {
            res.setCustomerName(booking.getUser().getFullName());
            res.setCustomerEmail(booking.getUser().getEmail());
            res.setCustomerPhone(booking.getUser().getPhone());
        } else {
            res.setCustomerName(booking.getGuestFullName());
            res.setCustomerEmail(booking.getGuestEmail());
            res.setCustomerPhone(booking.getGuestPhone());
        }
        List<ResManagerBookingDTO.RoomItem> rooms = new ArrayList<>();
        if (booking.getBookingRooms() != null) {
            for (BookingRoom bookingRoom : booking.getBookingRooms()) {
                ResManagerBookingDTO.RoomItem item = new ResManagerBookingDTO.RoomItem();
                item.setBookingRoomId(bookingRoom.getId());
                item.setRoomId(bookingRoom.getRoom().getId());
                item.setRoomNumber(bookingRoom.getRoom().getRoomNumber());
                item.setRoomName(Room.displayName(bookingRoom.getRoom()));
                RoomType roomType = bookingRoom.getRoom().getRoomType();
                if (roomType != null) {
                    item.setRoomTypeId(roomType.getId());
                    item.setRoomTypeName(roomType.getName());
                }
                item.setPricePerNight(bookingRoom.getPricePerNight());
                rooms.add(item);
            }
        }
        res.setRooms(rooms);
        res.setCreatedBy(booking.getCreatedBy());
        res.setCreatedAt(booking.getCreatedAt());
        res.setUpdatedBy(booking.getUpdatedBy());
        res.setUpdatedAt(booking.getUpdatedAt());
        return res;
    }
    public List<Booking> getAllExpiredPending(){
        return bookingRepository.findByPaymentStatusAndExpirationTimeBefore(PaymentStatus.Pending, LocalDateTime.now());
    }
}
