# Feature Implementation Guide

## 1. Context

Allow user to booking rooms
## 5. Feature Requirements

No permission required.

### Requirement 1

Make it in the begin 
Add more Entity like this
@Entity
public class BookingRoom {

    @Id
    private Long id;

    @ManyToOne
    private Booking booking;

    @ManyToOne
    private Room room;

    private BigDecimal pricePerNight;
    private BigDecimal discountAmount;

    @ManyToOne
    private DiscountDetail discountDetail;
}
@Entity
public class Booking {

    @Id
    private Long id;

    private LocalDate checkIn;
    private LocalDate checkOut;

    @OneToMany(mappedBy = "booking")
    private List<BookingRoom> bookingRooms;

    // user, totalAmount, status...
}
so entity room 1 has many  BookingRoom
@ManyToOne(fetch = FetchType.LAZY)

    @JoinColumn(name = "booking_id", nullable = false)
### Requirement 2

follow step 
check day for checkin and checkout in req
Booking Date Validation Test Cases

Assume today = 2026-09-14

Case 1: Valid future booking
checkIn  = 2026-09-20
checkOut = 2026-09-25
Expected: PASS

Case 2: Check-in today
checkIn  = 2026-09-14
checkOut = 2026-09-15
Expected: PASS

Case 3: Long future booking
checkIn  = 2027-01-01
checkOut = 2027-01-10
Expected: PASS
Reason: There is no maximum booking date.

Case 4: Check-in is in the past
checkIn  = 2026-09-13
checkOut = 2026-09-20
Expected: FAIL
Reason: Check-in cannot be before today.

Case 5: Check-in and check-out are the same
checkIn  = 2026-09-20
checkOut = 2026-09-20
Expected: FAIL
Reason: Check-out must be after check-in.

Case 6: Check-out is before check-in
checkIn  = 2026-09-25
checkOut = 2026-09-20
Expected: FAIL
Reason: Check-out must be after check-in.

Case 7: Missing check-in
checkIn  = null
checkOut = 2026-09-20
Expected: FAIL
Reason: Check-in is required.

Case 8: Missing check-out
checkIn  = 2026-09-20
checkOut = null
Expected: FAIL
Reason: Check-out is required.

Case 9: Both dates are missing
checkIn  = null
checkOut = null
Expected: FAIL
Reason: Check-in and check-out are required.
 when day is valid 
next step check the rooms is available in Set if any of room is not available throw exception

next step check all the rooms is the same hotel 
if not throw exception

next step 
find in the booking room if any room is booked (pending or Completed) throw exception
ex:
Room Booking Availability Test Cases

New booking request:
roomIds = [1, 2, 3]
checkIn = 2026-09-20
checkOut = 2026-09-25


Case 1: No existing bookings

Room 1: no booking
Room 2: no booking
Room 3: no booking

Expected: PASS
Reason: All rooms are available.


Case 2: Existing booking ends before new check-in

Room 1 existing booking:
checkIn  = 2026-09-10
checkOut = 2026-09-18
status   = COMPLETED

Expected: PASS
Reason: No overlap.


Case 3: Existing booking ends exactly at new check-in

Room 1 existing booking:
checkIn  = 2026-09-15
checkOut = 2026-09-20
status   = COMPLETED

New booking:
checkIn = 2026-09-20

Expected: PASS
Reason: Existing booking ends exactly when the new booking starts.


Case 4: Existing booking starts exactly at new check-out

Room 1 existing booking:
checkIn  = 2026-09-25
checkOut = 2026-09-30
status   = COMPLETED

New booking:
checkOut = 2026-09-25

Expected: PASS
Reason: No overlap.


Case 5: Existing booking overlaps beginning of new booking

Room 1 existing booking:
checkIn  = 2026-09-18
checkOut = 2026-09-22
status   = COMPLETED

Expected: FAIL
Reason: Room 1 overlaps the requested date range.


Case 6: Existing booking is inside new booking

Room 2 existing booking:
checkIn  = 2026-09-21
checkOut = 2026-09-23
status   = COMPLETED

Expected: FAIL
Reason: Room 2 overlaps the requested date range.


Case 7: Existing booking contains entire new booking

Room 3 existing booking:
checkIn  = 2026-09-15
checkOut = 2026-09-30
status   = COMPLETED

Expected: FAIL
Reason: Room 3 overlaps the entire requested date range.


Case 8: Existing booking overlaps end of new booking

Room 2 existing booking:
checkIn  = 2026-09-23
checkOut = 2026-09-28
status   = COMPLETED

Expected: FAIL
Reason: Room 2 overlaps the requested date range.


Case 9: Exact same date range

Room 1 existing booking:
checkIn  = 2026-09-20
checkOut = 2026-09-25
status   = COMPLETED

Expected: FAIL
Reason: Exact date range already booked.


Case 10: Overlapping booking is CANCELLED

Room 1 existing booking:
checkIn  = 2026-09-21
checkOut = 2026-09-24
status   = CANCELLED

Expected: PASS
Reason: Cancelled bookings do not block the room.


Case 11: One room conflicts in multi-room request

Requested rooms:
[1, 2, 3]

Room 1: available
Room 2: existing booking 2026-09-22 to 2026-09-24, COMPLETED
Room 3: available

Expected: FAIL
Reason: Room 2 is unavailable.
The entire booking must be rejected.
Do not partially book Room 1 and Room 3.


Case 12: All rooms available

Requested rooms:
[1, 2, 3]

Room 1: no overlapping booking
Room 2: no overlapping booking
Room 3: only CANCELLED overlapping booking

Expected: PASS
Reason: All requested rooms are available.
Create one Booking with three BookingRoom records.
### Requirement 3

Describe the requirement.

---

## 6. API Requirements

If the feature requires API changes, define them here.

### Endpoint

[`Post` /api/v1/bookings

### Request

```json
{
"checkIn": "2026-09-20",
"checkOut": "2026-09-25",
"roomIds": [2, 5, 8]
}
```
### Response
```json
{
  "bookingId": 100,
  "checkIn": "2026-09-20",
  "checkOut": "2026-09-25",
  "status": "PENDING",
  "totalAmount": 2400.00,
  "rooms": [
    {
      "roomId": 2,
      "roomName": "Room 201",
      "pricePerNight": 150.00
    },
    {
      "roomId": 5,
      "roomName": "Room 202",
      "pricePerNight": 180.00
    },
    {
      "roomId": 8,
      "roomName": "Room 203",
      "pricePerNight": 150.00
    }
  ]
}
```[implement-feature.md](../../skill/implement-feature.md)