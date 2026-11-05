package com.Mini_OTA.rebuild.domain.redis;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 1 lần dùng — phát ra ngay sau khi Google trả về thành công (OAuth2SuccessHandler),
// đổi lấy access_token thật ở POST /auth/oauth2/exchange (AuthService.exchangeOAuth2Code).
// Chỉ lưu userId, KHÔNG lưu sẵn token: exchange mint token mới tại lúc đổi,
// để code bị lộ (vd. nằm trong URL/lịch sử trình duyệt) không tự nó là 1 access
// token sống — phải đổi qua endpoint mới dùng được, và chỉ dùng được 1 lần.
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class OAuth2HandoffSession {
    private Long userId;
}
