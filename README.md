# Loop

A single Android app (Kotlin) that manages everyday todos and medication
schedules in one place — not two apps bolted together. A todo is the
default item type; medication is a specialized todo: recurring,
time-boxed, and tracked for adherence. Todos and medications share the
same list, the same reminder engine, and the same "mark done" interaction.

## Why

- Most people juggle a separate todo app and a separate medication
  reminder app.
- Generic todo apps don't track whether a dose was actually taken over
  time.
- Most dedicated medication apps get the one thing that matters most
  wrong: the reminder itself. A dismissible notification is too easy to
  ignore — **persistent, escalating alarms are the biggest lever on real
  adherence**, more than UI polish.
- Loop is fully local, free, and unlimited by design. No account, no
  cloud sync, no paywall.

## Core concept

Every item in the list is a `Task` with a `type` field:

| Type | Behavior |
|---|---|
| `general` (default) | Title, notes, due time, optional recurrence, done/not done |
| `medication` | Everything general has, plus dosage, per-dose logging, refill count, expiry date, custom sound, escalating alarm |

The Add-item screen defaults to Todo; Medication is an opt-in tab.

## Features

- **Escalating alarms** for medication reminders — loops a sound via a
  foreground service until acknowledged, capped at 5 minutes, with a
  grace window before a dose is marked missed.
- **Reboot/timezone-resilient scheduling** — a boot receiver re-derives
  every task's next fire time after reboot, app update, or a
  timezone/clock change. Recurrence math lives in a pure, Android-free,
  unit-tested `RecurrenceCalculator`.
- **On-device label & prescription scanning** via ML Kit — covers both
  printed labels and handwritten prescriptions, with a low-confidence
  fallback ("couldn't read this clearly — fill in manually") rather than
  silently guessing. Nothing leaves the phone.
- **Custom reminder sounds** per medication.
- **Refill tracking** and **expiry dates**, surfaced together.
- **Local intake history and adherence stats.**
- **App lock** (biometric/PIN) and a **battery-optimization prompt.**
- **Full permission onboarding** (notifications → exact alarms → battery
  exemption) with explicit handling if any are denied — a persistent
  in-app explanation instead of reminders silently failing to fire.
- **Fully responsive layout** — no fixed mobile-specific dimensions;
  adapts across phone, tablet, and foldable via `fillMaxWidth()` /
  `fillMaxSize()` and weight-based layouts.

## Tech stack

Kotlin, Jetpack Compose + Material 3 (custom theme), Room, Hilt DI,
AlarmManager + BroadcastReceiver + foreground service for reminders,
WorkManager for missed-dose checks, ML Kit Text Recognition (on-device
OCR), BiometricPrompt. MVVM, with the recurrence engine kept UI/DB-
agnostic and unit tested.

## Privacy

No analytics or crash-logging SDK sees medication names, dosages, or
photos. All OCR runs on-device. All data stays local — no account, no
cloud sync.

## Status

v1 MVP complete. See [`loop-proposal-updated.md`](./loop-proposal-updated.md)
for the full proposal and [`Loop_Android_Dev_Guide_v1.docx`](./Loop_Android_Dev_Guide_v1.docx)
for the phased build guide.

## Disclaimer

Loop is a reminder tool, not medical advice.
