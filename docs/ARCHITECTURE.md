# Open-Jarvis Architecture

## Overview

Open-Jarvis is an Android app written in Kotlin. The assistant logic stays separate from the UI so new skills can be added without rewriting screens.

## Planned structure

```text
app/
  src/main/java/.../
    ui/          Screens: chat, settings, reminders, notes
    assistant/   Conversation handling and intent routing
    skills/      One skill per ability (reminder, call, note, ...)
    data/        Local storage and (later) Firebase sync
    voice/       Speech to text and text to speech
```

## Principles

- Permission first: phone actions only run after the user allows them.
- Secrets stay out of git: API keys live in `.env` / local config, never in commits.
- Small steps: each phase in the roadmap should work on its own before the next begins.
