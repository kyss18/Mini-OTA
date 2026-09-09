### Read the existing files related to the feature.

Example:

- `<Entity>Controller`
- `<Entity>Service`
- `<Entity>Repository`
- `<Entity>`
- Related entities / DTOs / security classes

Understand the existing implementation before making changes.
### Follow 
    Convention.md
    Database.md
    Security.md
### Implementation Rules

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

## Constraints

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
