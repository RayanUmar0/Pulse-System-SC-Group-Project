# Gap map

What was missing or weak in the old code (now in `legacy/src-before-restructure`) and what was done.

| Gap in old code | Now |
|---|---|
| All screens in one package; no per-member folders | `pulse/huzaifa`, `pulse/mujeeb`, `pulse/rayan`, each with `view/ controller/ model/`, plus `pulse/common` |
| Specialty, test category and city were fixed lists or free text | Loaded from the database; new values typed by a doctor/admin are saved and appear in every dropdown (`LookupComboBox` + `LookupItem.findOrCreate`) |
| Validation spread across screens, some fields unchecked | One `Validator` class, called from every controller; red message under the exact field |
| Empty tables showed blank boxes | `DataTable` always shows a message (e.g. "No doctor matches these filters…") |
| Database errors showed raw SQL text | `DbErrors` gives friendly messages and logs the details to `logs/pulse.log` |
| Window froze during database calls | `UiTask` runs them in the background |
| Double booking possible if two patients clicked together | `SELECT … FOR UPDATE` inside a transaction |
| No admin control of laboratories or lookup lists | Laboratories and Dropdown Lists screens |
| Home screen had no information | Live counts per role and quick buttons |
| Deactivated user stayed signed in | Session refreshed on every screen change |
| Schema changes required re-running `schema.sql` | `migrate.sh` applies numbered migrations once, never drops data |
| Only validator unit tests | Also `db-check.sh` and `e2e-check.sh` (90 end-to-end checks of every use case) |

## Still open (honest list)

- Payment is a demo; no real EasyPaisa or JazzCash connection.
- Online consultation itself (video call) is outside the app; the app records its outcome.
- One specialty per doctor (see `CONFLICTS_AND_DECISIONS.md` #2).
