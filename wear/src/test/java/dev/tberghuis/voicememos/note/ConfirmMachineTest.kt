package dev.tberghuis.voicememos.note

import org.junit.Assert.assertEquals
import org.junit.Test

class ConfirmMachineTest {

  private fun machine() = ConfirmMachine(totalMs = 10_000L, tickMs = 1000L)

  @Test
  fun tapsMapToTheFourDecisions() {
    assertEquals(ConfirmDecision.EXIT_DISCARD, machine().tap(ConfirmEvent.CANCEL))
    assertEquals(ConfirmDecision.IDLE_MANUAL_START, machine().tap(ConfirmEvent.RETRY))
    assertEquals(ConfirmDecision.SAVE_AND_SEND_EDIT, machine().tap(ConfirmEvent.EDIT))
    assertEquals(ConfirmDecision.SAVE_AND_SEND, machine().tap(ConfirmEvent.SEND))
  }

  @Test
  fun screenOffDefaultsToEdit() {
    // A note must never be lost because the wrist dropped mid-decision — and the
    // safe default is "transfer flagged, hold forwarding".
    assertEquals(ConfirmDecision.SAVE_AND_SEND_EDIT, machine().tap(ConfirmEvent.SCREEN_OFF))
  }

  @Test
  fun timeoutDefaultsToEditOnce() {
    val m = machine()
    var decisions = listOf<ConfirmDecision>()
    repeat(12) { decisions = decisions + m.tick() }
    // SAVE_AND_SEND_EDIT fires exactly once, on the 10th tick (10s budget, 1s ticks);
    // every other tick is WAIT — including the two after (no double fire).
    assertEquals(11, decisions.count { it == ConfirmDecision.WAIT })
    assertEquals(1, decisions.count { it == ConfirmDecision.SAVE_AND_SEND_EDIT })
    assertEquals(ConfirmDecision.WAIT, decisions.last())
    assertEquals(ConfirmDecision.WAIT, m.tick()) // stays fired — no double send
  }

  @Test
  fun countdownDisplayIsMonotonicAndNeverNegative() {
    val m = machine()
    assertEquals(10, m.remainingSeconds())
    m.tick(); assertEquals(9, m.remainingSeconds())
    repeat(30) { m.tick() }
    assertEquals(0, m.remainingSeconds())
  }

  @Test
  fun remainingSecondsRoundsUpPartialSecond() {
    val m = ConfirmMachine(totalMs = 1500L, tickMs = 1000L)
    assertEquals(2, m.remainingSeconds())
  }
}
