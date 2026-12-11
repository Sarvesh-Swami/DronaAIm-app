# DronaAIm mobile app: project instructions

This file is for whoever works on this project next, whether a person or an AI agent. Read it before changing anything.

## What this is

This is the mobile version of the DronaAIm Insurer / Fleet Manager web portal.

| Folder | What it holds |
|---|---|
| `dronaaim UI/` | The approved HTML prototype (`index.html`) for every screen. It is the design source of truth, and has its own git repo. |
| `dronaaim-android/` | The native Android app: Kotlin and Jetpack Compose. |
| `dronaaim-api.postman_collection.json` | The API reference. Some of it is wrong; see "API quirks" below. |

**Scope so far:** the **Super Insurer dashboard** only. Every API it uses is a Super Insurer API. The other tabs (Fleets, FNOL, Trips, More) are placeholders.

## Android app

- **Stack:**
  - Kotlin 2.0, Compose (BOM 2024.12), Material 3
  - Hilt
  - Retrofit, OkHttp and kotlinx.serialization
  - DataStore
  - Coil
  - Amplify Android for Cognito sign-in
  - minSdk 26, target 35, JDK 17
- **Build flavours:**

  | Flavour | API | Cognito pool / app client |
  |---|---|---|
  | `forge` (dev) | `https://forge.dronaaim.ai/api/` | `us-east-1_CSdkTUavv` / `rc86ui8m6b9bardhusoq79b1c` |
  | `prod` | `https://kinetic-api.dronaaim.ai/` | `us-east-1_NcFLJ3cqn` / `4ave46phaara9nve4hpp4upvg9` |

  The `prod` flavour is untested. The prod paths are assumed to have no `/api` prefix, as on the web.
- **Build:** open `dronaaim-android/` in Android Studio, choose the `forgeDebug` variant and run. The Gradle wrapper is 8.9 (checksum pinned).
- **Unit tests:** `./gradlew testForgeDebugUnitTest`. They use synthetic data only.
- **Package layout** (`app/src/main/java/ai/dronaaim/mobile/`):

  | Package | Holds |
  |---|---|
  | `core/` | Time zones, date range, formatting |
  | `data/api/` | DTOs, the Retrofit interface, token interceptor |
  | `data/auth/` | Amplify wrapper |
  | `data/session/` | Chosen insurer and time zone |
  | `data/` | Repositories |
  | `domain/` | Models, mappers, risk rule, event-type labels |
  | `ui/` | Screens, by feature |

## Product decisions (11 Dec 2026)

Don't change these without asking.

- **Login:** a real Cognito login using SRP, the same flow as the web. It handles the "new password required" step. Password reset sends the user to the web portal for now; the web's reset uses a backend endpoint with a maths captcha.
- **Insurer:**
  - After every login the user picks an insurer from their `insurerSuperUser` roles.
  - The picker is skipped when there is only one.
  - Users with no Super Insurer role get a "this app is for Super Insurer accounts" message.
- **Dashboard content:**
  - Show the four KPI cards only. **No "Avg safety score" KPI** on mobile.
  - **No "Recent FNOL Alerts" card.** The alert carousel at the top shows the **4 newest pending FNOL alerts, ignoring the date range**.
  - **The Safety Score average tiles show `NA`.** Their formula isn't confirmed. A plain average of the trend rows matches the web closely but not exactly.
  - Risk badges (LOW/MEDIUM/HIGH) are worked out from events per mile: **< 0.05 LOW, ≤ 0.15 MEDIUM, > 0.15 HIGH**.
- **Portfolio list:**
  - **No garage address or city column** (the web has none).
  - **No colour on Total devices.** Devices to provision is red when greater than 0.
  - Risk filtering is done on the server with `riskClass`, in the ⋮ "Sort, filter & view" sheet. There are no risk chips.
- **Date range:** set from the range buttons on the Portfolio and Safety Score cards, as in the prototype. The default is the last 31 days, ending today.
- **Time zone:**
  - Starts from the phone's zone, mapped to an API zone; UTC if there is no match.
  - The user can change it from the header chip.
  - The choice is saved.
- **Missing values** show as `NA`, as on the web. For example, an alert's vehicle is often "NA".

## API quirks

The live forge API differs from the Postman docs. All of these are verified against live responses.

- `insurer-stats` and `safety-score-trend` **require** `"timezone"`, one of `utc, ist, et, ct, mt, az, pt, ak, hi`. The docs don't mention it. `event-breakdown` doesn't take it.
- `fromDate` / `toDate` are epoch milliseconds. Trend rows come back with `date` as `"YYYY-MM-DD"`, not epoch ms, and include an extra `trip_count`.
- Counts and scores arrive as **strings or numbers**, depending on the field and the endpoint. The DTOs read them as `JsonPrimitive` and convert them in the mappers.
- `fleetList`:
  - `response.pageSize` is the **number of pages**.
  - An empty result or a page past the end returns **404 `No data found`**.
  - There is no risk field (the app computes it) and no city field (only `garage_address`).
- `decision-pending`:
  - The list is in `data`. An empty result is `{ "totalRecords": 0, "events": [] }`.
  - `eventType` is raw (for example `SmartShock`); `EventTypes` maps it to labels the way the web does.
  - Media URLs are relative to `https://sv.smartwitness.co`.
- `users/userinfo/{cognitoSub}` gives the name, photo (`signedUrl`) and `orgRoleAndScoreMapping`, which is where the insurer codes come from.
- **Testing from Git Bash on Windows:** set `MSYS_NO_PATHCONV=1`. Without it, arguments like `/dashboard/...` get rewritten into Windows paths, and nginx serves the web app's HTML instead of JSON.

## Rules

- Never commit tokens, passwords or API responses that contain customer data. Use synthetic data in tests.
- Keep scratch files and local artifact copies in `.ai-workspace/`, which is git-ignored.
- Commits carry no AI attribution.
- Only the top-level `README.md` may use that name. Give other docs a descriptive name.
