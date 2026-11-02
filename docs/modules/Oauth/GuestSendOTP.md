Implement a Spring Boot endpoint in the existing project:

`POST /api/v1/auth/guest/send-otp`

Request body:
```json
{
  "email": "abc@gmail.com"
}
```

Requirements:

1. Follow the project’s existing controller, service, DTO, configuration, and error-handling conventions.
2. Create a request DTO with an `email` field. Use `@Valid` on the controller request body and `@NotBlank` plus `@Email` for email-format validation. If the project requires an explicit regex, use `@Pattern` alongside these annotations.
3. After validation, generate a cryptographically secure, six-digit numeric OTP using `SecureRandom`. Preserve leading zeros.
4. Use the existing `RedisTemplate` configuration. The Redis key must be `guest_booking:{email}`, with `{email}` replaced by the customer’s email.
5. Hash the OTP before storing it. Prefer HMAC-SHA-256 with a server-side secret configured outside the source code and Redis. Bind the hash to the email and OTP. Never store or log the plaintext OTP.
6. Set the Redis entry’s TTL to exactly 15 minutes.
7. For a resend to the same email, replace the previous OTP hash and restart the 15-minute TTL. Use one atomic Redis SET with expiration to overwrite the old entry; avoid separate delete and set operations.
8. Reuse the existing email service and email template in the project. Use “Confirm Booking” as the email subject/title, pass the plaintext OTP to the template, and state that it expires in 15 minutes.
9. Return HTTP 200 with the message `"Send Email success"` using the project’s existing response format. Do not include the OTP or its hash in the response.
10. Return success only after the email service successfully accepts the email for sending. If sending fails, use the project’s existing error handling and ensure cleanup cannot delete a newer OTP created by a concurrent resend.

Inspect the existing project before making changes and reuse its dependencies and email template. Add appropriate verification for invalid emails, six-digit OTP generation, hashed Redis storage, the 15-minute TTL, resend replacement, and email failure handling. Summarize the changed files and any required configuration afterward.