# MONIXA — Reminder / Alarm (v0.4)

## How to use (voice or text, offline)
- "remind me to call customer at 7 pm"
- "remind me in 30 minutes to check petrol"
- "set alarm 6 am"
- "alarm 6:30 tomorrow"
- "list reminders" / "reminders enna?"
- "remind me tomorrow 6 am to start trip"

## What happens
- Reminder is saved on the phone, AlarmManager schedules it.
- At the time, a high-priority notification shows: "Monixa Reminder — call customer".
- Open the app to hear it spoken (Sound mode) or read it (Silent mode).

## Honest limits
- Exact alarm needs SCHEDULE_EXACT_ALARM permission (Android 12+). If not granted, MONIXA uses inexact alarm — it may fire a few minutes late.
- Phone reboot clears scheduled alarms in v0.4. Boot restore is Phase 2 of this skill.
- No snooze yet. No repeating daily alarm yet — "every day 6 am" is not parsed yet.
- Notification permission (Android 13+) must be allowed, otherwise you will not see it.
