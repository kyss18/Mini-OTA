Request body:

{
  "email": "abc@gmail.com",
  "otp": "123456"
}

Requirements:
1. Follow the project’s existing controller, service, DTO, and response conventions. Reuse the existing guest OTP service and RedisTemplate.
2. Create a request DTO and validate it using @Valid:
   - email: @NotBlank and @Email.
   - otp: @NotBlank and @Pattern(regexp = "^[0-9]{6}$").
   - Keep otp as a String to preserve leading zeros.
3. Use exactly the same email normalization and Redis key construction as the existing send-otp endpoint: guest_booking:{email}, replacing {email} with the email.
4. Read the stored OTP hash from Redis. If the key is missing or expired, return HTTP 400 with the message "This OTP invalid".
5. Hashes cannot be decrypted. Inspect the existing send-otp implementation and verify using the same algorithm:
   - For HMAC-SHA-256, calculate the hash from the submitted OTP using the same secret, email binding, encoding, and input format. Compare hashes using a constant-time comparison.
   - For BCrypt, use passwordEncoder.matches(submittedOtp, storedHash). Do not encode again and compare strings.
6. If the OTP does not match, return HTTP 400 with the message "This OTP invalid".
7. If the OTP matches, atomically consume it so it can only be used once. Use a Redis compare-and-delete operation, such as a Lua script, to delete the key only if its value still equals the hash that was verified. Return success only if this deletion succeeds. This must prevent concurrent verification requests from both succeeding and prevent deletion of a newer OTP created by a resend.
8. Return HTTP 200 with the message "Verified success" using the project’s existing response format. Do not return or log the OTP, its hash, or the secret.
9. Reuse existing verification attempt limits. If none exist, enforce a maximum of five failed attempts per issued OTP in Redis, using atomic operations. Expire the attempt counter with the OTP and reset it when a new OTP is issued. Invalidate the OTP when the limit is reached.
10. Allow guest access to this endpoint through the existing Spring Security configuration.
11. Verify valid, incorrect, expired, missing, malformed, and already-used OTPs, attempt limits, and concurrent verification/resend behavior.
