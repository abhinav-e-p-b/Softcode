# Analyzer

Static-analysis engine for SoftCode.

**Status:** not started yet.

This folder will hold the rule definitions and checks that run against a target
Java Spring Boot project, for example:

- layering rules (controller → service → repository)
- dependency rules (no direct database access from controllers)
- package-structure and naming conventions

Findings are produced in a machine-readable format so `backend/` can serve them
through the REST API and `frontend/` can display them.
