# Feature Implementation Guide

## 1. Context

Describe the feature or change that needs to be implemented.

Example:

- Feature:
- Module:
- Goal:
- Expected behavior:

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

## 5. Feature Requirements

Implement the following:

### Requirement 1

Describe the requirement.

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