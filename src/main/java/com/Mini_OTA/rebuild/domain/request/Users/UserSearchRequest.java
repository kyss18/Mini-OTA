package com.Mini_OTA.rebuild.domain.request.Users;

import lombok.Getter;
import lombok.Setter;

// Query params for GET /api/v1/admin/users (UserService.searchUsers), bound
// with @ModelAttribute. All optional; blank/whitespace-only values are
// ignored by UserSpecification.search.
//   emailName   - prefix of the email (case-insensitive, LIKE wildcards escaped)
//   emailDomain - exact domain after '@', with or without the leading '@'
//                 ("gmail.com" or "@gmail.com")
//   roleId      - exact role id
@Getter
@Setter
public class UserSearchRequest {
    private String emailName;
    private String emailDomain;
    private Long roleId;
}
