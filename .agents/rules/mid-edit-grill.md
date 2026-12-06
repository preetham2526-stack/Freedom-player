---
trigger: always_on
---

# Mid-Edit Decision Gate (Stop & Grill)

Never make silent judgment calls, add unrequested behavior, or secretly tie two features together during implementation.

## When to STOP and Ask
Pause editing immediately and call `ask_question` whenever you hit any of these mid-work:
1. **Unforeseen edge case or conflict**: Something behaves differently than planned, or fixing it requires changing behavior outside the agreed scope.
2. **Hidden coupling**: Changing Feature A requires touching, sharing state with, or affecting Feature B.
3. **Unintended additions**: You are tempted to add a fallback, auto-behavior, extra toggle, or side effect that the user did not explicitly ask for.
4. **Multiple valid UX/behavior choices**: There is more than one way the user might want this to look, feel, or behave on screen.

(Internal-only code details that do not change visible behavior, add extras, or affect other features do not need a pause.)

## How to Ask (Plain Human Language, Grill Style)
- Always use `ask_question` (clickable multiple-choice) — never silently decide and explain it afterward.
- Write in **plain, everyday human language** (avoid code jargon unless the user used it).
- Briefly explain:
  1. What unexpected thing came up.
  2. What else it could affect (especially if two features are connected).
- Give **2–4 clear choices** describing what each option means for the user on screen, with `(Recommended)` on the safest/cleanest option.
- Wait for the user's answer before writing that part of the code.
