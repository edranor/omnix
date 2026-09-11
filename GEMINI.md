# Omnix Agent Guidelines

## Strict Unit Testing Requirement
Whenever you or a delegated subagent fix a data transformation, parsing, or business logic bug, you MUST write or update a corresponding unit test to lock the behavior in place and prevent regressions.

Do not consider a bug fix complete until a test confirms it. UI/Visual bugs (e.g., Compose rendering issues) are exempt from this requirement unless specifically requested.
