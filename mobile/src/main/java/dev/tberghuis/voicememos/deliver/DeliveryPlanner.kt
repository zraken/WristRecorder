package dev.tberghuis.voicememos.deliver

/**
 * Pure gating logic for which destination rows a newly stored note gets, and in which
 * status. Extracted from [dev.tberghuis.voicememos.data.NotesRepository] so the
 * "needs edit holds forwarding" rule is unit-testable without Android.
 *
 * Statuses mirror NotesDb constants:
 *  1 success · 0 pending · 3 awaiting manual share · 4 held (blocked by needs-edit)
 */
object DeliveryPlanner {

  const val DEST_BUILTIN = "builtin"
  const val DEST_TELEGRAM = "telegram"
  const val DEST_SAMSUNG = "samsung"

  const val STATUS_SUCCESS = 1
  const val STATUS_PENDING = 0
  const val STATUS_AWAITING_MANUAL = 3
  const val STATUS_HELD = 4

  /**
   * @param noteNeedsEdit true when the watch author chose the "Edit" option — the note is
   *        stored and transferred (builtin still succeeds) but Telegram/Samsung fan-out is
   *        held until the user edits or approves it on the phone.
   * @param enabledDestinations destination ids the user has switched on.
   */
  fun plan(noteNeedsEdit: Boolean, enabledDestinations: Set<String>): Map<String, Int> =
    buildMap {
      // Saving into the local DB *is* the built-in delivery — never held.
      put(DEST_BUILTIN, STATUS_SUCCESS)
      if (enabledDestinations.contains(DEST_TELEGRAM)) {
        put(DEST_TELEGRAM, if (noteNeedsEdit) STATUS_HELD else STATUS_PENDING)
      }
      if (enabledDestinations.contains(DEST_SAMSUNG)) {
        // Samsung has no verified silent API: manual-share state, or held when flagged.
        put(DEST_SAMSUNG, if (noteNeedsEdit) STATUS_HELD else STATUS_AWAITING_MANUAL)
      }
    }

  /**
   * Statuses a HELD row upgrades to once the needs-edit flag is cleared on the phone
   * (after an edit save or an explicit approve). Builtin rows are never held.
   */
  fun releasedStatus(destination: String): Int = when (destination) {
    DEST_SAMSUNG -> STATUS_AWAITING_MANUAL
    else -> STATUS_PENDING
  }
}
