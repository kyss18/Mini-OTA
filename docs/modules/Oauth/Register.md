# Feature Implementation Guide

## 1. Context

This requrest allow user can register an account with a valid email 




## 5. Feature Requirements

Implement the following:
write controller service in AuthController and AuthService that i already created

### Requirement 1
Add more requeset "POST /api/v1/auth/register/send-otp-register"
req Only need email
create the map with redis 
key: "session_create_otp:{mail}"
value : otp generated in 6 digit number 
the key can save on redis and value need to hash on redis 
example: On redis
"key":"session_create_otp:utkim113@gmail.com"
"value": {
"otp":"342425rgsfsg",
"expireTime":"10 minutes"
"TTL":1 minutes ( 60 seconds for resend otp)(ttl equal now + 1 minutes)
}
"value":"123456" 123456 is the otp generated wil hash save save on redis (342425rgsfsg)
and send this email to user with the otp generated and this otp has expire time 10 minutes
when client call req to send otp 
send email require OTP and expiration in template
### Requirement 2
```json
{
  "fullName": "t",
  "username": "t",
  "email": "utkim113d@gmail.com",
  "otp": ....
  "password": "123456",
  "phone": "0345504530",
  "role": "CUSTOMER"
  
}
```
when user already fill this form and already check @valid 
getemail from dto compare to redis and compare with otp 
if otp is valid then create user and return user
if doesn't valid then return otp is not valid
(remember compare with hash) in redis

### Requirement 3

Using the template engine to send the email
write more logic about send email in SendEmailService
---
## 4. Resend rate limit email
Create a new endpoint "POST /api/v1/auth/register/resend-otp-register"
req Only need email
check redis key: session_create_otp:{mail}
get value: "TTL": if over time they can resend otp again
if not over time they can't resend otp again 1 minutes
if redis key is expired (10 minuate)then return otp follow the requirement 1 

## 6. API Requirements

If the feature requires API changes, define them here.

### Endpoint

`METHOD Post /api/v1/auth/register`

### Request

```json
{
  "fullName": "t",
  "username": "t",
  "email": "utkim113d@gmail.com",
  "otp": ....
  "password": "123456",
  "phone": "0345504530",
  "role": "CUSTOMER"
  
}
### Response
```json
{
  "id": 123,
  "fullName": "t",
  "username": "t",
  "email": "utkim113d@gmail.com",
  "phone": "0345504530",
  "role": "CUSTOMER"
}
[implement-feature.md](../../skill/implement-feature.md)