package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.config.CustomUserDetailloading;
import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Booking.ReqCreateBookingDTO;
import com.Mini_OTA.rebuild.domain.response.Booking.ResBookingDTO;
import com.Mini_OTA.rebuild.domain.response.Booking.ResBookingRoomDTO;
import com.Mini_OTA.rebuild.repository.*;
import com.Mini_OTA.rebuild.util.AuthorizeUtil;
import com.Mini_OTA.rebuild.util.HashUtils;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.Mini_OTA.rebuild.util.constant.RoleEnum;
import com.Mini_OTA.rebuild.util.constant.SePayWebhookResult;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import javax.management.relation.Role;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class BookingService {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final BookingRoomRepository bookingRoomRepository;
    private final AuthorizeUtil authorizeUtil;

    // Thời gian giữ phòng chờ thanh toán (phút); cấu hình qua BOOKING_EXPIRATION_MINUTES trong .env.
    @org.springframework.beans.factory.annotation.Value("${app.booking.expiration-minutes:15}")
    private long expirationMinutes = 15;

    public BookingService(BookingRepository bookingRepository,
                          RoomRepository roomRepository, UserRepository userRepository,
                          BookingRoomRepository bookingRoomRepository, AuthorizeUtil authorizeUtil) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
        this.bookingRoomRepository = bookingRoomRepository;
        this.authorizeUtil = authorizeUtil;
    }
    public ResBookingDTO create(ReqCreateBookingDTO reqCreateBookingDTO) throws NotFound, Confict {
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

        // Dedupe roomId qua Set trước khi tra DB.
        List<Long> roomIds = new ArrayList<>(new HashSet<>(reqCreateBookingDTO.getRoomIds()));
        List<Room> rooms = this.roomRepository.findAllById(roomIds);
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

        Set<Long> hotelIds = new HashSet<>();
        for (Room room : rooms) {
            hotelIds.add(room.getHotel().getId());
        }
        if (hotelIds.size() > 1) {
            throw new NotFound("All rooms must belong to the same hotel");
        }

        // Có booking Pending/Completed nào của các room này giao với
        // [checkIn, checkOut) không — nếu có, từ chối toàn bộ booking (không
        // đặt một phần Room còn trống).
        List<BookingRoom> conflicts = this.bookingRoomRepository.findOverlappingActiveByRoomIds(roomIds, checkIn, checkOut);
        if (!conflicts.isEmpty()) {
            List<String> conflictErrors = new ArrayList<>();
            for (BookingRoom conflict : conflicts) {
                conflictErrors.add("Room " + conflict.getRoom().getId() + " is not available for the selected dates");
            }
            throw new Confict(conflictErrors);
        }

        // Đặt phòng KHÔNG cần tài khoản: có JWT hợp lệ thì gắn vào user đó
        // (như cũ), không có JWT (khách vãng lai) thì bắt buộc đủ 3 field
        // guest* thay vì crash ở optionalUser.get() như code cũ (crash ngay
        // cả khi security filter chain đã permitAll cho POST /bookings, vì
        // .get() trên Optional rỗng ném NoSuchElementException — đã xác nhận
        // thật lúc test).
        String currentEmail = JwtUtils.getCurrentUserLogin().orElse("");
        Optional<User> optionalUser = currentEmail.isBlank()
                ? Optional.empty()
                : this.userRepository.findByEmail(currentEmail);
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
        booking.setCheckIn(checkIn);
        booking.setCheckOut(checkOut);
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

        List<BookingRoom> bookingRooms = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (Room room : rooms) {
            BookingRoom bookingRoom = new BookingRoom();
            bookingRoom.setBooking(booking);
            bookingRoom.setRoom(room);
            bookingRoom.setPricePerNight(room.getPrice());
            bookingRooms.add(bookingRoom);
            totalAmount = totalAmount.add((room.getPrice().multiply(BigDecimal.valueOf(nights))));
        }
        booking.setBookingRooms(bookingRooms);
        booking.setAmount(totalAmount);

        // Khách vãng lai không có JWT -> cấp token ngẫu nhiên để authorize
        // /payments/{id}/sync; DB chỉ giữ hash, token gốc trả về đúng 1 lần.
        String guestAccessToken = null;
        if (isGuest) {
            byte[] tokenBytes = new byte[32];
            SECURE_RANDOM.nextBytes(tokenBytes);
            guestAccessToken = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
            booking.setGuestAccessTokenHash(HashUtils.sha256Hex(guestAccessToken));
        }

        Booking saved = this.bookingRepository.save(booking);
        ResBookingDTO res = toDTO(saved);
        res.setGuestAccessToken(guestAccessToken);
        return res;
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
        res.setTotalAmount(booking.getAmount());
        List<ResBookingRoomDTO> roomsRes = new ArrayList<>();
        for (BookingRoom bookingRoom : booking.getBookingRooms()) {
            ResBookingRoomDTO roomRes = new ResBookingRoomDTO();
            roomRes.setRoomId(bookingRoom.getRoom().getId());
            roomRes.setRoomName(bookingRoom.getRoom().getName());
            roomRes.setPricePerNight(bookingRoom.getPricePerNight());
            roomsRes.add(roomRes);
        }
        res.setRooms(roomsRes);
        if (!booking.getBookingRooms().isEmpty()) {
            Hotel hotel = booking.getBookingRooms().get(0).getRoom().getHotel();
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
            if (isOwner || user.getRole() == RoleEnum.ADMIN) {
                return optionalBooking.get();
            }
        }
        throw new ExceptMessage("This booking is not exist");
    }
    // Gọi từ webhook SePay (không có JWT) — khác markPaid(id) ở chỗ SePay
    // không có khái niệm "payment intent" ràng buộc 1-1 với đúng booking như
    // Stripe (metadata.bookingId do chính mình đặt lúc tạo intent, đáng tin
    // tuyệt đối); khớp SePay chỉ dựa vào chuỗi trong nội dung chuyển khoản —
    // dễ bị khớp nhầm/giả mạo nếu ai đó cố tình ghi "DH<id>" vào nội dung
    // chuyển 1 khoản tiền khác. Vì vậy bắt buộc so thêm đúng SỐ TIỀN thật
    // (đã nhân số đêm — xem SePayPayment) trước khi đánh dấu đã trả.
    public SePayWebhookResult markPaidIfAmountMatches(Long id, BigDecimal transferredAmount) {
        Optional<Booking> optionalBooking = this.bookingRepository.findById(id);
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
        long nights = ChronoUnit.DAYS.between(booking.getCheckIn(), booking.getCheckOut());
        BigDecimal expected = booking.getAmount().multiply(BigDecimal.valueOf(Math.max(nights, 1)));
        if (transferredAmount == null || transferredAmount.compareTo(expected) < 0) {
            // Chuyển thiếu tiền (hoặc không đọc được số tiền) -> KHÔNG đánh dấu
            // đã trả, dù đúng mã tham chiếu. Chuyển THỪA thì vẫn chấp nhận (ít
            // nhất đủ tiền), không hoàn lại phần dư ở đây.
            return SePayWebhookResult.AMOUNT_MISMATCH;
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
            booking.setPaymentStatus(PaymentStatus.Cancelled);
            this.bookingRepository.save(booking);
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


    public Booking cancel(Long id) throws ExceptMessage{
        Optional<Booking> optionalBooking=this.bookingRepository.findBookingByUser_Authorize(id);

        if (optionalBooking.isPresent()){

            Booking booking=optionalBooking.get();
            if (booking.getPaymentStatus()==PaymentStatus.Cancelled){
                throw new ExceptMessage("This booking is already cancelled");
            }
            if(booking.getPaymentStatus()==PaymentStatus.Completed){
                throw new ExceptMessage("You can't cancel this booking");
            }


            if (this.authorizeUtil.check_role_all("BOOKING_CANCEL_ALL")) {
                booking.setPaymentStatus(PaymentStatus.Cancelled);
            }
            if (authorizeUtil.check_role_all("BOOKING_CANCEL_ROOM")) {
                // "user này có thuộc hotel của phòng đang đặt không" giờ tra
                // qua User.hotel (1 user chỉ thuộc đúng 1 hotel), không còn
                // Hotel.user. 1 booking giờ có thể có nhiều room nhưng tất cả
                // cùng 1 hotel (ràng buộc lúc tạo booking), nên lấy hotel từ
                // room đầu tiên là đủ.
                Long roomHotelId = booking.getBookingRooms().get(0).getRoom().getHotel().getId();
                User caller = this.userRepository.getReferenceById(JwtUtils.getIdUserLogin());
                if (caller.getHotel() != null && caller.getHotel().getId().equals(roomHotelId)) {
                    booking.setPaymentStatus(PaymentStatus.Cancelled);
                    return bookingRepository.save(booking);
                }
                throw new ExceptMessage("You are not authorized to cancel this booking");
            }
            if (this.authorizeUtil.check_role_all("BOOKING_CANCEL_OWN")) {
                User user=this.userRepository.findByEmail(JwtUtils.getCurrentUserLogin().orElse("")).get();
                // booking.getUser() null = booking khách vãng lai — không thuộc
                // về ai đang đăng nhập được, chỉ ADMIN/chủ hotel huỷ được (2
                // nhánh phía trên), tránh NPE thay vì false dương.
                if (booking.getUser() != null && booking.getUser().getId().equals(user.getId())){
                    booking.setPaymentStatus(PaymentStatus.Cancelled);
                }
                else {
                    throw new ExceptMessage("You are not authorized to cancel this booking");
                }
            }
                return this.bookingRepository.save(booking);
        }
        throw new ExceptMessage("This booking is not exist");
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
    public List<Booking> getAllByOwner(Long roomId){
        Long userId= JwtUtils.getIdUserLogin();
        if (roomId==null){
            return this.bookingRepository.findAllByOwnerId(userId);
        }
        return this.bookingRepository.findAllByOwnerIdAndRoomId(userId,roomId);
    }
    public List<Booking> getAllExpiredPending(){
        return bookingRepository.findByPaymentStatusAndExpirationTimeBefore(PaymentStatus.Pending, LocalDateTime.now());
    }
}
