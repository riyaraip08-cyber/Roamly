# Roamly: Project Context

Read this first when resuming work.

## What it is
An agentic AI travel planner. Non-commercial portfolio project now; keep the door open to commercial use.

## Current state (2026-12-13)
**Phase 1 approved. Phase 2 (foundation) is built and verified locally.** Pushed to github.com/riyaraip08-cyber/Roamly (public) with CI passing on `main`. Still open: dependency graph and branch protection settings. On 2026-12-14 accounts, trips, destinations, day plans, expenses and a map were added (IMPLEMENTATION_STATUS.md). See IMPLEMENTATION_STATUS.md. Do not start Phase 3 without approval.

## Owner decisions
- LLM spend under $10/month if possible; ask before any paid service or exceeding it.
- Prefer Sonnet, cheaper models for simple tasks, compare by measurement.
- No API keys provided yet.
- 15 initial destinations (REQUIREMENTS.md).
- GitHub repository with CI/CD. `gh` is not installed; git user name and email are not configured.
- Environment variables and `.env`; `.env.example` provided.

## Working rules
- Stop at phase boundaries. Small testable tasks. Explain commands before asking the owner to run them.
- Check the existing machine before installing; do not disturb other projects.
- Never fabricate facts, APIs or results. Label all non-live data.
- No bookings or payments. No secrets in code or frontend.
- Never mark a feature complete without verifying it.
- End each task with: completed, files created, files modified, dependencies, database changes, commands, test results, open issues, next task, decisions needed.

## Documents
REQUIREMENTS, ARCHITECTURE, AGENT_DESIGN, RAG_DESIGN, API_INTEGRATION, DATABASE_DESIGN, API_CONTRACTS, FRONTEND_DESIGN, TECH_STACK, ROADMAP, IMPLEMENTATION_STATUS, ARCHITECTURE_DECISIONS, TESTING_STRATEGY, SECURITY, CHANGELOG (all `.md`).

API_CONTRACTS.md predates the Phase 1 data model and will be revised per phase.

## Machine
See TECH_STACK.md, "Local machine".
