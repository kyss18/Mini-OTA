package com.Mini_OTA.rebuild.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Sinh + đọc ngược mã tham chiếu booking trong nội dung chuyển khoản SePay.
// Dùng chung cho SePayPayment (sinh mã lúc tạo QR) và SePayWebhookController
// (đọc lại mã lúc nhận webhook) — để 2 chỗ không bao giờ lệch định dạng nhau.
//
// Định dạng "MB" + 6-8 chữ số khớp ĐÚNG mẫu "Nhận diện mã thanh toán" SePay đã
// có sẵn cho tài khoản này (dashboard SePay > Cấu hình công ty > Mã thanh
// toán: MB[0-9]{6,8}) — dùng số đó để dashboard SePay cũng tự nhận diện đúng
// giao dịch, không chỉ riêng webhook của mình. Đổi mẫu bên dashboard SePay thì
// phải sửa lại đúng ở đây cho khớp.
public final class SePayBookingRef {
    private static final Pattern PATTERN = Pattern.compile("\\bMB(\\d{6,8})\\b");

    private SePayBookingRef() {
    }

    public static String format(Long bookingId) {
        // %06d: đệm tối thiểu 6 chữ số (id < 1 triệu), KHÔNG cắt bớt nếu id đã
        // đủ/thừa 6 chữ số — id tới 99.999.999 vẫn còn nằm trong mẫu 6-8 số.
        return "MB" + String.format("%06d", bookingId);
    }

    // null nếu content không chứa mã nào khớp mẫu.
    public static Long extract(String content) {
        if (content == null) {
            return null;
        }
        Matcher matcher = PATTERN.matcher(content);
        return matcher.find() ? Long.valueOf(matcher.group(1)) : null;
    }
}
