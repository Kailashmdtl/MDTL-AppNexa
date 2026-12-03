# Brain answers
Started: 2026-12-01

## Stage 0 Purpose
Q0.1 Tasks: build a backend service in the standard layout; build frontend features; add DB migrations.
Q0.2 Users: full-stack developers on MDTL AppForge.
Q0.3 Trainers: project owner edits CLAUDE.md / docs; others read.
Q0.4 Cost of wrong answer: medium (R&D), but credentials leaking is high — never written to files.
Q0.5 Tools: VS Code, Maven wrapper, npm/Angular CLI, SQL Server.
Q0.6 Never leaves the company: DB credentials, server IPs beyond docs, any customer data.
Q0.7 Surface: Claude Code in VS Code.
Q0.8 First version: application-service complete + brain + requirements map.

## Stage 1 Source of truth
See CLAUDE.md "Stack" table. Schema = Flyway files (generate, never hand-edit DB).

## Stage 2 Layout
Root: CLAUDE.md, BRAIN-ANSWERS.md, docs/ (requirements, decisions), backend/, frontend/, .claude/skills/.

## Stage 3 Decisions
Written in docs/decisions.md as DEC-<n>.

## Stages 4–12
To be answered as the brain grows (index, skills, tests, releases).
