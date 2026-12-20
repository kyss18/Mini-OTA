# Admin user search: frontend integration guide

This guide covers the admin "Quản lý user" page: a filtered, paginated user list and the two dropdowns that drive it.

Backend details and rules: [docs/modules/search/user-search.md](../modules/search/user-search.md) · Controller reference: [UserController.md](UserController.md)

## At a glance

| What | Method + path | Returns (`data`) |
|---|---|---|
| Email-domain dropdown | `GET /api/v1/admin/users/email-domains` | `string[]` |
| Role dropdown | `GET /api/v1/roles` (needs `ROLE_READ`) | `Role[]` (`id`, `roleName`, `level`, ...) |
| User list (filtered + paged) | `GET /api/v1/admin/users` | `{ meta, result }` |

- **Base URL:** `http://localhost:8080`
- **Auth:** every call needs `Authorization: Bearer <accessToken>`, and the logged-in user's role must have the **`USER_READ_ALL`** permission (plus **`ROLE_READ`** for the role dropdown). Without it the API returns 403, and the page should not be shown.
- **CORS:** the backend currently allows the origin `http://localhost:3000` only. If the FE runs on another origin, ask the backend to add it, or call through your dev proxy.

## Page flow

```
page load ─┬─► GET /admin/users/email-domains ─► fill "Email domain" select
           ├─► GET /roles                      ─► fill "Role" select
           └─► GET /admin/users?page=1&size=20 ─► table + pagination

user types / picks a filter ─► GET /admin/users?emailName=..&emailDomain=..&roleId=..&page=1
user changes page / sort    ─► same call, new page / sort
```

- Load both dropdowns once per page visit. Domains only change when users are added or deleted.
- When any filter changes, go back to `page=1`.
- Debounce the `emailName` text box (about 300 ms) so each keystroke doesn't fire a request.

## Response envelope

Every response, success or error, has this shape:

```ts
interface ApiResponse<T> {
  statuscode: number;     // same as the HTTP status
  message: string;        // success: endpoint message; error: e.g. "Call API failed"
  data: T | null;         // null on error
  error: string | string[] | null; // null on success; human-readable reason on error
}
```

## TypeScript types

```ts
// GET /api/v1/admin/users/email-domains
export type EmailDomain = string; // e.g. "gmail.com" (lowercase, no "@")

// GET /api/v1/roles — only roles below the caller, ordered by level
export interface RoleItem {
  id: number;
  roleName: string;     // e.g. "ROLE_OWNER", "ROLE_STAFF", "CUSTOMER"
  description: string | null;
  active: boolean;
  isDefault: boolean;
  level: number;        // bigger number = less privilege
  permissions: { id: number; permissionName: string; module: string }[];
}

// GET /api/v1/admin/users
export interface UserSearchParams {
  emailName?: string;    // text anywhere before "@", any case ("113" finds utkim113@...)
  emailDomain?: string;  // exact domain: "gmail.com" or "@gmail.com"
  roleId?: number;       // id from RoleItem
  page?: number;         // 1-based (1 = first page)
  size?: number;         // default 20, max 100
  sort?: string;         // "email,asc" | "email,desc" | "createdAt,desc" ...
}

export interface PageMeta {
  current: number;    // 1-based current page
  pageSize: number;
  totalPages: number;
  total: number;      // number of matching users (all pages)
}

export interface AdminUser {
  id: number;
  email: string;
  fullName: string | null;
  username: string | null;
  phone: string | null;
  roleId: number | null;
  roleName: string | null;
  hotelId: number | null;  // 0 = system admin, >0 = owner/staff of that hotel, null = customer
  createdAt: string | null; // ISO-8601 instant, e.g. "2026-11-20T08:00:00Z"
  updatedAt: string | null;
  createdBy: string | null;
  updatedBy: string | null;
}

export interface UserPage {
  meta: PageMeta;
  result: AdminUser[];
}
```

## API client (fetch, framework-agnostic)

```ts
const BASE_URL = import.meta.env.VITE_API_URL ?? "http://localhost:8080";

export class ApiError extends Error {
  constructor(public status: number, public body: ApiResponse<unknown> | null) {
    super(
      Array.isArray(body?.error) ? body!.error.join(", ") : body?.error ?? `HTTP ${status}`
    );
  }
}

async function apiGet<T>(path: string, token: string, query?: Record<string, unknown>): Promise<T> {
  const url = new URL(path, BASE_URL);
  for (const [key, value] of Object.entries(query ?? {})) {
    // Skip empty filters: the API ignores blanks anyway, this keeps URLs clean.
    if (value === undefined || value === null || String(value).trim() === "") continue;
    url.searchParams.set(key, String(value));
  }

  const res = await fetch(url, {
    headers: { Authorization: `Bearer ${token}` },
    credentials: "include",
  });
  const body = (await res.json().catch(() => null)) as ApiResponse<T> | null;
  if (!res.ok || !body) throw new ApiError(res.status, body);
  return body.data as T;
}

export const userSearchApi = {
  getEmailDomains: (token: string) =>
    apiGet<EmailDomain[]>("/api/v1/admin/users/email-domains", token),

  getRoles: (token: string) =>
    apiGet<RoleItem[]>("/api/v1/roles", token),

  searchUsers: (token: string, params: UserSearchParams = {}) =>
    apiGet<UserPage>("/api/v1/admin/users", token, { page: 1, size: 20, ...params }),
};
```

## React usage example

```tsx
import { useEffect, useState } from "react";

export function AdminUserPage({ token }: { token: string }) {
  const [domains, setDomains] = useState<string[]>([]);
  const [roles, setRoles] = useState<RoleItem[]>([]);
  const [filters, setFilters] = useState<UserSearchParams>({ page: 1, size: 20, sort: "email,asc" });
  const [emailInput, setEmailInput] = useState("");
  const [data, setData] = useState<UserPage | null>(null);
  const [error, setError] = useState<string | null>(null);

  // Dropdowns: once per page visit.
  useEffect(() => {
    userSearchApi.getEmailDomains(token).then(setDomains).catch((e) => setError(e.message));
    userSearchApi.getRoles(token).then(setRoles).catch((e) => setError(e.message));
  }, [token]);

  // Debounce the email text box; a new filter resets to page 1.
  useEffect(() => {
    const t = setTimeout(() => setFilters((f) => ({ ...f, emailName: emailInput, page: 1 })), 300);
    return () => clearTimeout(t);
  }, [emailInput]);

  // Load the table whenever filters / page / sort change.
  useEffect(() => {
    let cancelled = false;
    userSearchApi
      .searchUsers(token, filters)
      .then((page) => !cancelled && setData(page))
      .catch((e: ApiError) => !cancelled && setError(e.status === 403 ? "No permission" : e.message));
    return () => { cancelled = true; };
  }, [token, filters]);

  return (
    <>
      <input placeholder="Email contains…" value={emailInput} onChange={(e) => setEmailInput(e.target.value)} />

      <select
        value={filters.emailDomain ?? ""}
        onChange={(e) => setFilters((f) => ({ ...f, emailDomain: e.target.value, page: 1 }))}
      >
        <option value="">All domains</option>
        {domains.map((d) => <option key={d} value={d}>@{d}</option>)}
      </select>

      <select
        value={filters.roleId ?? ""}
        onChange={(e) =>
          setFilters((f) => ({ ...f, roleId: e.target.value ? Number(e.target.value) : undefined, page: 1 }))
        }
      >
        <option value="">All roles</option>
        {roles.map((r) => <option key={r.id} value={r.id}>{r.roleName} (level {r.level})</option>)}
      </select>

      {error && <p role="alert">{error}</p>}

      <table>{/* render data?.result */}</table>

      {data && (
        <Pagination
          page={data.meta.current}          // already 1-based
          totalPages={data.meta.totalPages}
          onChange={(page) => setFilters((f) => ({ ...f, page }))}
        />
      )}
    </>
  );
}
```

`Pagination` stands for your own component. The example shows domains as `@gmail.com` and sends `gmail.com`; the API accepts both forms.

## Filter behavior the UI should know

| Filter | Behavior | Example |
|---|---|---|
| `emailName` | Matches the **start** of the email, ignoring case and surrounding spaces. | `nguyen` matches `nguyenvana@gmail.com`; `van` does **not** match it. |
| `emailName` special chars | `%` and `_` are matched literally, not as wildcards. | `a_b` matches `a_b@…` but not `abc@…` |
| `emailDomain` | Exact domain, any case; a leading `@` is optional. | `gmail.com` = `@gmail.com` = `GMAIL.COM`; `company.vn` does **not** match `hr@mail.company.vn` |
| `roleId` | Exact role id from `GET /api/v1/roles`. Must be a number. | `roleId=abc` → 400 |
| Several filters | Combined with **AND**. | `emailName=nguyen&emailDomain=gmail.com` |
| Empty value | Ignored, same as not sending it. | `?emailName=` = no filter |
| `page` | **1-based.** `page=1` is the first page. `meta.current` is also 1-based, so it can be passed straight to the paginator. | |
| `size` | Default 20; anything above 100 is capped to 100. | |
| `sort` | `field,asc` or `field,desc`. Useful fields: `email`, `createdAt`, `fullName`. | `sort=createdAt,desc` |

### Visibility rule (explains "missing" users)

- The list only shows users **ranked below the logged-in admin**, so an admin never sees other admins.
- Users **with no role** are never listed.
- The role dropdown (`GET /api/v1/roles`) lists only roles **below** your own rank, so every option is valid. Sending a `roleId` at or above your rank anyway (e.g. `ROLE_ADMIN` while logged in as admin) returns **403** (see the error table). An unknown `roleId` returns an empty list.
- The email-domain dropdown lists domains from **all** users. A domain can therefore return 0 rows if every user on it is hidden by this rule.

## Example responses

### `GET /api/v1/admin/users/email-domains`
```json
{ "statuscode": 200, "message": "get all email domains", "data": ["gmail.com", "miniota.dev", "miniota.local"], "error": null }
```

### `GET /api/v1/admin/users?emailDomain=gmail.com&page=1&size=20&sort=email,asc`
```json
{
  "statuscode": 200,
  "message": "get all user",
  "data": {
    "meta": { "current": 1, "pageSize": 20, "totalPages": 1, "total": 1 },
    "result": [
      {
        "id": 2,
        "email": "utkim113@gmail.com",
        "fullName": "Nguyen Van A",
        "username": "utkim113",
        "phone": "0900000000",
        "roleId": 2,
        "roleName": "ROLE_OWNER",
        "hotelId": 3,
        "createdAt": "2026-11-20T08:00:00Z",
        "updatedAt": "2026-11-20T08:00:00Z",
        "createdBy": "",
        "updatedBy": ""
      }
    ]
  },
  "error": null
}
```

The user row values are illustrative; field names and types are exact.

No match: `"meta": { "current": 1, "pageSize": 20, "totalPages": 0, "total": 0 }, "result": []`. Show an empty state.

## Errors to handle

| HTTP | When | Body | Suggested UI |
|---|---|---|---|
| 400 | A bad query param, e.g. `roleId=abc` | `{"statuscode":400,"message":"Call API failed","data":null,"error":"roleId must be a number"}` | Should not happen if `roleId` comes from the dropdown; show `error` |
| 401 | Token missing, invalid or expired | `{"statuscode":401,"message":"Token incorrect","data":null,"error":"Access Denied"}` | Refresh the token (`POST /api/v1/auth/refresh`, see [AuthController.md](AuthController.md)) and retry once, otherwise go to login |
| 403 | `roleId` is a role at or above your own rank | `{"statuscode":403,"message":"Call API failed","data":null,"error":"You don't have permission to view users of this role"}` | Show `error`; cannot happen if `roleId` comes from `GET /api/v1/roles` |
| 403 | Logged in but no `USER_READ_ALL` | `{"statuscode":403,"message":"Call API failed","data":null,"error":"Access Denied"}` | Hide the page / show "no permission" |

## Quick test with curl

```bash
TOKEN=<access token from POST /api/v1/auth/login>

curl -s http://localhost:8080/api/v1/admin/users/email-domains -H "Authorization: Bearer $TOKEN"
curl -s http://localhost:8080/api/v1/roles                     -H "Authorization: Bearer $TOKEN"
curl -s "http://localhost:8080/api/v1/admin/users?emailName=nguyen&emailDomain=@gmail.com&roleId=4&page=1&size=20&sort=email,asc" \
  -H "Authorization: Bearer $TOKEN"
```

Ready-made requests also exist in Postman: collection **Spring** → `Mini_OTA › Users › Searching`.
