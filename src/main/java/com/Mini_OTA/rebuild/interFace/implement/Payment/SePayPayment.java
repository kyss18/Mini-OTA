package com.Mini_OTA.rebuild.interFace.implement.Payment;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.ExceptionMessageArrayList;
import com.Mini_OTA.rebuild.domain.response.Payment.PaymentInitResult;
import com.Mini_OTA.rebuild.interFace.PaymentGateWay;
import com.Mini_OTA.rebuild.util.SePayBookingRef;
import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.stripe.exception.StripeException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.util.List;

// Chuyển khoản ngân hàng qua SePay — khác hẳn Stripe: không có SDK, không gọi
// API nào lúc tạo "payment". SePay chỉ ĐỌC tài khoản ngân hàng đã đăng ký
// (SMS/Open Banking) và tự gọi webhook về khi phát hiện giao dịch khớp, nên
// "tạo thanh toán" ở đây thuần là dựng URL ảnh QR VietQR (endpoint ảnh tĩnh
// công khai của SePay, không cần auth) + mã nội dung chuyển khoản để khách tự
// gõ tay nếu không quét QR được.
@Service
public class SePayPayment implements PaymentGateWay {
    // Số tài khoản + "mã ngân hàng" (đúng tên SePay yêu cầu trong URL QR, vd
    // "MBBank", "ACB" — xem tài liệu SePay, không phải mã BIN) của tài khoản đã
    // đăng ký nhận tiền bên SePay. Để trống (.env chưa điền) thì vẫn dựng được
    // URL nhưng ảnh sẽ lỗi — chấp nhận được ở giai đoạn demo, không chặn boot
    // như Stripe (Stripe thiếu key là tắt hẳn được tính năng, SePay thiếu thì
    // chỉ mỗi QR không hiện).
    @Value("${sepay.account-number:}")
    private String accountNumber;
    @Value("${sepay.bank-code:}")
    private String bankCode;
    // Tên hiển thị cho khách (vd "MB Bank") — có thể khác bankCode dùng trong URL.
    @Value("${sepay.bank-name:}")
    private String bankName;

    @Override
    public PaymentProvider getPaymentProvider() {
        return PaymentProvider.SEPAY;
    }
    
    @Override
    public PaymentInitResult createPayment(Booking booking, String paymentMethodId ,boolean saveCard) {
        // Số tiền phải trả sau giảm giá, chốt lúc tạo booking
        // (docs/modules/Discount/DISCOUNT_API.md mục 6) — KHÔNG nhân số đêm nữa
        // (Booking.amount đã là tổng cả kỳ ở; payableAmount đã trừ giảm giá).
        // Nội dung QR một khi đã gửi cho khách là cố định, sai thì khách chuyển
        // sai tiền thật — webhook (BookingService.markPaidIfAmountMatches) so
        // đúng số này.
        BigDecimal amount = booking.resolvePayableAmount();
        if (amount == null || amount.signum() <= 0) {
            throw new ExceptionMessageArrayList(List.of("This booking has nothing to pay"));
        }

        // Mã tham chiếu — xem SePayBookingRef để biết lý do đúng định dạng
        // "MB" + 6-8 số (khớp mẫu "Nhận diện mã thanh toán" SePay đã có sẵn).
        String content = SePayBookingRef.format(booking.getId());

        String qrImageUrl = UriComponentsBuilder.fromUriString("https://qr.sepay.vn/img")
                .queryParam("acc", accountNumber)
                .queryParam("bank", bankCode)
                .queryParam("amount", amount.longValueExact())
                .queryParam("des", content)
                .toUriString();

        PaymentInitResult result = new PaymentInitResult();
        result.setPaymentProvider(PaymentProvider.SEPAY);
        result.setQrImageUrl(qrImageUrl);
        result.setTransferContent(content);
        result.setBankAccountNumber(accountNumber);
        result.setBankName(bankName);
        result.setAmount(amount);
        return result;
    }
}
