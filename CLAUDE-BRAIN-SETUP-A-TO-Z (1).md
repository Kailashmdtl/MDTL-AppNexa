# Setting up a Claude brain, A to Z

A "brain" is a repository that holds everything Claude must know and do for your team, so it gives the same answer to every person on every day. This guide takes you from an empty folder to a tested, versioned brain. It asks you questions at every stage. Write each answer in `BRAIN-ANSWERS.md` (template in section 1) before you build the stage. Do not skip a question: an unanswered question is a decision somebody will make by accident later.

The worked examples come from the Empro design-system brain (a Figma library as the source of truth, an MCP server, skills, migration scripts and a test suite). Replace the examples with your own domain. The floor-map dashboard is not part of this guide.

How to read each stage:

- **Goal**: what exists when the stage is done.
- **Ask**: the questions to answer first. Each has an id (Q3.2) so you can refer to it.
- **Build**: the steps.
- **Gate**: a check you must pass before the next stage.

---

## Contents

0. Before you start: decide who and why
1. Stage 1: Single source of truth
2. Stage 2: Repository layout and ownership
3. Stage 3: Rules, decisions and the change log
4. Stage 4: Indexing
5. Stage 5: Chunking
6. Stage 6: Connect (MCP, tools, hooks)
7. Stage 7: Retrieval
8. Stage 8: Skills
9. Stage 9: Scripts and tools
10. Stage 10: Evaluation and testing pipelines
11. Stage 11: Roles, versions and releases
12. Stage 12: Onboarding and daily operation
13. Appendix A: Full question bank (checklist)
14. Appendix B: Templates
15. Appendix C: Common failures and fixes
16. Appendix D: Glossary

---

## 0. Before you start: decide who and why

**Goal:** one paragraph that says what the brain is for, who uses it and how you will know it works.

**Ask**

- Q0.1 What job should Claude do better with this brain? Name the three most common tasks (for example: build a screen, check a screen, migrate an old screen).
- Q0.2 Who are the users? List roles (designer, engineer, analyst, approver).
- Q0.3 Who may change the brain, and who may only use it? (Almost always: a few trainers change it, everyone else reads it.)
- Q0.4 What is the cost of a wrong answer? (A wrong colour is cheap; a wrong tax rule is not.) This sets how strict your tests must be.
- Q0.5 Which tools do people already use (Figma, Jira, a wiki, a code repo, a data warehouse)? The brain connects to these; it does not replace them.
- Q0.6 What must never leave the company? (Secrets, customer data, keys.) This sets what may be written into files and what may be sent to a connector.
- Q0.7 Which Claude surfaces will be used (Claude Code in the terminal, an IDE extension, the web app)? Hooks and local scripts only work where Claude can run commands.
- Q0.8 What is the smallest first version you would be happy with in two weeks?

**Build**

1. Create the repository (`git init`), and a first commit with only `README.md` and `CLAUDE.md`.
2. Put your answers to Q0.1 to Q0.8 at the top of `CLAUDE.md` under the heading "What this repository is".

**Gate:** a colleague who has never seen the project can read `CLAUDE.md` for two minutes and tell you what the brain is for.

---

## 1. Stage 1: Single source of truth

**Goal:** for every kind of fact, exactly one place is allowed to be right. Everything else is generated from it or points to it.

**Ask**

- Q1.1 List every kind of fact the brain will hold (components, colours, rules, screen types, terminology, data definitions, procedures). For each one, name the system where it is created today.
- Q1.2 For each kind of fact, which system is the source of truth? Write it as `fact -> system -> owner`.
- Q1.3 What happens when two sources disagree? Who decides, and where is the decision written?
- Q1.4 Which facts change often (daily, weekly) and which almost never? Often-changing facts should be read from the source, not copied.
- Q1.5 Is there an old system whose knowledge must now be ignored? (Empro archived its old library and never reads it.) Name it and put it in a folder the brain does not index.
- Q1.6 How will you notice that the source changed and the brain is stale? (A drift check, a version number, a date stamp.)
- Q1.7 Can Claude read the source directly (a connector) or only a copy? If only a copy, how is the copy refreshed and by whom?
- Q1.8 Which facts are judgement, not data (for example "this screen type is approved")? Judgement needs an owner and a date.

**Build**

1. Write the table from Q1.2 into `CLAUDE.md` under "Source of truth". Example:

   | Fact | Source of truth | Owner |
   |---|---|---|
   | Components, variants, keys | the Figma library file | design-system trainer |
   | Colours and sizes | the Figma variables | design-system trainer |
   | Rules and decisions | `guardrails/decisions` files | trainers |
   | Migration mappings | `tools/migrate/maps` | batch executor |

2. For each row decide: **read live** (connector), **copy with a date** (extract file), or **generate** (built by a script). Write the choice next to the row.
3. Create `BRAIN-ANSWERS.md` with one heading per stage and paste every answer as you go (template in Appendix B).
4. Write the rule "Never edit a generated file by hand" and mark generated files with a header line "Generated by <script>. Do not edit".

**Gate:** pick any fact from the brain, and answer "where was this created and who may change it" in under a minute.

---

## 2. Stage 2: Repository layout and ownership

**Goal:** a folder structure where a person or Claude can predict where a thing lives, and where two trainers cannot overwrite each other.

**Ask**

- Q2.1 What are the layers of knowledge? (Raw facts, composed rules, procedures, examples.) Each layer gets a folder.
- Q2.2 Which files are written by people and which are generated? Keep them in different folders or name them differently.
- Q2.3 How many people will train the brain at the same time? If more than one, which areas does each one own?
- Q2.4 What identifier scheme will you use for decisions and change-log entries, and how will two people avoid the same number? (Empro gives each trainer a number block.)
- Q2.5 Where do reports of experiments and runs go, and are they committed? (Large screenshots and measurement files should not be committed.)
- Q2.6 Where does feedback from users go, and who reads it?
- Q2.7 What goes in `CLAUDE.md` (always loaded) and what goes in a deeper file (loaded on demand)? Keep `CLAUDE.md` short enough to read in five minutes.
- Q2.8 What files must never be committed? (Keys, tokens, personal data.) Put them in `.gitignore` now.

**Build** (names are examples; keep your own)

```
CLAUDE.md                     always-loaded instructions
README.md                     what this is, how to start
brain-version.json            the version of the brain
brain-trainers.json           who owns which area and number block
CHANGELOG.md                  one line per release
KNOWLEDGE/                    the knowledge (Empro: DESIGN-SYSTEM/)
  components/                 one record per component, plus a library index
  tokens/                     colours, sizes, variable keys
  icons/                      the approved icon list
  guardrails/                 rules, decisions, change log, screen types
mcp/                          the server that serves the knowledge, and the tests
tools/                        scripts (setup, release, migrate, audit)
.claude/skills/               procedures Claude follows
runs/                         reports of what was tried
feedback/                     notes from users
archive/                      old knowledge that is never used
```

1. Create the folders with a one-line `README.md` in each that says what belongs there.
2. Write `brain-trainers.json`: each trainer, the folders they own, the number block for decisions and log entries.
3. Add `.gitattributes` so append-only logs (`CHANGELOG.md`, `merge-queue.md`) keep both sides on a merge, and generated files are never merged by hand.

**Gate:** two people each add a decision on different branches and merge both with no conflict.

---

## 3. Stage 3: Rules, decisions and the change log

**Goal:** every rule traces back to a decision with a number, a date and evidence, and every change to the source is logged with what happens to old things.

**Ask**

- Q3.1 What is a decision in your team (a correction by the owner, an approved pattern, a policy)? Who may make one?
- Q3.2 What must a decision record? Minimum: id, title, context, the decision, the evidence, the status (active, superseded, needs-review).
- Q3.3 How are decisions superseded? (Never delete: a newer one replaces an older one and says so.)
- Q3.4 What is the change log for? In Empro, every library change is logged with the old-to-new mapping so old screens can be migrated.
- Q3.5 For each change, what must be recorded: what changed, ids, effect on existing instances or records, and the mapping from old to new, or the words "none" plus a reason?
- Q3.6 When someone corrects Claude, where does the correction go so it is not lost? (A decision, then the knowledge, then the tests.)
- Q3.7 Which rules can a script check automatically? Those become tests (stage 10). Which need a human? Mark each rule "checkable" or "judgement".
- Q3.8 How do you mark a rule you are not sure of? (A status such as `needs-review`, counted in the tests so it stays visible.)

**Build**

1. Create `decisions.md` (shared history) and one `decisions.d/<trainer>.md` per trainer for new ones.
2. Create `merge-log.json` (history) and `merge-log.d/<trainer>.json`, plus `merge-queue.md`, a human list of "needs publish" lines, one dated line per change.
3. Write a small helper script so adding a decision or log entry is one command (Empro: `node tools/brain.js dec "title" "context" "decision" "evidence"` and `... ml ...`). A helper keeps the format identical every time.
4. Write the rule: "A change is not done until it is documented, mapped and tested." State it in `CLAUDE.md`.
5. Generate a single summary of everything currently true (`current-rules.md`) from the decisions and knowledge. People and Claude read this, not the raw history.

**Gate:** pick a rule from `current-rules.md`, follow the decision id to its evidence, then follow the evidence to the source. Nothing should be a dead end.

---

## 4. Stage 4: Indexing

**Goal:** a compact map of the whole brain that Claude can load cheaply and use to find the right file.

**Ask**

- Q4.1 What are the things a user will look up by name? (Components, colours, screen types, procedures, terms.) Each needs an index entry.
- Q4.2 What fields must an index entry have so Claude can decide without opening the file? (Name, id or key, kind, status, one-line use, one-line "not for", path to the full record.)
- Q4.3 Is every index entry linked to its source id (a key, a node id, a URL)? An entry without a source id cannot be checked.
- Q4.4 How do you represent relations (this component is inside that one, this rule applies to that screen type)? Use links by id, not prose.
- Q4.5 How big may the index be? (Empro's library index is about 90 thousand characters for 150 components. If yours is far bigger, split it.)
- Q4.6 How is the index built, by hand or by a script? It should be a script, so it cannot drift.
- Q4.7 How do you detect an entry that points to nothing, or a file that no entry points to? (A lint step.)
- Q4.8 How does a person who is not an engineer browse the index? (A generated page or graph is optional; the index file itself is the minimum.)

**Build**

1. Define the index entry schema (Appendix B has one).
2. Write `build-index` (Empro: `npm run build-rules`, which writes `library.index.json` and the slices). It reads the knowledge and writes the index and the generated summary.
3. Write a lint step that fails on: missing source id, duplicate id, a link to a missing file, a status value that is not allowed.
4. Add wiki-style links `[[folder/file]]` between related files, and a graph builder if you want a map.
5. Run the index build in the same command as the tests so the index is never stale.

**Gate:** delete one entry's source id on purpose; the lint step must fail and say which entry.

---

## 5. Stage 5: Chunking

**Goal:** pieces of knowledge small enough to load into Claude's context, large enough to be understood alone.

**Ask**

- Q5.1 What are the natural units of your knowledge? (A component, a screen type, a procedure, a policy section.) Chunk on these, not on character counts.
- Q5.2 For each unit, what does a user need in the same breath? (A screen type needs its rules, its components and its checks together.) Those go in one chunk.
- Q5.3 What is the context budget? Decide a target size for a chunk (Empro's per-screen-type slices are 50 to 90 thousand characters, against 215 thousand for the full files).
- Q5.4 Which facts appear in many chunks? Keep them in one file and include them by reference at build time, so the copies cannot disagree.
- Q5.5 How do you prove a chunk lost nothing? (A "lossless" test: every fact in the full file is present in some chunk.)
- Q5.6 How do you tell Claude which chunk to load for a given task? (A name that matches the task, plus an index that lists chunk contents.)
- Q5.7 What is the order of facts inside a chunk? Put the rule before the evidence, and the most-used facts first.
- Q5.8 How often do chunks get rebuilt, and is the rebuild part of the test command?

**Build**

1. List your chunk types (Empro: one slice per screen type).
2. Write `build-slices`: for each chunk type, collect the rules, components and examples that apply, and write one file under `generated/slices/`.
3. Write the lossless test (stage 10): for every record in the source, assert it appears in at least one chunk.
4. Write down the size of each chunk in the test output so growth is visible.

**Gate:** ask Claude to do a task with only one chunk loaded. It should finish without asking for a second file. If it asks, the chunk is missing a fact.

---

## 6. Stage 6: Connect (MCP, tools, hooks)

**Goal:** Claude can reach the knowledge and the outside systems through tools, and the setup is automatic on every new machine.

**Ask**

- Q6.1 Which outside systems does Claude need to read, and which may it write to? (Figma, a ticket system, a database.) For each, read-only or read-write?
- Q6.2 Which connectors already exist as official MCP servers? Prefer those over writing your own.
- Q6.3 What tools does your own brain server expose? List each as a verb and a noun (find a component, plan a screen, check a screen, read a document, list rules). Keep the list small and the names obvious.
- Q6.4 What does each tool return, and how big can the answer be? Cap the size; return a summary first and details on request.
- Q6.5 How do people authenticate to each system, and where are credentials stored? (Never in the repository.) What happens in a non-interactive session?
- Q6.6 What must run on every new machine (install packages, start the local bridge, a self-check)? Put it in one setup script.
- Q6.7 What should run at the start of every session? (A hook that runs the setup quietly and prints the role and version.)
- Q6.8 What does Claude do when a connection fails? Write the fallback in `CLAUDE.md` ("if the bridge is down, run the doctor command and tell the person").
- Q6.9 What can a tool never do, even if asked? (Delete the source, print a key.) Enforce it in the tool, not in a prompt.

**Build**

1. Create the MCP server (`mcp/src/server.js`) that exposes your tools. Register it in `.mcp.json`:

   ```json
   {
     "mcpServers": {
       "brain": { "command": "node", "args": ["mcp/src/server.js"], "env": { "VAULT_DIR": "KNOWLEDGE" } }
     }
   }
   ```

2. For an outside system that needs a local helper (Empro uses a small local bridge into Figma), write a `doctor` command that checks each link in the chain and says what to fix.
3. Write `tools/setup.js`: check the runtime version, install packages, run a quick self-check, print the result in plain words.
4. Add a session-start hook in `.claude/settings.json` that runs `setup.js --quiet`.
5. Write the access rules in `CLAUDE.md`: what Claude may read, write and never do.

**Gate:** on a fresh clone, run the setup script and the doctor command. Both must end with "ready" and no manual steps other than signing in.

---

## 7. Stage 7: Retrieval

**Goal:** for any task, Claude finds the right facts, in the right order, with the smallest amount of text.

**Ask**

- Q7.1 For each of your three main tasks (Q0.1), which facts does Claude need, in what order? Draw it as a short list: first the rule, then the component, then the check.
- Q7.2 Where does retrieval start: an index lookup by name, a search, or a plan tool that returns the list of needed files?
- Q7.3 What is the lookup key for each kind of fact? (A name, an id, a path.) Prefer exact ids to fuzzy search for things that must be exact.
- Q7.4 Where is fuzzy search acceptable (finding a procedure by topic) and where is it dangerous (finding a tax rate)?
- Q7.5 What does Claude do when nothing matches? It must say so and stop, not invent. Write that rule.
- Q7.6 What does Claude do when two matches disagree? (Prefer the newer decision, or ask the owner.)
- Q7.7 How does Claude show where an answer came from? (A decision id, a file path, a node id.) An answer without a source cannot be trusted.
- Q7.8 How do you stop retrieval pulling in stale or archived material? (Exclude the archive folder from the index.)
- Q7.9 How do you measure retrieval quality? (Stage 10: a set of questions with the expected file or id.)

**Build**

1. Write a "plan" tool: given a task description, return the ordered list of facts and files to load, with reasons.
2. Write lookup tools by exact id and by name (`find_component`, `get_document`).
3. Write the "no match" behaviour into the tool output: `{"found": false, "suggestions": [...]}`.
4. In `CLAUDE.md`, write the retrieval order for each main task as a numbered list. Claude follows it every time.
5. Make every tool answer include the source id of each fact.

**Gate:** give Claude ten real tasks. For each, the first tool call should return the facts a human expert would pick. Count the misses; the target is zero for exact-id lookups.

---

## 8. Stage 8: Skills

**Goal:** the procedures people repeat are written once as skills, so Claude follows the same steps every time.

**Ask**

- Q8.1 Which tasks do people repeat more than once a week? Each is a skill candidate.
- Q8.2 For each skill: what triggers it (the words a person says), what it needs as input, and what it hands over?
- Q8.3 What are the steps, in order? Which step needs a human to approve before the next one? (Write "stop and ask" steps explicitly.)
- Q8.4 What does the skill read (which chunk, which tool) and what may it write? A skill that only reviews must not write.
- Q8.5 Which skill may change the brain? Almost none; training steps belong to the trainer role. Mark them.
- Q8.6 How does the skill check its own result? (A scripted check, then a visual or human review.)
- Q8.7 What should the skill report at the end, in how many lines?
- Q8.8 How do you test a skill? (Run it on three known inputs and compare to the known good output.)
- Q8.9 Which skills call other skills, and in what order? Draw the chain (for example: constraints, specs, build, review, final review).
- Q8.10 Where do people find the list of skills and when to use which? (A small "info" skill that lists them all.)

**Build**

1. One folder per skill: `.claude/skills/<name>/SKILL.md`. Template in Appendix B.
2. Write the trigger sentence precisely in the front matter `description`. Claude picks skills by this text, so name the words people use.
3. Put hard rules in a "Never" section at the end of each skill.
4. Reference scripts by path (stage 9) rather than pasting long code into the skill.
5. Add an "info" skill that lists every skill, its best use and what it needs.
6. In `CLAUDE.md`, add one line per task: "Any request to <task> runs the `<skill>` skill first."

**Gate:** say the trigger sentence for each skill to Claude in a new session. The right skill must start every time, with no other skill competing.

---

## 9. Stage 9: Scripts and tools

**Goal:** everything that must be exact is done by a script, not by Claude's judgement.

**Ask**

- Q9.1 Which steps must give the same answer every time? (Counting, diffing, key lookups, format checks, version bumps.) Those are scripts.
- Q9.2 Which steps are repeated across many items (migrating many screens, checking many files)? Those are batch scripts with a report.
- Q9.3 What does each script take as input and write as output? Name the files. Output goes to a reports folder, not over the source.
- Q9.4 What must each script refuse to do? (Run on the original, write outside its target, run without the right role.)
- Q9.5 How does a script report failure? (A non-zero exit code and a plain sentence saying what to fix.)
- Q9.6 How is each script tested? (Stage 10.)
- Q9.7 How do you keep scripts independent of names that change? (Use ids and structure, not layer names.)
- Q9.8 Which scripts need a local helper or a running service? Put their start check in the doctor command.
- Q9.9 Which scripts write to the brain itself? Gate them behind the trainer role and a key.

**Build**

1. `tools/setup.js`: set up a machine.
2. `tools/<brain>.js`: the helper for trainers (add a decision, add a log entry, show who I am, sync, submit).
3. `tools/release.js`: bump the version, write the changelog, rebuild, test, print the publish commands.
4. `tools/<work>/`: the batch tools (Empro: `tools/migrate/` moves a screen onto the library and checks its own result; `tools/figma-audit.js` checks a built screen against the rules).
5. For every batch script, always write a **check** that compares the input and the result: all texts as a multiset, counts of each kind of item, and a list of what could not be mapped. A run that cannot map something must fail, not skip.
6. Write each script's usage in its own `README.md`.

**Gate:** run each script on a known input twice. The output must be identical, and the report must say what changed.

---

## 10. Stage 10: Evaluation and testing pipelines

**Goal:** you can change the brain without fear, because a test tells you at once what broke.

**Ask**

- Q10.1 What does "correct" mean for each of your main tasks? Write one sentence each, in terms a test can check.
- Q10.2 Which errors are unacceptable (a wrong value, a missing item) and which are tolerable (wording)? Set a pass line for each.
- Q10.3 What are your known good examples? Collect at least a few real inputs with the output an expert approved. These are your golden fixtures.
- Q10.4 What are your known bad examples? Collect inputs that must fail, and what they must fail with.
- Q10.5 Which facts can be checked against the source automatically? (Every component key exists, every id resolves.)
- Q10.6 Which tests must run on every change, which nightly, and which only before a release?
- Q10.7 How do you test retrieval (stage 7), chunking (stage 5), skills (stage 8) and scripts (stage 9) separately, and then together?
- Q10.8 How do you test with real data? (A run on a handful of real files, with a human review of the first one.)
- Q10.9 Who looks at a failed test, and where does the failure show up so it is not ignored? (CI, a pre-commit hook, a report file.)
- Q10.10 How do you stop the tests rotting? (A test count in the output, and a rule that a new rule needs a new test.)

**Build: the test pyramid for a brain**

| Layer | What it proves | Example in Empro | Runs |
|---|---|---|---|
| 1. Lint | files are well formed, ids resolve, statuses are allowed | `lint-cli` (components, primitives, issues) | every change |
| 2. Golden | known good inputs give the approved output; known bad inputs fail | `golden` (fixtures, waivers, rule coverage) | every change |
| 3. Consistency | the brain does not contradict itself (one rhythm, one shell, decisions well formed, generated summary current) | `consistency` | every change |
| 4. Mapping | every change-log entry says how old things reach the new | `mapping` | every change |
| 5. Design/record | measured records match their specs | `design` | every change |
| 6. Plan/retrieval | the plan tool returns the right facts for set tasks | `plan` | every change |
| 7. Slices | chunks are complete and within size | `slices` (lossless, sizes) | every change |
| 8. Regression diff | a change only touches what it should | `frame-diff` | every change |
| 9. Smoke | the server starts and every tool answers, with size limits | `smoke` | every change |
| 10. Real-file runs | scripts on real files, with the no-miss check | migration runs and reports | before release, per batch |
| 11. Human review | the first output of any new rule or screen type | owner approval | each new rule |

**Steps**

1. Create `mcp/test/` with one file per layer. Make `npm test` run them in order and stop at the first failure.
2. Start with layers 1, 2 and 9. They take a day and catch most mistakes.
3. Turn every correction from a user into a test: "this was wrong once, never again".
4. For retrieval, write a table of 30 questions: the question, the expected file or id, and the minimum rank. Run it as a test and print the hit rate.
5. For chunks, test that every source record is in a chunk, and fail if a chunk grows past its size limit.
6. For skills, store three input and output pairs per skill and compare.
7. For scripts, keep a sample input and an expected report in the repository.
8. Add a pre-commit hook that runs the fast layers and blocks a bad commit. Keep real protection in the remote (protected main branch, merge requests).
9. Write the pass lines (Q10.2) at the top of the test file so nobody argues later.

**Metrics to print on every run:** number of records, number of decisions and how many are `needs-review`, number of tests passed, chunk sizes, retrieval hit rate, number of unmapped items in the last migration.

**Gate:** make a deliberate mistake (rename a key, delete a rule, break a link). At least one test must fail and name the cause. If nothing fails, add a test.

---

## 11. Stage 11: Roles, versions and releases

**Goal:** users get a stable brain, trainers get a safe place to change it.

**Ask**

- Q11.1 What roles exist? (User read-only, trainer who changes the brain, executor who runs batch tools, release owner.) What may each do?
- Q11.2 How is a role proven? (A local setting plus a key that never enters the repository.) What happens when the key is missing?
- Q11.3 Where do trainers work? (Each on their own branch, never on the main branch.) What names do branches use?
- Q11.4 Who merges, and what must be green first?
- Q11.5 How are versions numbered, and what is a patch, a minor and a major change for your brain?
- Q11.6 Are old versions kept frozen so a team can stay on one? (Empro keeps a frozen branch per version.)
- Q11.7 How do users get an update? (`git pull`, then the session-start hook rebuilds.)
- Q11.8 How do you roll back a bad release?
- Q11.9 What does a release record? (Version, date, notes, what changed, which tests passed.)

**Build**

1. Write `brain-version.json` and `CHANGELOG.md`.
2. Add the role setting (`node tools/brain.js role user|design|exec`) and the unlock step for trainers. Claude never asks for, reads or prints the key.
3. Protect the main branch in the remote and require a merge request.
4. Write `tools/release.js`: bump, changelog, rebuild, test, print the publish commands, then freeze the version on its own branch.
5. Put the rules for users, trainers and the master computer in `CLAUDE.md`.

**Gate:** as a user, try to change a rule and run a training command. Both must be refused with a clear message.

---

## 12. Stage 12: Onboarding and daily operation

**Goal:** a new person is productive in an hour, and the brain keeps improving without breaking.

**Ask**

- Q12.1 What is the shortest path for a new user: clone, setup, first task? Write it as five steps.
- Q12.2 What is the shortest path for a new trainer: role, key, branch, first change, first merge request?
- Q12.3 How do users tell trainers what is missing? (A feedback command that writes a note, not a change.)
- Q12.4 How often do trainers meet or review feedback, and who turns feedback into rules?
- Q12.5 What do you check each week? (Open `needs-review` rules, unmapped items, tests count, stale generated files.)
- Q12.6 What is retired when, and how? (Move to the archive; never delete history.)
- Q12.7 How do you know the brain is helping? (Fewer corrections per task, faster tasks, fewer defects found in review.)

**Build**

1. `README.md` with the five-step user path and the trainer path.
2. A feedback skill that writes `feedback/<name>.md` and pushes it on a separate branch.
3. A weekly checklist file in `docs/`.
4. A short onboarding session: run one real task together, using the skill and the review step.

**Gate:** a new person completes the five steps alone and finishes one real task with no help from you.

---

## 13. Appendix A: Full question bank (checklist)

Print this list. Tick each question when it has an answer in `BRAIN-ANSWERS.md`.

| Stage | Questions | Answered |
|---|---|---|
| 0 Purpose | Q0.1 to Q0.8 | [ ] |
| 1 Single source of truth | Q1.1 to Q1.8 | [ ] |
| 2 Layout and ownership | Q2.1 to Q2.8 | [ ] |
| 3 Rules and change log | Q3.1 to Q3.8 | [ ] |
| 4 Indexing | Q4.1 to Q4.8 | [ ] |
| 5 Chunking | Q5.1 to Q5.8 | [ ] |
| 6 Connect | Q6.1 to Q6.9 | [ ] |
| 7 Retrieval | Q7.1 to Q7.9 | [ ] |
| 8 Skills | Q8.1 to Q8.10 | [ ] |
| 9 Scripts | Q9.1 to Q9.9 | [ ] |
| 10 Evaluation | Q10.1 to Q10.10 | [ ] |
| 11 Roles and releases | Q11.1 to Q11.9 | [ ] |
| 12 Onboarding | Q12.1 to Q12.7 | [ ] |

Questions to ask again after the first month:

- Which answer in `BRAIN-ANSWERS.md` turned out to be wrong?
- Which fact did Claude get wrong twice? Is there a test for it now?
- Which skill is never used? Which task has no skill?
- Which chunk is too big, and which is missing a fact?
- Which rule is still `needs-review` after thirty days?

---

## 14. Appendix B: Templates

### B.1 `BRAIN-ANSWERS.md`

```markdown
# Brain answers
Owner: <name>   Started: <date>

## Stage 0 Purpose
Q0.1 ...
Answer: ...
Decided by: <name>, <date>

## Stage 1 Single source of truth
...
```

### B.2 `CLAUDE.md` skeleton

```markdown
# <Brain name>

## What this repository is
<one paragraph from stage 0>

## Source of truth
<table from stage 1>

## Roles
<who may change the brain, and how a role is set>

## Retrieval order
1. <first step for task A>
2. ...

## Skills
- Any request to <task> runs the `<skill>` skill first.

## Rules that never change
- Never edit a generated file.
- A change is not done until it is documented, mapped and tested.
- Never ask for, print or read a key.
```

### B.3 Index entry

```json
{
  "name": "Status chip",
  "id": "2027:122852",
  "key": "70d19c5a4589d67061aa9cab26a8feb5cb1c5902",
  "kind": "set",
  "status": "available",
  "use": "one line: when to use it",
  "not": "one line: when not to",
  "axes": { "Status": ["Active", "Inactive"] },
  "design": "components/status-chip.design",
  "decision": "DEC-200"
}
```

### B.4 Decision entry

```markdown
## DEC-200 Title in plain words
Status: active
Context: why this came up.
Decision: what is now true.
Evidence: where it was seen, measured or approved, with ids.
Supersedes: DEC-xxx (if any)
```

### B.5 Change-log entry

```json
{
  "id": "ML-200",
  "components": ["Status chip"],
  "change": "what changed, with ids, dated",
  "mapping": { "old": "new" },
  "mappingNote": "or: none: reason",
  "usage": { "where it is used": "how many" },
  "uiImpact": "what a user will see",
  "layoutNote": "sizes and spacing that moved",
  "decision": "DEC-200",
  "status": "queued"
}
```

### B.6 `SKILL.md`

```markdown
---
name: <skill-name>
description: <the sentence people will say, and what it does>
---

# <Skill title>

Inputs: ...
Reads: ...
Writes: ...

## Steps
1. ...
2. Stop and ask the owner before ...

## Check
Run <script>. The result must be ...

## Report
One status line, the deviations, at most one question.

## Never
- Change the original.
- Skip a failed check.
```

### B.7 Test file skeleton (Node)

```js
// test/golden.mjs: known good inputs pass, known bad inputs fail
import assert from 'node:assert/strict';
import { runPipeline } from '../src/validate.js';

for (const fx of fixtures) {
  const r = runPipeline(fx.input, vault);
  assert.deepEqual(r.violations.map(v => v.rule), fx.expectedRules, fx.name);
}
console.log(`golden ok: ${fixtures.length} fixtures`);
```

### B.8 Retrieval question table

| # | Question | Expected id or file | Min rank | Result |
|---|---|---|---|---|
| 1 | Which component shows a record status? | Status chip | 1 | |
| 2 | What is the height of a radio button? | Radio | 1 | |
| ... | | | | |

### B.9 Weekly checklist

```markdown
- [ ] Tests green on main
- [ ] Open needs-review rules: <n> (was <n>)
- [ ] Unmapped items from the last runs: <n>
- [ ] Feedback notes read and answered: <n>
- [ ] Generated files current (rebuild shows no diff)
- [ ] Next release planned: <date>
```

---

## 15. Appendix C: Common failures and fixes

| Symptom | Likely cause | Fix |
|---|---|---|
| Claude gives different answers to the same question | the fact lives in two places | find both, keep one, make the other generated (stage 1) |
| Claude invents a component or value | retrieval returned nothing and no rule says stop | add the "no match, stop" rule and a golden test (stage 7) |
| Answers cite old material | the archive is indexed | exclude it from the index (stage 4) |
| Claude asks for a second file mid-task | the chunk lacks a fact | add the fact to the chunk and a lossless test (stage 5) |
| A skill starts for the wrong request | trigger text is vague | rewrite `description` with the exact words (stage 8) |
| A script skips something silently | no check compares input and result | add the no-miss check and fail on any gap (stage 9) |
| Tests pass but a bug still got through | the bug has no test | write the failing test first, then fix (stage 10) |
| Two trainers conflict | no ownership or number blocks | add `brain-trainers.json` and separate files (stage 2) |
| The setup works only on one machine | undocumented step | move it into `setup.js` and the doctor command (stage 6) |
| A change was made, nothing was logged | no rule that a change is not done until logged | add it to `CLAUDE.md` and a mapping test (stage 3) |
| The tool cannot connect in a non-interactive session | it needs a sign-in prompt | sign in once in a normal terminal, or use a token file (stage 6) |

---

## 16. Appendix D: Glossary

- **Brain**: the repository of knowledge, rules, tools and skills that Claude uses.
- **Single source of truth**: the one place where a fact is created and may be changed.
- **Generated file**: written by a script from the source; never edited by hand.
- **Index**: a compact list of everything in the brain, with ids and one-line use.
- **Chunk (slice)**: a piece of knowledge sized to fit in Claude's working context.
- **MCP**: the protocol that lets Claude call tools and read resources from a server.
- **Retrieval**: choosing which facts to load for a task.
- **Skill**: a written procedure Claude follows for a repeated task.
- **Golden fixture**: an input with an output an expert approved; used as a test.
- **Lossless test**: proves nothing from the source is missing from the chunks.
- **Decision**: a numbered, dated rule with context and evidence.
- **Change log**: a record of every change to the source and what happens to old things.
- **Role**: what a person may do (use, train, run batches, release).
- **Release**: a numbered, tested, frozen version of the brain.

---

### Order of work in one page

1. Answer stage 0, and write `CLAUDE.md` (day 1).
2. Name the source of truth for every fact (day 1 to 2).
3. Create the folders, owners and number blocks (day 2).
4. Add the decision and log files with their helper script (day 3).
5. Build the index and its lint (day 4).
6. Cut the knowledge into chunks and prove none is lost (day 5).
7. Write the server, the setup script and the hook (week 2).
8. Write the retrieval order and the plan tool (week 2).
9. Write the first three skills (week 3).
10. Write the batch scripts with their no-miss checks (week 3 to 4).
11. Build the test pyramid, starting with lint, golden and smoke (week 1 onward, grown every week).
12. Add roles, versions and the first release (week 4).
13. Onboard the first user, collect feedback, repeat.
