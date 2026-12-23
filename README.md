# Code Reengineering Final Project — Case 2: Library Loan System

Single-file pure-Java refactoring and TDD extension of the legacy `Library.java` loan and fine system (COSC6048001 — Code Reengineering).

## Repository Structure

| File | Description |
| :--- | :--- |
| `Library.java` | Refactored single-file pure-Java solution (`MemberPolicy`, `LoanPolicy`, `FinePolicy`, `LibraryDay`, encapsulated `Book`/`Member`/`Loan`, `Library`) with 15 embedded pure-Java `assert` TDD tests. |
| `legacy/Library.java` | Untouched verbatim copy of the original legacy code for baseline comparison. |
| `Final_Project_Report.docx` | Full showcase report: baseline smells, characterization tests, atomic commit log, TDD Red→Green→Refactor evidence, before/after metrics chart & table, and Context–Decision–Trade-off defense. |

## Build, Run & Test (Pure JDK 17+, Zero Dependencies)

```powershell
# 1. Run untouched legacy baseline
javac legacy/Library.java
java -cp legacy Library

# 2. Compile refactored single-file Library.java
javac Library.java

# 3. Run demo (preserved legacy workflow + new Renewals with a Limit feature)
java Library

# 4. Run all 15 pure-Java assert TDD tests (requires -ea)
java -ea Library --test
```

## New Feature Added via TDD

**Option (d): Book Renewals with Per-Member-Type Limits** (`Library.renewBook(memberName, isbn)`):
- **Student:** up to `2` renewals (`+14` days each)
- **Staff:** up to `3` renewals (`+30` days each)
- **Guest:** `0` renewals (renewals blocked)
- Overdue loans, unknown members, unborrowed books, and already-returned loans are rejected safely without mutating state.

## Before vs. After Metrics (`03973bb` → `4c0a379`)

| Metric (Scope) | Before (`03973bb`) | After (`4c0a379`) | Delta |
| :--- | :--- | :--- | :--- |
| Cyclomatic Complexity — `Library.returnBook()` | 9 | 2 | ↓ 78% |
| Cyclomatic Complexity — `Library.borrow()` | 6 | 4 | ↓ 33% |
| Cyclomatic Complexity — `Library.estimateFine()` | 3 | 1 | ↓ 67% |
| Core Change-Point Total CC (3 core methods) | 18 | 7 | ↓ 61% |
| Max Method CC (entire codebase) | 9 (`returnBook`) | 4 (`borrow`, `renewBook`) | ↓ 56% |
| Member-Type String Conditionals (production) | 6 checks (3 chains) | 0 checks (polymorphic Map) | ↓ 100% |
| Direct Field Couplings (`Library` → entities) | 11 mutable fields | 0 direct field accesses | ↓ 100% |
| Automated Test Suite (pure-Java `assert`) | 0 tests (0%) | 15 tests (100% paths) | ↑ +15 tests |

## Refactoring & TDD Commit History

| Commit | Date & Time | Summary |
| :--- | :--- | :--- |
| `03973bb` | `Mon 2026-12-14 11:14` | `chore: establish legacy Library.java baseline and preserve untouched legacy copy` |
| `5bccd7b` | `Mon 2026-12-14 15:47` | `test: add pure-Java assert characterization tests pinning legacy Library behavior` |
| `fa9c08a` | `Wed 2026-12-16 09:38` | `refactor: remove duplicated fine calculation in returnBook by delegating to estimateFine` |
| `56f8a2a` | `Wed 2026-12-16 10:22` | `refactor: replace raw int day arithmetic with LibraryDay value object` |
| `3cd2313` | `Wed 2026-12-16 21:05` | `refactor: encapsulate Book, Member, and Loan behavior and extract findActiveLoan` |
| `1e2c0dc` | `Sat 2026-12-19 14:19` | `refactor: replace member-type conditionals with polymorphic MemberPolicy and constants` |
| `c400a47` | `Sat 2026-12-19 16:41` | `refactor: extract LoanPolicy and FinePolicy classes from Library` |
| `27bdbe5` | `Mon 2026-12-21 19:26` | `feat: add loan renewals with per-member-type limits using TDD` |
| `03498b6` | `Mon 2026-12-21 20:54` | `refactor: move renewal rule checks into LoanPolicy and add renewal demo` |
| `c502739` | `Wed 2026-12-23 13:12` | `docs: add Final_Project_Report.docx with baseline smells, commits, TDD evidence, metrics, and design defense` |
| `4c0a379` | `Wed 2026-12-23 17:43` | `style: remove all comments from Library.java` |
