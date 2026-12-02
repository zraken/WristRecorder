package dev.tberghuis.voicememos.note

/**
 * Pure decision logic for the post-recognition confirm screen (Prompt.md follow-up).
 *
 * After a successful transcription the note is NOT sent instantly: the user gets
 *   (a) Cancel  — discard, exit app
 *   (b) Retry   — discard text, return to idle (manual tap starts the next session)
 *   (c) Edit    — save + transfer, but flagged so the phone holds destination fan-out
 *   (d) Send    — save + transfer normally
 * Doing nothing for [totalMs] defaults to (c) Edit: the note is transferred but
 * flagged so the phone holds forwarding until reviewed — the safe default when
 * transcription quality is uncertain. Screen-off also resolves to (c) for the same
 * reason; a note is never lost because the wrist dropped.
 *
 * Deliberately Android-free so it can be unit-tested on the JVM.
 */

enum class ConfirmEvent { CANCEL, RETRY, EDIT, SEND, TICK, SCREEN_OFF }

enum class ConfirmDecision {
  EXIT_DISCARD,          // (a)
  IDLE_MANUAL_START,     // (b)
  SAVE_AND_SEND_EDIT,    // (c) needsEdit = true
  SAVE_AND_SEND,         // (d)
  WAIT,                  // countdown continues
}

class ConfirmMachine(
  totalMs: Long,
  private val tickMs: Long = 1000L,
) {
  var remainingMs: Long = totalMs
    private set

  /** User tap on one of the four options. */
  fun tap(event: ConfirmEvent): ConfirmDecision = when (event) {
    ConfirmEvent.CANCEL -> ConfirmDecision.EXIT_DISCARD
    ConfirmEvent.RETRY -> ConfirmDecision.IDLE_MANUAL_START
    ConfirmEvent.EDIT -> ConfirmDecision.SAVE_AND_SEND_EDIT
    ConfirmEvent.SEND -> ConfirmDecision.SAVE_AND_SEND
    ConfirmEvent.SCREEN_OFF -> ConfirmDecision.SAVE_AND_SEND_EDIT
    ConfirmEvent.TICK -> error("use tick()")
  }

  /** One countdown step; returns SAVE_AND_SEND_EDIT exactly once when the budget expires. */
  fun tick(): ConfirmDecision {
    if (remainingMs <= 0L) return ConfirmDecision.WAIT // already fired
    remainingMs -= tickMs
    return if (remainingMs <= 0L) {
      remainingMs = 0L
      ConfirmDecision.SAVE_AND_SEND_EDIT
    } else {
      ConfirmDecision.WAIT
    }
  }

  /** Whole seconds left, for the "Sending in N…" label (never negative). */
  fun remainingSeconds(): Int = ((remainingMs + 999) / 1000).toInt().coerceAtLeast(0)
}
