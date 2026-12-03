# Default software development workflow

For requests to build software projects or implement features, use the user-level `speckit-full-cycle` skill by default. Read `C:/Users/AD/.codex/skills/speckit-full-cycle/SKILL.md` and follow its nine stages: constitution -> specify -> clarify -> plan -> checklist -> tasks -> analyze -> implement -> converge.

Continue between stages automatically; ask only for material missing information or permissions actually required. Reuse an established constitution and resume existing feature artifacts. Follow the user's requested scope, including explicit instructions for a shorter workflow. Questions, reviews, documentation-only edits, installation/configuration tasks, and small isolated fixes do not automatically require the full cycle unless the user requests it.

# MediCare delivery and architecture

Read `docs/api/feature-checklist.md` and `docs/architecture/clean-architecture.md` before
implementing an API. Family-member profiles are excluded; patient account/profile management,
medical records, prescriptions and visit history remain in scope.

Use a separate branch for each functional item. Complete its required checks, commit, push and
verify the remote SHA before starting the next function. Do not develop directly on main,
develop or the database branch; integration/merge follows the user's authorized scope.

Apply Clean Architecture and SOLID: pure Java domain/application, inward dependencies, focused
ports and outer Spring/JPA/HTTP/provider adapters. Keep persistence entities and transport DTOs
outside the domain model. Enforce boundaries with meaningful architecture tests.

Before applying a design pattern, tell the user its name, rationale and intended scope. Report
the actual classes and tests after implementation. Do not add patterns without a concrete need
or label a proposal/prototype as completed behavior.
