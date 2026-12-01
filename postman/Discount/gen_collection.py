#!/usr/bin/env python3
"""Generates postman/Discount/Discount.postman_collection.json + environment."""
import json, os, sys

OUT = sys.argv[1]

PRELUDE = """let j = {}; try { j = pm.response.json(); } catch (e) {}
const d = (j && j.data !== undefined) ? j.data : undefined;
const env = k => pm.environment.get(k);
const num = v => (v === null || v === undefined || v === '') ? NaN : Number(v);
const pushCleanup = id => { if (!id) return; const a = JSON.parse(env('cleanupDiscountIds') || '[]'); if (!a.includes(id)) a.push(id); pm.environment.set('cleanupDiscountIds', JSON.stringify(a)); };
"""

def lines(s):
    return s.strip('\n').split('\n')

def req(name, method, url, token=None, body=None, tests='', pre='', desc='', headers=None):
    h = []
    if token:
        h.append({"key": "Authorization", "value": "Bearer {{%s}}" % token})
    if body is not None:
        h.append({"key": "Content-Type", "value": "application/json"})
    for k, v in (headers or {}).items():
        h.append({"key": k, "value": v})
    item = {"name": name, "request": {"method": method, "header": h, "url": "{{baseUrl}}" + url}}
    if desc:
        item["request"]["description"] = desc
    if body is not None:
        item["request"]["body"] = {"mode": "raw", "raw": body, "options": {"raw": {"language": "json"}}}
    ev = []
    if pre:
        ev.append({"listen": "prerequest", "script": {"type": "text/javascript", "exec": lines(pre)}})
    ev.append({"listen": "test", "script": {"type": "text/javascript", "exec": lines(PRELUDE + tests)}})
    item["event"] = ev
    return item

def folder(name, items, desc=''):
    f = {"name": name, "item": items}
    if desc:
        f["description"] = desc
    return f

def dbody(hotel='{{hotelAId}}', name='"Postman test 20%"', value='20', unit='"PERCENT"',
          start='"{{D1}}"', end='"{{D2}}"', rooms='[{{roomA1Id}}]', active='true',
          omit=(), unit_key='discountUnit'):
    fields = [("hotelId", hotel), ("name", name), ("discountValue", value), (unit_key, unit),
              ("startDate", start), ("endDate", end), ("roomIds", rooms), ("active", active)]
    parts = ['  "%s": %s' % (k, v) for k, v in fields if k not in omit]
    return "{\n" + ",\n".join(parts) + "\n}"

SKIP_IF_NOT_OWNER = """if (pm.environment.get('ownerScoped') !== 'true') {
  console.log('SKIP: owner account has no hotel, owner-scope test not applicable');
  pm.execution.skipRequest();
}"""

STATUS = lambda code: "pm.test('status %d', () => pm.response.to.have.status(%d));\n" % (code, code)
ENVELOPE = """pm.test('envelope has statuscode/error/message/data', () => { ['statuscode','error','message','data'].forEach(k => pm.expect(j).to.have.property(k)); });
"""
DISCOUNT_SHAPE = """pm.test('Discount object shape (discountUnit, roomIds, audit)', () => {
  ['id','hotelId','name','discountValue','discountUnit','startDate','endDate','active','roomIds','createdAt'].forEach(k => pm.expect(d).to.have.property(k));
  pm.expect(d).to.not.have.property('unit');
  pm.expect(d.roomIds).to.be.an('array');
});
"""

def val400(msg=None, string_error=False):
    s = STATUS(400)
    if string_error:
        s += "pm.test('error is a single string (malformed body -> HttpMessageNotReadable handler)', () => pm.expect(j.error).to.be.a('string').and.not.empty);\n"
    else:
        s += "pm.test('error is an array of strings', () => { pm.expect(j.error).to.be.an('array'); j.error.forEach(e => pm.expect(e).to.be.a('string')); });\n"
    if msg:
        s += "pm.test('error mentions spec message: %s', () => pm.expect(JSON.stringify(j.error)).to.include(%s));\n" % (msg.replace("'", ""), json.dumps(msg))
    s += "if (pm.response.code === 201 && d && d.id) pushCleanup(d.id);\n"
    return s

def valid201(label):
    return STATUS(201) + "pm.test('%s accepted', () => pm.expect(d && d.id).to.be.ok);\nif (d && d.id) pushCleanup(d.id);\n" % label

# ---------------------------------------------------------------- 00 Auth
auth = folder("00 Auth", [
    req("Admin login", "POST", "/api/v1/auth/login",
        body='{\n  "email": "{{adminEmail}}",\n  "password": "{{adminPassword}}"\n}',
        tests=STATUS(200) + """
pm.test('access_token returned', () => pm.expect(d.access_token).to.be.a('string').and.not.empty);
pm.test('admin hotelId = 0 (system admin)', () => pm.expect(num(d.user.hotelId)).to.eql(0));
pm.environment.set('adminToken', d.access_token);
// reset per-run state
['ownerToken','mgrToken','ownerScoped','ownerHotelId','hotelAId','hotelBId','roomA1Id','roomA1Price','roomB1Id','createdRoom',
 'discountId','tempDiscountId','discountBId','hotelWideDiscountId','bookingId','bookingSubtotal','bookingDiscount','payableAmount',
 'booking2Id','booking2Payable','bookingNightly'].forEach(k => pm.environment.set(k, ''));
pm.environment.set('cleanupDiscountIds', '[]');
pm.environment.set('mgrToken', d.access_token);
""",
        desc="Login with the seeded admin. Token field is `data.access_token` (RestLoginDTO wrapped by FormatResponse). Also resets the per-run env vars."),
    req("Owner login", "POST", "/api/v1/auth/login",
        body='{\n  "email": "{{ownerEmail}}",\n  "password": "{{ownerPassword}}"\n}',
        tests=STATUS(200) + """
pm.test('access_token returned', () => pm.expect(d.access_token).to.be.a('string').and.not.empty);
if (d && d.access_token) {
  pm.environment.set('ownerToken', d.access_token);
  const hid = d.user ? d.user.hotelId : null;
  pm.environment.set('ownerHotelId', hid == null ? '' : String(hid));
  if (hid != null && Number(hid) !== 0) {
    pm.environment.set('ownerScoped', 'true');
    pm.environment.set('mgrToken', d.access_token);
  } else {
    pm.environment.set('ownerScoped', 'false');
    console.log('Owner has no hotel (hotelId=' + hid + '); discount management falls back to admin token.');
  }
}
""",
        desc="Owner login. If `data.user.hotelId` is a real hotel, the owner becomes the manager (`mgrToken`) and hotel A = owner's hotel. Otherwise the admin manages discounts for an existing hotel (seed owner `utkim113` is created without a hotel in StartupRunner)."),
])

# ---------------------------------------------------------------- 01 Setup
setup = folder("01 Setup", [
    req("Compute dates D..D+7", "GET", "/api/v1/hotels?page=1&size=1",
        pre="""// Also done at collection level; repeated here so the folder can run alone.
const pad = n => String(n).padStart(2, '0');
const fmt = x => x.getFullYear() + '-' + pad(x.getMonth() + 1) + '-' + pad(x.getDate());
// 'today' = server business date (Asia/Ho_Chi_Minh, see DiscountPricing.ZONE), not the runner's local zone.
// VN is UTC+7 with no DST: shift now by +7h and read the UTC date.
const base = new Date(Date.now() + 7 * 3600000);
const add = n => { const x = new Date(base.getTime() + n * 86400000); return x.toISOString().slice(0, 10); };
// D = today + dOffset days (env `dOffset`, default 30). Raise it if existing discounts overlap D..D+7.
const off = Number(pm.environment.get('dOffset')) || 30;
for (let i = 0; i <= 7; i++) pm.environment.set('D' + i, add(off + i));
pm.environment.set('D50', add(80)); pm.environment.set('D60', add(90));
pm.environment.set('today', add(0)); pm.environment.set('yesterday', add(-1));""",
        tests=STATUS(200) + "pm.test('D0 is set (today + 30)', () => pm.expect(env('D0')).to.match(/^\\d{4}-\\d{2}-\\d{2}$/));\n",
        desc="Pre-request computes D = today + 30 days and D+1..D+7, D50 (=today+80), D60 (=today+90), today, yesterday (YYYY-MM-DD). The GET is only a harmless ping."),
    req("Resolve hotel A and hotel B", "GET", "/api/v1/hotels?page=1&size=30",
        tests=STATUS(200) + """
const hotels = (d && d.result) || [];
const ownerHid = env('ownerHotelId');
let a = null;
if (env('ownerScoped') === 'true') {
  a = Number(ownerHid);
} else {
  const h = hotels.find(h => Number(h.id) !== 0 && (h.rooms || []).length > 0);
  a = h ? Number(h.id) : null;
}
pm.test('hotel A resolved', () => pm.expect(a).to.be.a('number').and.not.eql(0));
pm.environment.set('hotelAId', a == null ? '' : String(a));
const b = hotels.find(h => Number(h.id) !== 0 && Number(h.id) !== a && (h.rooms || []).length > 0);
pm.test('hotel B (with a room) resolved', () => pm.expect(b).to.be.ok);
if (b) { pm.environment.set('hotelBId', String(b.id)); pm.environment.set('roomB1Id', String(b.rooms[0].id)); }
""",
        desc="Hotel A = owner's hotel (when the owner has one) or the first hotel with rooms. Hotel B = another hotel with at least one room; B1 = its first room."),
    req("Create room A1 (1,000,000/night)", "POST", "/api/v1/rooms", token="ownerToken",
        pre="""if (pm.environment.get('ownerScoped') !== 'true') {
  console.log('SKIP: rooms can only be created by a user of hotel A; will pick an existing room instead');
  pm.execution.skipRequest();
}""",
        body="""{
  "hotelId": {{hotelAId}},
  "name": "Postman A1 {{$timestamp}}",
  "price": 1000000,
  "capacity": 2,
  "allowSmoking": false,
  "allowPets": false,
  "thumbnail": "https://picsum.photos/seed/postman-a1/600/400",
  "cancellationPolicy": true,
  "description": "Room created by the Discount Postman collection",
  "amenities_id": [],
  "viewIds": [],
  "discount_id": []
}""",
        tests=STATUS(201) + """
pm.test('room price = 1000000', () => pm.expect(num(d.price)).to.eql(1000000));
if (d && d.id) { pm.environment.set('roomA1Id', String(d.id)); pm.environment.set('roomA1Price', String(num(d.price))); pm.environment.set('createdRoom', 'true'); }
""",
        desc="ReqCreateRoomDTO. Only the hotel's own user can create a room (RoomService.create_room), so this is skipped when the owner has no hotel."),
    req("Fallback: pick existing room of hotel A", "GET", "/api/v1/hotel/{{hotelAId}}/rooms?page=1&size=10",
        pre="""if (pm.environment.get('roomA1Id')) { console.log('SKIP: room A1 already created'); pm.execution.skipRequest(); }""",
        tests=STATUS(200) + """
const rooms = (d && d.result) || [];
pm.test('hotel A has at least one room', () => pm.expect(rooms.length).to.be.above(0));
if (rooms.length) { pm.environment.set('roomA1Id', String(rooms[0].id)); pm.environment.set('roomA1Price', String(num(rooms[0].price))); }
""",
        desc="Only runs when A1 could not be created. Stores the existing room's price; booking assertions are computed from `roomA1Price`. The room must be free on D..D+7."),
])

# ---------------------------------------------------------------- 02 CRUD
crud = folder("02 Discount CRUD", [
    req("Create discount P (20%, A1, D+1..D+2)", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(),
        tests=STATUS(201) + ENVELOPE + DISCOUNT_SHAPE + """
pm.test('belongs to hotel A', () => pm.expect(num(d.hotelId)).to.eql(num(env('hotelAId'))));
pm.test('values echoed', () => { pm.expect(d.name).to.eql('Postman test 20%'); pm.expect(num(d.discountValue)).to.eql(20); pm.expect(d.discountUnit).to.eql('PERCENT'); pm.expect(d.startDate).to.eql(env('D1')); pm.expect(d.endDate).to.eql(env('D2')); pm.expect(d.active).to.eql(true); });
pm.test('roomIds = [A1]', () => pm.expect(d.roomIds.map(Number)).to.eql([num(env('roomA1Id'))]));
if (d && d.id) pm.environment.set('discountId', String(d.id));
""", desc="CRUD-01 / E2E. Spec 3.3. `hotelId` is ignored for owners and required for admin."),
    req("Get discount by id", "GET", "/api/v1/discounts/{{discountId}}", token="mgrToken",
        tests=STATUS(200) + ENVELOPE + DISCOUNT_SHAPE + """
pm.test('same id and hotel', () => { pm.expect(num(d.id)).to.eql(num(env('discountId'))); pm.expect(num(d.hotelId)).to.eql(num(env('hotelAId'))); });
pm.test('hotelName present', () => pm.expect(d.hotelName).to.be.a('string'));
"""),
    req("List discounts", "GET", "/api/v1/discounts?page=1&size=100", token="mgrToken",
        tests=STATUS(200) + ENVELOPE + """
pm.test('paginated meta/result', () => { ['current','pageSize','totalPages','total'].forEach(k => pm.expect(d.meta).to.have.property(k)); pm.expect(d.result).to.be.an('array'); });
pm.test('contains discount P', () => pm.expect(d.result.map(x => Number(x.id))).to.include(num(env('discountId'))));
pm.test('sorted by startDate desc', () => { const s = d.result.map(x => x.startDate); for (let i = 1; i < s.length; i++) pm.expect(s[i - 1] >= s[i]).to.eql(true); });
if (env('ownerScoped') === 'true') pm.test('owner sees only hotel A', () => d.result.forEach(x => pm.expect(num(x.hotelId)).to.eql(num(env('hotelAId')))));
"""),
    req("List with filter name~'*test*'", "GET", "/api/v1/discounts?filter=name~'*test*'&page=1&size=100", token="mgrToken",
        tests=STATUS(200) + """
pm.test('every result name contains "test"', () => d.result.forEach(x => pm.expect(x.name.toLowerCase()).to.include('test')));
pm.test('contains discount P', () => pm.expect(d.result.map(x => Number(x.id))).to.include(num(env('discountId'))));
""", desc="LIST-03"),
    req("List with filter that matches nothing", "GET", "/api/v1/discounts?filter=name~'*zzq-no-match-qzz*'&page=1&size=10", token="mgrToken",
        tests=STATUS(200) + "pm.test('result is []', () => pm.expect(d.result).to.eql([]));\n", desc="LIST-03 (no match)"),
    req("List paging page=1&size=2", "GET", "/api/v1/discounts?page=1&size=2", token="mgrToken",
        tests=STATUS(200) + """
pm.test('meta.current = 1, pageSize = 2', () => { pm.expect(num(d.meta.current)).to.eql(1); pm.expect(num(d.meta.pageSize)).to.eql(2); });
pm.test('at most 2 results', () => pm.expect(d.result.length).to.be.at.most(2));
pm.test('totalPages = ceil(total/2)', () => pm.expect(num(d.meta.totalPages)).to.eql(Math.ceil(num(d.meta.total) / 2)));
""", desc="LIST-04 (shape only; exact 3-item fixture not guaranteed)"),
    req("List paging page=2&size=2", "GET", "/api/v1/discounts?page=2&size=2", token="mgrToken",
        tests=STATUS(200) + "pm.test('meta.current = 2', () => pm.expect(num(d.meta.current)).to.eql(2));\n"),
    req("Update discount P (rename)", "PUT", "/api/v1/discounts/{{discountId}}", token="mgrToken",
        body=dbody(name='"Postman test 20% (updated)"'),
        tests=STATUS(200) + DISCOUNT_SHAPE + """
pm.test('name updated', () => pm.expect(d.name).to.eql('Postman test 20% (updated)'));
pm.test('other fields unchanged', () => { pm.expect(num(d.discountValue)).to.eql(20); pm.expect(d.startDate).to.eql(env('D1')); pm.expect(d.endDate).to.eql(env('D2')); });
""", desc="CRUD-03 / spec 3.4"),
    req("Admin update with hotelId of B (hotel must not change)", "PUT", "/api/v1/discounts/{{discountId}}", token="adminToken",
        body=dbody(hotel='{{hotelBId}}', name='"Postman test 20% (updated)"'),
        tests=STATUS(200) + "pm.test('still belongs to hotel A', () => pm.expect(num(d.hotelId)).to.eql(num(env('hotelAId'))));\n",
        desc="CRUD-04"),
    req("Toggle P active=false", "PUT", "/api/v1/discounts/{{discountId}}", token="mgrToken",
        body=dbody(name='"Postman test 20% (updated)"', active='false'),
        tests=STATUS(200) + "pm.test('active = false', () => pm.expect(d.active).to.eql(false));\n"),
    req("Toggle P active=true", "PUT", "/api/v1/discounts/{{discountId}}", token="mgrToken",
        body=dbody(name='"Postman test 20% (updated)"', active='true'),
        tests=STATUS(200) + "pm.test('active = true', () => pm.expect(d.active).to.eql(true));\n"),
    req("Create temp discount (to delete)", "POST", "/api/v1/discounts", token="mgrToken",
        body=dbody(name='"Postman temp delete"', start='"{{D50}}"', end='"{{D50}}"'),
        tests=STATUS(201) + "if (d && d.id) { pm.environment.set('tempDiscountId', String(d.id)); pushCleanup(d.id); }\n",
        desc="Separate discount for the delete flow, so P stays for booking tests. Dated D50 so it never touches the bookings."),
    req("Delete temp discount", "DELETE", "/api/v1/discounts/{{tempDiscountId}}", token="mgrToken",
        tests=STATUS(200) + "pm.test('data is null', () => pm.expect(d).to.eql(null));\n", desc="CRUD-05 / spec 3.5"),
    req("Get temp discount after delete -> 404", "GET", "/api/v1/discounts/{{tempDiscountId}}", token="mgrToken",
        tests=STATUS(404)),
    req("List no longer contains temp discount", "GET", "/api/v1/discounts?page=1&size=100", token="mgrToken",
        tests=STATUS(200) + "pm.test('temp discount gone', () => pm.expect(d.result.map(x => Number(x.id))).to.not.include(num(env('tempDiscountId'))));\n"),
])

# ---------------------------------------------------------------- 03 Validation
F = '"{{D50}}"'  # far date for valid boundary cases
val = folder("03 Validation", [
    req("VAL-01 name empty", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(name='""', start=F, end=F),
        tests=val400("Discount name is required")),
    req("VAL-01 name whitespace only", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(name='"   "', start=F, end=F),
        tests=val400("Discount name is required")),
    req("VAL-01 name 51 chars", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(name='"%s"' % ("A" * 51), start=F, end=F),
        tests=val400("Discount name must be at most 50 characters")),
    req("VAL-01 name 50 chars (valid)", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(name='"%s"' % ("B" * 50), start=F, end=F),
        tests=valid201("50-char name")),
    req("VAL-02 PERCENT -1", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(value='-1', start=F, end=F),
        tests=val400("Discount value must be between 0 and 100")),
    req("VAL-02 PERCENT 0", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(value='0', start=F, end=F),
        tests=val400("Discount value must be between 0 and 100")),
    req("VAL-02 PERCENT 100", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(value='100', start=F, end=F),
        tests=val400("Discount value must be between 0 and 100")),
    req("VAL-02 PERCENT 101", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(value='101', start=F, end=F),
        tests=val400("Discount value must be between 0 and 100")),
    req("VAL-02 PERCENT 99 (valid)", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(name='"Postman val 99"', value='99', start=F, end=F),
        tests=valid201("99%")),
    req("VAL-03 FIXED_AMOUNT -1", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(value='-1', unit='"FIXED_AMOUNT"', start=F, end=F),
        tests=val400("Discount value must be greater than 0")),
    req("VAL-03 FIXED_AMOUNT 0", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(value='0', unit='"FIXED_AMOUNT"', start=F, end=F),
        tests=val400("Discount value must be greater than 0")),
    req("VAL-03 FIXED_AMOUNT 1 (valid)", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(name='"Postman val fixed 1"', value='1', unit='"FIXED_AMOUNT"', start=F, end=F),
        tests=valid201("FIXED_AMOUNT 1")),
    req("VAL-04 startDate > endDate", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(start='"{{D2}}"', end='"{{D1}}"'),
        tests=val400("Start date must be before or equal to end date")),
    req("VAL-05 endDate yesterday", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(start='"{{yesterday}}"', end='"{{yesterday}}"'),
        tests=val400("End date must not be in the past")),
    req("VAL-05 endDate today (valid)", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(name='"Postman val today"', rooms='[]', start='"{{today}}"', end='"{{today}}"'),
        tests=valid201("endDate = today"),
        desc="roomIds=[] and dated today, so it cannot affect the D..D+7 bookings."),
    req("VAL-06 roomIds contains room of hotel B", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(rooms='[{{roomA1Id}}, {{roomB1Id}}]', start=F, end=F),
        tests=val400("does not belong to this hotel")),
    req("VAL-06 roomIds contains unknown room", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(rooms='[999999999]', start=F, end=F),
        tests=val400("Room 999999999 does not belong to this hotel")),
    req("VAL-07 admin create without hotelId", "POST", "/api/v1/discounts", token="adminToken", body=dbody(omit=('hotelId',), start=F, end=F),
        tests=val400("Hotel is required")),
    req("VAL-07 admin create with hotelId 0", "POST", "/api/v1/discounts", token="adminToken", body=dbody(hotel='0', start=F, end=F),
        tests=val400("Hotel is required")),
    req("VAL-07 admin create with unknown hotelId", "POST", "/api/v1/discounts", token="adminToken", body=dbody(hotel='999999999', rooms='[]', start=F, end=F),
        tests=val400("This hotel is not exist")),
    req("VAL-08 unknown discountUnit enum", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(unit='"BOGUS"', start=F, end=F),
        tests=val400(string_error=True), desc="Bad enum -> HttpMessageNotReadable -> error is a single string."),
    req("VAL-08 legacy field 'unit' instead of discountUnit", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(unit_key='unit', start=F, end=F),
        tests=val400("Discount unit is required"), desc="`unit` is ignored, so discountUnit is missing -> validation array."),
    req("VAL-08 wrong type for discountValue", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(value='"twenty"', start=F, end=F),
        tests=val400(string_error=True)),
    req("VAL-08 bad date format", "POST", "/api/v1/discounts", token="mgrToken", body=dbody(start='"2026/12/01"', end='"2026/12/02"'),
        tests=val400(string_error=True)),
    req("VAL-08 PUT with missing fields", "PUT", "/api/v1/discounts/{{discountId}}", token="mgrToken", body='{\n  "name": "Postman partial"\n}',
        tests=val400("Active is required")),
    req("Discount P unchanged after failed PUT", "GET", "/api/v1/discounts/{{discountId}}", token="mgrToken",
        tests=STATUS(200) + "pm.test('name unchanged', () => pm.expect(d.name).to.eql('Postman test 20% (updated)'));\npm.test('still active, 20%', () => { pm.expect(d.active).to.eql(true); pm.expect(num(d.discountValue)).to.eql(20); });\n"),
], desc="Each invalid case expects 400 with `error` as an array of strings (spec 3.6). Valid boundary cases are dated far away (D50) or roomIds=[] today, and are deleted in 99 Cleanup.")

# ---------------------------------------------------------------- 04 Auth / Scope
scope = folder("04 Auth-Scope", [
    req("No token: list discounts -> 401", "GET", "/api/v1/discounts", tests=STATUS(401)),
    req("No token: create discount -> 401", "POST", "/api/v1/discounts", body=dbody(start=F, end=F), tests=STATUS(401)),
    req("Invalid token: get discount -> 401", "GET", "/api/v1/discounts/{{discountId}}",
        headers={"Authorization": "Bearer not-a-real-jwt"}, tests=STATUS(401)),
    req("Owner without hotel -> 403 on discount list", "GET", "/api/v1/discounts", token="ownerToken",
        pre="""if (pm.environment.get('ownerScoped') !== 'false') { console.log('SKIP: owner has a hotel'); pm.execution.skipRequest(); }""",
        tests=STATUS(403) + "pm.test('error mentions not allowed to manage discounts', () => pm.expect(JSON.stringify(j.error)).to.include('You are not allowed to manage discounts'));\n",
        desc="A caller whose User.hotel is null gets 403. Runs only when the owner login has no hotelId."),
    req("Admin creates discount on hotel B", "POST", "/api/v1/discounts", token="adminToken",
        body=dbody(hotel='{{hotelBId}}', name='"Postman test hotel B"', rooms='[{{roomB1Id}}]', start=F, end=F),
        tests=STATUS(201) + "pm.test('belongs to hotel B', () => pm.expect(num(d.hotelId)).to.eql(num(env('hotelBId'))));\nif (d && d.id) { pm.environment.set('discountBId', String(d.id)); pushCleanup(d.id); }\n",
        desc="Fixture for owner-scope tests and AUTH-06."),
    req("Admin reads discount of hotel B", "GET", "/api/v1/discounts/{{discountBId}}", token="adminToken",
        tests=STATUS(200), desc="AUTH-06"),
    req("Admin list filtered by hotelId=A", "GET", "/api/v1/discounts?hotelId={{hotelAId}}&page=1&size=100", token="adminToken",
        tests=STATUS(200) + "pm.test('only hotel A', () => d.result.forEach(x => pm.expect(num(x.hotelId)).to.eql(num(env('hotelAId')))));\npm.test('contains P', () => pm.expect(d.result.map(x => Number(x.id))).to.include(num(env('discountId'))));\n",
        desc="LIST-01"),
    req("Owner GET discount of hotel B -> 404", "GET", "/api/v1/discounts/{{discountBId}}", token="ownerToken",
        pre=SKIP_IF_NOT_OWNER, tests=STATUS(404), desc="AUTH-03"),
    req("Owner PUT discount of hotel B -> 403", "PUT", "/api/v1/discounts/{{discountBId}}", token="ownerToken",
        pre=SKIP_IF_NOT_OWNER, body=dbody(hotel='{{hotelBId}}', name='"Hacked by owner A"', rooms='[]', start=F, end=F),
        tests=STATUS(403), desc="AUTH-04"),
    req("Owner DELETE discount of hotel B -> 403", "DELETE", "/api/v1/discounts/{{discountBId}}", token="ownerToken",
        pre=SKIP_IF_NOT_OWNER, tests=STATUS(403), desc="AUTH-04"),
    req("Discount B unchanged", "GET", "/api/v1/discounts/{{discountBId}}", token="adminToken",
        tests=STATUS(200) + "pm.test('name unchanged', () => pm.expect(d.name).to.eql('Postman test hotel B'));\n"),
    req("Owner list with hotelId=B still only sees A", "GET", "/api/v1/discounts?hotelId={{hotelBId}}&page=1&size=100", token="ownerToken",
        pre=SKIP_IF_NOT_OWNER,
        tests=STATUS(200) + "pm.test('only hotel A', () => d.result.forEach(x => pm.expect(num(x.hotelId)).to.eql(num(env('hotelAId')))));\npm.test('does not contain discount B', () => pm.expect(d.result.map(x => Number(x.id))).to.not.include(num(env('discountBId'))));\n",
        desc="LIST-02"),
    req("Owner create with hotelId=B -> 403 or created for A", "POST", "/api/v1/discounts", token="ownerToken",
        pre=SKIP_IF_NOT_OWNER, body=dbody(hotel='{{hotelBId}}', name='"Postman owner wrong hotel"', rooms='[]', start=F, end=F),
        tests="""pm.test('403, or 201 assigned to hotel A', () => {
  pm.expect([201, 403]).to.include(pm.response.code);
  if (pm.response.code === 201) pm.expect(num(d.hotelId)).to.eql(num(env('hotelAId')));
});
if (pm.response.code === 201 && d && d.id) pushCleanup(d.id);
""", desc="AUTH-05: spec allows either."),
], desc="Owner-scope requests are skipped when the owner account has no hotel.")

# ---------------------------------------------------------------- 05 Room tags
TAG_HAS = """const tags = (r && r.discounts) || [];
pm.test('discounts[] is an array', () => pm.expect(r && r.discounts).to.be.an('array'));
pm.test('discounts[] contains P', () => pm.expect(tags.map(t => Number(t.id))).to.include(num(env('discountId'))));
const t = tags.find(t => Number(t.id) === num(env('discountId')));
if (t) pm.test('tag shape (TAG-08)', () => { ['id','name','discountValue','discountUnit','startDate','endDate'].forEach(k => pm.expect(t).to.have.property(k)); pm.expect(t.discountUnit).to.eql('PERCENT'); pm.expect(num(t.discountValue)).to.eql(20); });
"""
TAG_NOT = """const tags = (r && r.discounts) || [];
pm.test('discounts[] is an array', () => pm.expect(r && r.discounts).to.be.an('array'));
pm.test('discounts[] does NOT contain P', () => pm.expect(tags.map(t => Number(t.id))).to.not.include(num(env('discountId'))));
"""
tags = folder("05 Room tags", [
    req("GET room A1 has tag P", "GET", "/api/v1/rooms/{{roomA1Id}}",
        tests=STATUS(200) + "const r = d;\n" + TAG_HAS + "pm.test('price unchanged', () => pm.expect(num(d.price)).to.eql(num(env('roomA1Price'))));\n",
        desc="Public, no token. Spec 4."),
    req("GET hotel A detail: A1 has tag P", "GET", "/api/v1/hotels/{{hotelAId}}",
        tests=STATUS(200) + "const r = ((d && d.rooms) || []).find(x => Number(x.id) === num(env('roomA1Id')));\npm.test('A1 present in hotel rooms', () => pm.expect(r).to.be.ok);\n" + TAG_HAS),
    req("GET room B1 has no tag P", "GET", "/api/v1/rooms/{{roomB1Id}}",
        tests=STATUS(200) + "const r = d;\n" + TAG_NOT),
    req("Toggle P off", "PUT", "/api/v1/discounts/{{discountId}}", token="mgrToken",
        body=dbody(name='"Postman test 20% (updated)"', active='false'),
        tests=STATUS(200)),
    req("GET room A1: tag hidden while inactive", "GET", "/api/v1/rooms/{{roomA1Id}}",
        tests=STATUS(200) + "const r = d;\n" + TAG_NOT, desc="TAG-05"),
    req("Toggle P on", "PUT", "/api/v1/discounts/{{discountId}}", token="mgrToken",
        body=dbody(name='"Postman test 20% (updated)"', active='true'),
        tests=STATUS(200)),
    req("GET room A1: tag back", "GET", "/api/v1/rooms/{{roomA1Id}}",
        tests=STATUS(200) + "const r = d;\n" + TAG_HAS),
    req("Create hotel-wide discount (roomIds=[])", "POST", "/api/v1/discounts", token="mgrToken",
        body=dbody(name='"Postman test hotel-wide"', value='50000', unit='"FIXED_AMOUNT"', rooms='[]', start='"{{D60}}"', end='"{{D60}}"'),
        tests=STATUS(201) + "pm.test('roomIds = []', () => pm.expect(d.roomIds).to.eql([]));\nif (d && d.id) { pm.environment.set('hotelWideDiscountId', String(d.id)); pushCleanup(d.id); }\n",
        desc="TAG-02. Dated D60 so it never touches the booking nights."),
    req("GET room A1 has hotel-wide tag", "GET", "/api/v1/rooms/{{roomA1Id}}",
        tests=STATUS(200) + "pm.test('contains hotel-wide discount', () => pm.expect((d.discounts || []).map(t => Number(t.id))).to.include(num(env('hotelWideDiscountId'))));\npm.test('TAG-06: both tags present', () => pm.expect((d.discounts || []).map(t => Number(t.id))).to.include(num(env('discountId'))));\n"),
    req("GET room B1 has no hotel-wide tag of A", "GET", "/api/v1/rooms/{{roomB1Id}}",
        tests=STATUS(200) + "pm.test('B1 does not show A hotel-wide discount', () => pm.expect((d.discounts || []).map(t => Number(t.id))).to.not.include(num(env('hotelWideDiscountId'))));\n"),
    req("Wishlist: admin adds A1", "POST", "/api/v1/wishlist/rooms/{{roomA1Id}}", token="adminToken",
        tests="pm.test('added (2xx) or already there', () => pm.expect(pm.response.code).to.be.oneOf([200, 201, 409]));\n"),
    req("Wishlist: A1 has tag P", "GET", "/api/v1/wishlist", token="adminToken",
        tests=STATUS(200) + """
// Wishlist entity shape is not fixed by the spec: look for the A1 room object anywhere in the payload.
let r = null;
(function walk(o) { if (r || !o || typeof o !== 'object') return; if (Number(o.id) === num(env('roomA1Id')) && 'price' in o) { r = o; return; } Object.values(o).forEach(walk); })(d);
pm.test('A1 found in wishlist', () => pm.expect(r).to.be.ok);
""" + TAG_HAS),
    req("Wishlist: admin removes A1", "DELETE", "/api/v1/wishlist/rooms/{{roomA1Id}}", token="adminToken",
        tests=STATUS(200)),
])

# ---------------------------------------------------------------- 06 Booking
BOOK1 = """const p = num(env('roomA1Price'));
const per = Math.round(p * 20 / 100);
const sub = 3 * p, disc = 2 * per, pay = sub - disc;
"""
booking = folder("06 Booking", [
    req("Create booking A1 D..D+3 (P applies 2 nights)", "POST", "/api/v1/bookings", token="adminToken",
        headers={"Idempotency-Key": "{{$guid}}"},
        body='{\n  "roomIds": [{{roomA1Id}}],\n  "checkIn": "{{D0}}",\n  "checkOut": "{{D3}}"\n}',
        tests=STATUS(201) + BOOK1 + """
if (d && d.bookingId) { pm.environment.set('bookingId', String(d.bookingId)); pm.environment.set('bookingSubtotal', String(num(d.subtotalAmount))); pm.environment.set('bookingDiscount', String(num(d.discountAmount))); pm.environment.set('payableAmount', String(num(d.payableAmount))); }
pm.test('subtotalAmount = 3 x price (' + sub + ')', () => pm.expect(num(d.subtotalAmount)).to.eql(sub));
pm.test('discountAmount = 2 x round(price x 20%) (' + disc + ')', () => pm.expect(num(d.discountAmount)).to.eql(disc));
pm.test('payableAmount = ' + pay, () => pm.expect(num(d.payableAmount)).to.eql(pay));
pm.test('nights = 3', () => pm.expect(num(d.nights)).to.eql(3));
pm.test('totalAmount = payableAmount (amount actually paid)', () => pm.expect(num(d.totalAmount)).to.eql(num(d.payableAmount)));
const room = (d.rooms || []).find(x => Number(x.roomId) === num(env('roomA1Id')));
pm.test('rooms[] has A1 with subtotal/discountAmount/total', () => { pm.expect(room).to.be.ok; pm.expect(num(room.subtotal)).to.eql(sub); pm.expect(num(room.discountAmount)).to.eql(disc); pm.expect(num(room.total)).to.eql(pay); });
pm.test('rooms[].discounts[] = P x 2 nights', () => {
  pm.expect(room.discounts).to.be.an('array').with.lengthOf(1);
  const x = room.discounts[0];
  pm.expect(num(x.discountId)).to.eql(num(env('discountId')));
  pm.expect(x.discountUnit).to.eql('PERCENT');
  pm.expect(num(x.discountValue)).to.eql(20);
  pm.expect(num(x.nights)).to.eql(2);
  pm.expect(num(x.amount)).to.eql(disc);
  pm.expect(x.name).to.eql('Postman test 20% (updated)');
});
const nightly = (room && room.nightly) || [];
const days = [env('D0'), env('D1'), env('D2')];
pm.test('rooms[].nightly has 3 entries in date order', () => { pm.expect(nightly).to.be.an('array').with.lengthOf(3); pm.expect(nightly.map(n => n.date)).to.eql(days); });
pm.test('each night has date/price/discount/final/discountId', () => nightly.forEach(n => ['date','price','discount','final','discountId'].forEach(k => pm.expect(n).to.have.property(k))));
pm.test('night D: no discount (discount 0, final = price, discountId null)', () => { const n = nightly[0]; pm.expect(num(n.price)).to.eql(p); pm.expect(num(n.discount)).to.eql(0); pm.expect(num(n.final)).to.eql(p); pm.expect(n.discountId).to.eql(null); });
pm.test('nights D+1, D+2: P applied (discount ' + per + ', final ' + (p - per) + ')', () => [1, 2].forEach(i => { const n = nightly[i]; pm.expect(num(n.price)).to.eql(p); pm.expect(num(n.discount)).to.eql(per); pm.expect(num(n.final)).to.eql(p - per); pm.expect(num(n.discountId)).to.eql(num(env('discountId'))); }));
pm.test('sum(nightly.discount) = room discountAmount, sum(nightly.final) = room total', () => { pm.expect(nightly.reduce((a, n) => a + num(n.discount), 0)).to.eql(num(room.discountAmount)); pm.expect(nightly.reduce((a, n) => a + num(n.final), 0)).to.eql(num(room.total)); });
pm.environment.set('bookingNightly', JSON.stringify(nightly.map(n => [n.date, Number(n.price), Number(n.discount), Number(n.final), n.discountId == null ? null : Number(n.discountId)])));
""", desc="BOOK-02 / E2E-03. Booked with the admin token so it shows up in /bookings/me (admin has BOOKING_READ_OWN). With A1 at 1,000,000: 3,000,000 / 400,000 / 2,600,000. Money serializes as 2600000.00, so all comparisons are numeric. totalAmount = payableAmount (the amount the guest actually pays, after discount). Values are computed from `roomA1Price` so the fallback room also works. Room must be free on D..D+3."),
    req("Lookup booking", "GET", "/api/v1/bookings/lookup?id={{bookingId}}&email={{adminEmail}}",
        tests=STATUS(200) + """
pm.test('same amounts as create', () => { pm.expect(num(d.subtotalAmount)).to.eql(num(env('bookingSubtotal'))); pm.expect(num(d.discountAmount)).to.eql(num(env('bookingDiscount'))); pm.expect(num(d.payableAmount)).to.eql(num(env('payableAmount'))); });
const room = (d.rooms || []).find(x => Number(x.roomId) === num(env('roomA1Id')));
pm.test('per-room discount detail present', () => pm.expect(room && room.discounts && room.discounts.length).to.eql(1));
const nightlyKey = r => JSON.stringify((r && r.nightly || []).map(n => [n.date, Number(n.price), Number(n.discount), Number(n.final), n.discountId == null ? null : Number(n.discountId)]));
pm.test('rooms[].nightly unchanged (snapshot)', () => { const r = (d.rooms || []).find(x => Number(x.roomId) === num(env('roomA1Id'))); pm.expect(nightlyKey(r)).to.eql(env('bookingNightly')); });
""", desc="SNAP-01 (public, id + email). nightly[] must equal the create response."),
    req("My bookings", "GET", "/api/v1/bookings/me", token="adminToken",
        tests=STATUS(200) + """
const b = (d || []).find(x => Number(x.id) === num(env('bookingId')));
pm.test('booking present in /me', () => pm.expect(b).to.be.ok);
pm.test('subtotalAmount/discountAmount/payableAmount on /me', () => { pm.expect(num(b.subtotalAmount)).to.eql(num(env('bookingSubtotal'))); pm.expect(num(b.discountAmount)).to.eql(num(env('bookingDiscount'))); pm.expect(num(b.payableAmount)).to.eql(num(env('payableAmount'))); });
""", desc="SNAP-01. ResMyBookingDTO uses `id` (not bookingId)."),
    req("Create booking A1 D+5..D+7 (no discount)", "POST", "/api/v1/bookings", token="adminToken",
        headers={"Idempotency-Key": "{{$guid}}"},
        body='{\n  "roomIds": [{{roomA1Id}}],\n  "checkIn": "{{D5}}",\n  "checkOut": "{{D7}}"\n}',
        tests=STATUS(201) + """const p = num(env('roomA1Price'));
if (d && d.bookingId) { pm.environment.set('booking2Id', String(d.bookingId)); pm.environment.set('booking2Payable', String(num(d.payableAmount))); }
pm.test('2 x price / 0 / 2 x price', () => { pm.expect(num(d.subtotalAmount)).to.eql(2 * p); pm.expect(num(d.discountAmount)).to.eql(0); pm.expect(num(d.payableAmount)).to.eql(2 * p); });
const room = (d.rooms || []).find(x => Number(x.roomId) === num(env('roomA1Id')));
pm.test('rooms[].discounts = []', () => pm.expect(room.discounts).to.eql([]));
pm.test('totalAmount = payableAmount (no discount = 2 x price)', () => pm.expect(num(d.totalAmount)).to.eql(2 * p));
pm.test('rooms[].nightly: 2 nights at full price, discountId null', () => {
  pm.expect(room.nightly).to.be.an('array').with.lengthOf(2);
  pm.expect(room.nightly.map(n => n.date)).to.eql([env('D5'), env('D6')]);
  room.nightly.forEach(n => { pm.expect(num(n.price)).to.eql(p); pm.expect(num(n.discount)).to.eql(0); pm.expect(num(n.final)).to.eql(p); pm.expect(n.discountId).to.eql(null); });
});
""", desc="BOOK-01 / PAY-06 fixture (used by the Stripe request)."),
    req("Disable P after booking (snapshot check)", "PUT", "/api/v1/discounts/{{discountId}}", token="mgrToken",
        body=dbody(name='"Postman test 20% (updated)"', active='false'), tests=STATUS(200)),
    req("Lookup booking after P disabled: amounts unchanged", "GET", "/api/v1/bookings/lookup?id={{bookingId}}&email={{adminEmail}}",
        tests=STATUS(200) + "pm.test('payableAmount unchanged (snapshot)', () => pm.expect(num(d.payableAmount)).to.eql(num(env('payableAmount'))));\npm.test('discount detail kept', () => pm.expect(num(d.discountAmount)).to.eql(num(env('bookingDiscount'))));\n" + """const nightlyKey = r => JSON.stringify((r && r.nightly || []).map(n => [n.date, Number(n.price), Number(n.discount), Number(n.final), n.discountId == null ? null : Number(n.discountId)]));
pm.test('rooms[].nightly unchanged (snapshot)', () => { const r = (d.rooms || []).find(x => Number(x.roomId) === num(env('roomA1Id'))); pm.expect(nightlyKey(r)).to.eql(env('bookingNightly')); });
""",
        desc="SNAP-03 / E2E-05"),
    req("Re-enable P", "PUT", "/api/v1/discounts/{{discountId}}", token="mgrToken",
        body=dbody(name='"Postman test 20% (updated)"', active='true'), tests=STATUS(200)),
])

# ---------------------------------------------------------------- 07 Payment
payment = folder("07 Payment", [
    req("SePay create-payment-intent", "POST", "/api/v1/payment/create-payment-intent", token="adminToken",
        body='{\n  "bookingId": {{bookingId}},\n  "provider": "SEPAY"\n}',
        tests=STATUS(200) + """
pm.test('provider SEPAY', () => pm.expect(d.paymentProvider).to.eql('SEPAY'));
pm.test('amount == payableAmount', () => pm.expect(num(d.amount)).to.eql(num(env('payableAmount'))));
pm.test('QR url amount == payableAmount', () => pm.expect(d.qrImageUrl).to.include('amount=' + num(env('payableAmount'))));
pm.test('transferContent present', () => pm.expect(d.transferContent).to.match(/^MB\\d{6,8}$/));
""", desc="PAY-02 / E2E-04. Path is public, but BookingService.fetch_id needs a logged-in user (optionalUser.get()), so the booking owner's token (admin) is sent; without it the NoSuchElementException is forwarded to /error and surfaces as 401. SePayPayment now uses Booking.resolvePayableAmount() (no x nights)."),
    req("Stripe create-payment-intent (booking without discount)", "POST", "/api/v1/payment/create-payment-intent", token="adminToken",
        pre="""if (pm.environment.get('runStripe') !== 'true') {
  console.log('SKIP: Stripe not enabled for this run (set env runStripe=true when a Stripe TEST key is configured)');
  pm.execution.skipRequest();
}""",
        body='{\n  "bookingId": {{booking2Id}},\n  "provider": "STRIPE"\n}',
        tests=STATUS(200) + """
pm.test('clientSecret returned', () => pm.expect(d.clientSecret).to.be.a('string').and.not.empty);
const sk = env('stripeSecretKey');
if (sk && d && d.clientSecret) {
  const pi = d.clientSecret.split('_secret_')[0];
  pm.sendRequest({ url: 'https://api.stripe.com/v1/payment_intents/' + pi, method: 'GET', header: { Authorization: 'Bearer ' + sk } }, (err, res) => {
    pm.test('Stripe PaymentIntent.amount == payableAmount (VND, zero-decimal)', () => { pm.expect(err).to.eql(null); const b = res.json(); pm.expect(b.amount).to.eql(num(env('booking2Payable'))); pm.expect(b.currency).to.eql('vnd'); });
  });
}
""", desc="EXPECTED TO BE SKIPPED by default. Stripe creates a real PaymentIntent against the key in STRIPE_SECRET_KEY; run only with a TEST key by setting env `runStripe=true`. The API response does not expose PaymentIntent.amount, so the amount assertion (expects PaymentIntent.amount == payableAmount in VND, no x100) only runs when env `stripeSecretKey` (a test sk_) is also set and the script can read the PaymentIntent from Stripe. Uses the no-discount booking (PAY-06) so the SePay booking stays untouched."),
    req("SePay webhook wrong amount (payable - 1)", "POST", "/api/v1/payment/sepay/webhook",
        pre="""if (!pm.environment.get('sepayWebhookApiKey')) { console.log('SKIP: sepayWebhookApiKey not set (must equal SEPAY_WEBHOOK_API_KEY of the app)'); pm.execution.skipRequest(); }
pm.environment.set('webhookContent', 'MB' + String(pm.environment.get('bookingId')).padStart(6, '0'));
pm.environment.set('webhookAmount', String(Number(pm.environment.get('payableAmount')) - 1));""",
        headers={"Authorization": "Apikey {{sepayWebhookApiKey}}"},
        body='{\n  "id": {{$randomInt}}{{$randomInt}},\n  "gateway": "MBBank",\n  "transactionDate": "2026-01-01 00:00:00",\n  "accountNumber": "0000",\n  "content": "{{webhookContent}}",\n  "transferType": "in",\n  "transferAmount": {{webhookAmount}},\n  "referenceCode": "PM-{{$timestamp}}"\n}',
        tests=STATUS(200) + "pm.test('AMOUNT_MISMATCH', () => pm.expect(j.outcome).to.eql('AMOUNT_MISMATCH'));\n",
        desc="PAY-04. Webhook auth = header `Authorization: Apikey <SEPAY_WEBHOOK_API_KEY>`; skipped if env `sepayWebhookApiKey` is empty. Response is NOT wrapped in the envelope."),
    req("SePay webhook wrong amount (payable + 1)", "POST", "/api/v1/payment/sepay/webhook",
        pre="""if (!pm.environment.get('sepayWebhookApiKey')) { pm.execution.skipRequest(); }
pm.environment.set('webhookAmount', String(Number(pm.environment.get('payableAmount')) + 1));""",
        headers={"Authorization": "Apikey {{sepayWebhookApiKey}}"},
        body='{\n  "id": {{$randomInt}}{{$randomInt}},\n  "content": "{{webhookContent}}",\n  "transferType": "in",\n  "transferAmount": {{webhookAmount}}\n}',
        tests=STATUS(200) + "pm.test('AMOUNT_MISMATCH', () => pm.expect(j.outcome).to.eql('AMOUNT_MISMATCH'));\n"),
    req("SePay webhook gross subtotal (should not match)", "POST", "/api/v1/payment/sepay/webhook",
        pre="""if (!pm.environment.get('sepayWebhookApiKey')) { pm.execution.skipRequest(); }
pm.environment.set('webhookAmount', String(pm.environment.get('bookingSubtotal')));""",
        headers={"Authorization": "Apikey {{sepayWebhookApiKey}}"},
        body='{\n  "id": {{$randomInt}}{{$randomInt}},\n  "content": "{{webhookContent}}",\n  "transferType": "in",\n  "transferAmount": {{webhookAmount}}\n}',
        tests=STATUS(200) + "pm.test('AMOUNT_MISMATCH (subtotal is not the payable amount)', () => pm.expect(j.outcome).to.eql('AMOUNT_MISMATCH'));\n"),
    req("Booking still Pending after mismatches", "GET", "/api/v1/bookings/lookup?id={{bookingId}}&email={{adminEmail}}",
        pre="""if (!pm.environment.get('sepayWebhookApiKey')) { pm.execution.skipRequest(); }""",
        tests=STATUS(200) + "pm.test('status Pending', () => pm.expect(d.paymentStatus).to.eql('Pending'));\n"),
    req("SePay webhook exact payableAmount -> MARKED_PAID", "POST", "/api/v1/payment/sepay/webhook",
        pre="""if (!pm.environment.get('sepayWebhookApiKey')) { pm.execution.skipRequest(); }
pm.environment.set('webhookAmount', String(pm.environment.get('payableAmount')));""",
        headers={"Authorization": "Apikey {{sepayWebhookApiKey}}"},
        body='{\n  "id": {{$randomInt}}{{$randomInt}},\n  "content": "{{webhookContent}}",\n  "transferType": "in",\n  "transferAmount": {{webhookAmount}}\n}',
        tests=STATUS(200) + "pm.test('MARKED_PAID', () => pm.expect(j.outcome).to.eql('MARKED_PAID'));\n", desc="PAY-03"),
    req("Booking Completed after webhook", "GET", "/api/v1/bookings/lookup?id={{bookingId}}&email={{adminEmail}}",
        pre="""if (!pm.environment.get('sepayWebhookApiKey')) { pm.execution.skipRequest(); }""",
        tests=STATUS(200) + "pm.test('status Completed', () => pm.expect(d.paymentStatus).to.eql('Completed'));\n"),
])

# ---------------------------------------------------------------- 99 Cleanup
cleanup = folder("99 Cleanup", [
    req("Delete discount P (+ extra discounts)", "DELETE", "/api/v1/discounts/{{discountId}}", token="adminToken",
        tests=STATUS(200) + """
const ids = JSON.parse(env('cleanupDiscountIds') || '[]').filter(id => String(id) !== env('discountId'));
ids.forEach(id => pm.sendRequest({ url: env('baseUrl') + '/api/v1/discounts/' + id, method: 'DELETE', header: { Authorization: 'Bearer ' + env('adminToken') } }, (err, res) => {
  pm.test('cleanup discount ' + id + ' (200 or already gone 404)', () => pm.expect([200, 404]).to.include(res.code));
}));
pm.environment.set('cleanupDiscountIds', '[]');
""", desc="Deletes P with the admin token, then every other discount created by the run (ids collected in env `cleanupDiscountIds`)."),
    req("Lookup booking after P deleted: snapshot kept", "GET", "/api/v1/bookings/lookup?id={{bookingId}}&email={{adminEmail}}",
        tests=STATUS(200) + """
pm.test('payableAmount unchanged', () => pm.expect(num(d.payableAmount)).to.eql(num(env('payableAmount'))));
const room = (d.rooms || []).find(x => Number(x.roomId) === num(env('roomA1Id')));
pm.test('discount snapshot (name/value/unit/nights/amount) kept', () => { const x = room.discounts[0]; pm.expect(x.name).to.eql('Postman test 20% (updated)'); pm.expect(num(x.discountValue)).to.eql(20); pm.expect(x.discountUnit).to.eql('PERCENT'); pm.expect(num(x.nights)).to.eql(2); });
const nightlyKey = r => JSON.stringify((r && r.nightly || []).map(n => [n.date, Number(n.price), Number(n.discount), Number(n.final), n.discountId == null ? null : Number(n.discountId)]));
pm.test('rooms[].nightly unchanged (snapshot)', () => { const r = (d.rooms || []).find(x => Number(x.roomId) === num(env('roomA1Id'))); pm.expect(nightlyKey(r)).to.eql(env('bookingNightly')); });
""", desc="SNAP-04. nightly[] keeps date/price/discount/final/discountId after the discount is deleted."),
    req("Cancel booking 1", "PATCH", "/api/v1/bookings/{{bookingId}}/cancel", token="adminToken",
        tests="pm.test('cancelled, or not cancellable any more (paid)', () => pm.expect(pm.response.code).to.be.oneOf([200, 400, 409]));\n",
        desc="Frees the room nights. Non-200 is tolerated (e.g. already paid via the webhook)."),
    req("Cancel booking 2", "PATCH", "/api/v1/bookings/{{booking2Id}}/cancel", token="adminToken",
        pre="if (!pm.environment.get('booking2Id')) pm.execution.skipRequest();",
        tests="pm.test('cancelled or tolerated', () => pm.expect(pm.response.code).to.be.oneOf([200, 400, 409]));\n"),
    req("Delete room A1 (only if created by this run)", "DELETE", "/api/v1/rooms/{{roomA1Id}}?cascade=true", token="ownerToken",
        pre="if (pm.environment.get('createdRoom') !== 'true') { console.log('SKIP: room was not created by this run'); pm.execution.skipRequest(); }",
        tests="pm.test('room deleted, or kept because bookings reference it', () => pm.expect(pm.response.code).to.be.oneOf([200, 400, 409, 500]));\nif (pm.response.code !== 200) console.log('Room A1 not deleted: ' + pm.response.text());\n",
        desc="Rooms with bookings may not be deletable (FK); that is tolerated and logged."),
])

COLLECTION_PRE = """const pad = n => String(n).padStart(2, '0');
const fmt = x => x.getFullYear() + '-' + pad(x.getMonth() + 1) + '-' + pad(x.getDate());
// 'today' = server business date (Asia/Ho_Chi_Minh, see DiscountPricing.ZONE), not the runner's local zone.
// VN is UTC+7 with no DST: shift now by +7h and read the UTC date.
const base = new Date(Date.now() + 7 * 3600000);
const add = n => { const x = new Date(base.getTime() + n * 86400000); return x.toISOString().slice(0, 10); };
// D = today + dOffset days (env `dOffset`, default 30). Raise it if existing discounts overlap D..D+7.
const off = Number(pm.environment.get('dOffset')) || 30;
for (let i = 0; i <= 7; i++) pm.environment.set('D' + i, add(off + i));
pm.environment.set('D50', add(80)); pm.environment.set('D60', add(90));
pm.environment.set('today', add(0)); pm.environment.set('yesterday', add(-1));"""

collection = {
    "info": {
        "name": "Mini-OTA Discount",
        "description": "Discount API (docs/modules/Discount/DISCOUNT_API.md) + effect on room tags, booking price and payment amount. Run folders in order. "
                       "D = today + 30 days. Discount management uses `mgrToken` = owner token when the owner has a hotel, else the admin token.",
        "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json",
    },
    "event": [{"listen": "prerequest", "script": {"type": "text/javascript", "exec": lines(COLLECTION_PRE)}}],
    "item": [auth, setup, crud, val, scope, tags, booking, payment, cleanup],
}

env_vals = [
    ("baseUrl", "http://localhost:8080", "default"),
    ("adminEmail", "admin@gmail.com", "default"),
    ("adminPassword", "123456", "secret"),
    ("ownerEmail", "utkim113@gmail.com", "default"),
    ("ownerPassword", "123456", "secret"),
    ("adminToken", "", "secret"), ("ownerToken", "", "secret"), ("mgrToken", "", "secret"),
    ("ownerScoped", "", "default"), ("ownerHotelId", "", "default"),
    ("hotelAId", "", "default"), ("hotelBId", "", "default"),
    ("roomA1Id", "", "default"), ("roomA1Price", "", "default"), ("roomB1Id", "", "default"), ("createdRoom", "", "default"),
    ("discountId", "", "default"), ("tempDiscountId", "", "default"), ("discountBId", "", "default"), ("hotelWideDiscountId", "", "default"),
    ("cleanupDiscountIds", "[]", "default"),
    ("bookingId", "", "default"), ("bookingSubtotal", "", "default"), ("bookingDiscount", "", "default"), ("payableAmount", "", "default"),
    ("booking2Id", "", "default"), ("booking2Payable", "", "default"), ("bookingNightly", "", "default"),
    ("webhookContent", "", "default"), ("webhookAmount", "", "default"),
    ("dOffset", "30", "default"), ("today", "", "default"), ("yesterday", "", "default"),
] + [("D%d" % i, "", "default") for i in range(8)] + [("D50", "", "default"), ("D60", "", "default")] + [
    ("runStripe", "false", "default"),
    ("stripeSecretKey", "", "secret"),
    ("sepayWebhookApiKey", "", "secret"),
]
environment = {
    "name": "Mini-OTA Discount (local)",
    "values": [{"key": k, "value": v, "type": t, "enabled": True} for k, v, t in env_vals],
    "_postman_variable_scope": "environment",
}

os.makedirs(OUT, exist_ok=True)
with open(os.path.join(OUT, "Discount.postman_collection.json"), "w", encoding="utf-8") as f:
    json.dump(collection, f, ensure_ascii=False, indent=2)
with open(os.path.join(OUT, "Discount.postman_environment.json"), "w", encoding="utf-8") as f:
    json.dump(environment, f, ensure_ascii=False, indent=2)

for fo in collection["item"]:
    print(fo["name"])
    for it in fo["item"]:
        print("   %-7s %s" % (it["request"]["method"], it["name"]))
