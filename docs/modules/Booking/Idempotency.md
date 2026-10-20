@RequestHeader("Idempotency-Key") String idempotencyKey
add column idempotency_key in booking table, mark unique

in booking service:
1. find booking by idempotency key
   if found:
    - booking user id != user id from jwt         → 403
    - same user but different rooms/dates (FE bug) → 422
    - same user, same rooms/dates, expired         → 410
    - same user, same rooms/dates, not expired     → 200 + old booking
2. if not found:
    - lock rooms (PESSIMISTIC_WRITE)
    - check overlap (ignore expired Pending)  → 409 if taken
    - save booking with idempotency key       → 201
    - catch DataIntegrityViolationException
      → find by key again → go back to step 1 verify
   
this prompt just remake add more itempoptency 
key[format.md](../format.md)