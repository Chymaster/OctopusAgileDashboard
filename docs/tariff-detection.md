# Tariff Detection & Tariff-Aware Costs

The app prices usage with the tariff that was **actually in force at each
half-hour slot**, not with one globally configured product. A user who moved
from Agile to Cosy two months ago sees Agile rates for the older part of a
6-month range and Cosy rates for the recent part, on the Dashboard, the standing
charge and the Tariff Comparison baseline.

## Where the tariff history comes from

`GET /v1/accounts/{account_number}/` returns, per electricity meter point, an
`agreements` array of `{ tariff_code, valid_from, valid_to }` (`valid_to` is null
for the agreement in force now). Note that `GET /electricity-meter-points/{mpan}/`
does **not** include agreements — it is kept only as a fallback.

`TariffScheduleRepository` (`data/repository/TariffScheduleRepository.kt`) owns
detection:

- The account number is read from prefs. If it was never saved (credentials
  entered before detection existed) the viewer's accounts are discovered with
  `{ viewer { accounts { number } } }`, and each account is probed for the meter
  point matching the configured MPAN.
- Only the **import** meter point (`is_export == false`) is used, matched on the
  last 13 digits of the MPAN.
- The result is persisted as JSON in DataStore (`tariff_schedule_json`) together
  with the MPAN/account it was detected for, so it survives restarts and works
  offline. A schedule whose identity no longer matches the saved credentials is
  discarded.
- Re-detection happens when the cached copy is older than 12 h, when the current
  agreement's `valid_to` has passed (a switch happened), or when Settings runs
  "Detect again". Failures are throttled to one attempt every two minutes.

## The effective schedule

`TariffScheduleRepository.state` is a **derived** flow:

```
combine(persistedDetection, autoDetectTariff, isDemoMode, tariffConfig, mpan)
```

| Situation | Source | Agreements |
|---|---|---|
| Detected from the account | `AUTO` | The full history |
| "Detect my tariff automatically" off | `MANUAL_OVERRIDE` | One open-ended agreement from the Settings product code |
| No credentials | `DEMO` | One open-ended agreement (synthetic prices) |
| Detection unavailable | `FALLBACK` | One open-ended agreement + an error shown in Settings |

Because the state is derived, toggling the override needs no cache wipe: price
reads are tariff-scoped, so rows belonging to an unselected tariff are simply
never read.

## Coverage rules (`TariffScheduleResolver`)

- Agreements are sorted, and on overlap the later start wins.
- A gap between two agreements — and an expired last agreement — is covered by
  extending the earlier agreement forward. Octopus does not leave a meter point
  untariffed, and dropping the slots would silently remove usage from the totals.
- Nothing is invented **before** the first agreement: those slots stay unpriced
  and a range entirely before the first agreement shows an empty state.
- A slot's tariff is the one containing the slot start, so a switch at 12:17
  means the 12:00 slot is still the old tariff and 12:30 onward the new one.

## Prices (`OctopusRepositoryImpl`)

`getAgilePrices(start, end, force)` clips the schedule to the range and, per
segment (per tariff), loads **canonical half-hour slots** from Room. Every
tariff shares one storage shape: one row per `:00/:30` slot, keyed by
`(slotStart, tariffCode)` in `slot_prices`.

The API still publishes **intervals** — Agile 30 minutes, Flexible/Cosy/fixed
multi-hour, daily or quarterly, sometimes open-ended (the API omits `valid_to`
for the period in force; it is mapped to `OPEN_ENDED_MILLIS` as converter
input). A per-tariff conversion layer rewrites them into slots at ingestion
(`TariffRateConverters` + `SlotExpander`):

- Agile (`AGILE*`) is natively half-hourly, so each API row maps to one slot.
- Block tariffs (`VAR`, `COSY`, `GO`, `SILVER`, `OE-FIX`, `INTELLI`, …) are
  expanded: every canonical slot whose start lies inside the block gets the
  block's price.
- An open-ended period is clipped to the fetch window, so no infinite row is
  ever stored.
- Unknown products fall back to shape detection (all rows exactly 30 minutes →
  half-hourly; otherwise block).

Conversion is clipped to the requested window: an interval that began before
the window prices only the slots inside it, an interior hole emits nothing, and
no slot is invented past the last published period.

Completeness is derived from the cached slots themselves
(`RateCoverage.plan`): walk the expected slots and fetch the **first missing
run** only, so an interior hole costs one small request while a missing tail
runs to the window end. A gap before the first cached slot is allowed — the
tariff had not published there — and does not keep the window incomplete.
Insertion replaces on `(slotStart, tariffCode)` and runs as one Room
transaction, so re-expanding a run is idempotent and cannot leave a partial
series. `force` bypasses the background retry throttle (30 min). Screen entry
and refresh pass it, so user action always re-checks what Octopus has
published since; there is no timer.

Reads return one price per slot (`SlotSelector`): a row is kept only when its
tariff code equals the tariff in force at that slot start. A switch at 12:17
means the 12:00 slot is still the old tariff and 12:30 onward the new one.
Slots with no row for the tariff in force stay unpriced; the neighbouring
tariff's rate is never borrowed. Overlapping `DIRECT_DEBIT` /
`NON_DIRECT_DEBIT` rows are collapsed before conversion, preferring direct
debit (`PaymentMethodPreference`).

Room schema v4 (from v3) replaces `agile_prices` with `slot_prices`. Cached
price rows are derived data and are dropped and re-fetched; the consumption
table is preserved because it is the user's only offline copy of usage
history.

Known limitation: an open-ended block is materialised only up to the requested
window, but a block Octopus publishes later *inside* an already-populated
window is not overwritten by a tail-only fetch. It is corrected when a fetch
covers those slots again (for example after a cache wipe or when the requested
range extends past the cached tail).

## Standing charges

`StandingChargeCacheStore` fetches the charge of every tariff in force over the
range (with a 2-day lookback) and computes the total **per London calendar day**:
each day uses the charge of the tariff active at that day's 00:00
(`TariffCostCalculator`). A run shorter than a day still bills one day.

## UI

- Dashboard: a chip under the range selector names the tariff in force now, with
  an `auto` / `manual` / `demo` / `not detected` hint; when the selected range
  spans a switch a caption lists the tariffs in range, and the charts draw a
  dashed marker at the first bar priced with the new tariff.
- Home: the gauge is labelled with the detected tariff name.
- Future Prices: the title is the detected tariff (`Cosy Octopus Prices`), with
  "Agile Prices" kept for Agile users.
- Settings: a Tariff section shows the detected history (read-only, refreshable)
  and the switch that turns detection off in favour of a manual product code.
- Tariff Comparison: the baseline is the real history, so the comparison reads
  e.g. "Comparing Agile Octopus → Cosy Octopus vs Flexible Octopus".

## Supported tariff shapes

All of these publish through `standard-unit-rates` and convert to slots:

- **Agile / Agile Outgoing**: one row per half-hour → identity.
- **Cosy, Go, Flux, Imp/Intelligent Flux, Snug, Intelligent Octopus Go**:
  multi-hour blocks (a few hours to 21 hours) → expanded.
- **Octopus Tracker (`SILVER`)**: one block per day → expanded to 48 slots.
- **Flexible, fixed, prepay, cooperative/London Power single-register**:
  one open-ended period → expanded to the requested window, after collapsing
  direct-debit/non-direct-debit duplicates.

## Not covered

Economy 7 / `2R` two-register tariffs. The public API does **not** serve
`standard-unit-rates` for these tariffs (it returns HTTP 400); it publishes
`day-unit-rates` and `night-unit-rates` instead, as open-ended rates with no
register-switching window. Without that window the app cannot assign the two
rates to half-hour slots, so a dual-register tariff is detected and reported
as unsupported ("Economy 7/10 (dual-register) tariffs are not supported yet")
rather than mispriced or shown as a generic server error.

Four-rate EV tariffs (the `IOG-SMB` family). Their tariff code is
single-register (`E-1R-…`) but `standard-unit-rates` returns **zero rows**;
they only publish day, night, EV-peak and EV-off-peak series (also
open-ended, with no charging window). They are reported as unsupported and
are filtered out of the comparison picker so they cannot be selected.

Export tariffs (`AGILE-OUTGOING`, `FLUX-EXPORT`, `OUTGOING-*`, `ZERO-EXPORT`)
and other supply brands (`COOP_ENERGY`, `LONDON_POWER`) are out of scope for
the import dashboard: tariff detection only uses import meter points and the
comparison picker only lists `OCTOPUS_ENERGY` import products. If a
single-register tariff from another brand is detected, it still converts
through shape detection; a dual-register one is reported unsupported.
