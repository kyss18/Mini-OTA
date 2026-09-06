# Feature Implementation Guide
--USER_UPDATE_ALL
## 1. Context

This context is to build Updating All Users
- Feature:
 - Update All Users
 - with permission USER_UPDATE_ALL using @preauthorize
 - field allows:
 - 1.Email
 - 2.Password
 - 3.Phone
 - 4.Full Name
- Module:User
- Goal:
- This role is allowed to update all users except itself or this role with the level role higher
- Response status by ResponseEntity and User.class (unofficial)
- Example:
- This role is level 3 so cannot update this role or level less than or equal this role (higher level)
- Expected behavior:
    If user don have this permission or higher rank throw 403
    
Logic Steps: controller url is available this class 
Using @PutMapping("/admin/users/{userId}") that i already have in UserController
skip the checking authorize before go into controller because this processes is already done in the filter
1.check user is exist
if not throw 404
take userCaller id by jwt
and then querry to get information of this usercaller
2.check user is this user or higher rank
throw 403(if user have want to update have higher rank than this user)
3.update user
4.return user updated
this logic write in service 
return controller

- 
---

## 2. Files to Read First

Before implementing, read the relevant project documentation and existing code.

### Architecture Documentation

- `docs/architecture/Database.md`
- `docs/architecture/Security.md`
- `docs/architecture/Conventions.md`

### Related Code

Read the existing files related to the feature.

Example:

- `<Entity>Controller`
- `<Entity>Service`
- `<Entity>Repository`
- `<Entity>`
- Related entities / DTOs / security classes

Understand the existing implementation before making changes.

---

## 3. Implementation Rules

Follow the existing project architecture, patterns, naming conventions, and coding style.

Reuse existing:

- services
- repositories
- entities
- DTO patterns
- exception handling
- validation
- security / RBAC mechanisms
- utility classes

Do not introduce a new architectural pattern unless it is required.

---

## 4. Constraints

Do **not**:

- modify unrelated modules
- refactor unrelated existing code
- create a new authorization system
- replace the existing RBAC system
- use legacy or deprecated implementations when a newer project mechanism already exists
- change existing API paths unless required
- introduce unnecessary dependencies
- duplicate logic that already exists in the project

Keep changes focused on the requested feature.

---


## 5. API Requirements

require Bearer {token}

### Endpoint

`/admin/users/{userId}`

### Request

UserUpdateAllDTO{
- String email;
- String password;
- String phone;
- String fullName;
  }
- ## 6.Test
 Write intergration test for this feature