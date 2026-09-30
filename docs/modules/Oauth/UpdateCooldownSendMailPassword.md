This endpoint:http://localhost:8080/api/v1/users/me/password-change-request
update more redis in key password-reset-user:{userId}
→ sessionId
→ TTL 15m

Flow:
call api get jwt get id user
check redis password-reset-user:{userId} exist
if not 
    do the same endpoint but add more key in redis password-reset-user:{userId}
value :
→ sessionId
→ TTL 15m
if exits:
take sessionid from key password-reset-user:{userId} and delete key password-reset:ABC123
→ { userId: 42, ... }
→ TTL 15m
and delete key password-reset-user:{userId}
and then follow condition if not

POST /api/v1/users/me/password-change-request

1. Get JWT
   ↓
2. Extract userId from JWT
   ↓
3. Check:
   password-reset-user:{userId}

4. IF NOT EXISTS:
   ↓
   Generate new sessionId
   ↓
   SET password-reset:{sessionId}
   value = {
   userId: 42,
   ...
   }
   TTL = 15m
   ↓
   SET password-reset-user:{userId}
   value = sessionId
   TTL = 15m
   ↓
   Send email with new sessionId


5. IF EXISTS:
   ↓
   GET password-reset-user:{userId}
   → oldSessionId

   ↓
   DELETE password-reset:{oldSessionId}

   ↓
   DELETE password-reset-user:{userId}

   ↓
   Generate NEW sessionId

   ↓
   SET password-reset:{newSessionId}
   value = {
   userId: 42,
   ...
   }
   TTL = 15m

   ↓
   SET password-reset-user:{userId}
   value = newSessionId
   TTL = 15m

   ↓
   Send email with new sessionId
