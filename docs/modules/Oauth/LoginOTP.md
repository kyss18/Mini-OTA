# Feature Implementation Guide

## 1. Context

This is the context in which the feature is allow user can login without password.
## 5. Feature Requirements

Do the same with api login but without password.
when success set cookie with refresh token
access give the response 


### Requirement 1
When they input their email fe click send OTP
This call api (send otp for login ) 
you can write more request in controller
create key in redis 

"session_login:{email}"
"value":
{
"otp":otp generated(hashing and save on redis)
"expireTime":"10 minutes"
"TTL":1 minutes ( 60 seconds for resend otp)(ttl equal now + 1 minutes)
}
send mail otp for user with otp generated not hashing
attach expire time to mail


### Requirement 2

Describe the requirement.

### Requirement 3

Describe the requirement.

---

## 6. API Requirements

If the feature requires API changes, define them here.

### Endpoint

`METHOD /api/...`

### Request

```json
{
}