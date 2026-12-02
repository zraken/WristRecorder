package dev.tberghuis.voicememos.deliver

import org.junit.Assert.assertEquals
import org.junit.Test

class DeliveryPlannerTest {

  @Test
  fun builtinAlwaysSucceedsEvenWhenFlagged() {
    // The local DB write IS the built-in delivery; the flag must never hold it.
    val plan = DeliveryPlanner.plan(
      noteNeedsEdit = true,
      enabledDestinations = setOf(DeliveryPlanner.DEST_BUILTIN, DeliveryPlanner.DEST_TELEGRAM),
    )
    assertEquals(DeliveryPlanner.STATUS_SUCCESS, plan[DeliveryPlanner.DEST_BUILTIN])
    assertEquals(DeliveryPlanner.STATUS_HELD, plan[DeliveryPlanner.DEST_TELEGRAM])
  }

  @Test
  fun cleanNoteFansOutImmediately() {
    val plan = DeliveryPlanner.plan(
      noteNeedsEdit = false,
      enabledDestinations = setOf(DeliveryPlanner.DEST_TELEGRAM, DeliveryPlanner.DEST_SAMSUNG),
    )
    assertEquals(DeliveryPlanner.STATUS_PENDING, plan[DeliveryPlanner.DEST_TELEGRAM])
    assertEquals(DeliveryPlanner.STATUS_AWAITING_MANUAL, plan[DeliveryPlanner.DEST_SAMSUNG])
  }

  @Test
  fun flaggedSamsungIsHeldNotAwaitingManual() {
    val plan = DeliveryPlanner.plan(
      noteNeedsEdit = true,
      enabledDestinations = setOf(DeliveryPlanner.DEST_SAMSUNG),
    )
    assertEquals(DeliveryPlanner.STATUS_HELD, plan[DeliveryPlanner.DEST_SAMSUNG])
  }

  @Test
  fun disabledDestinationsGetNoRows() {
    val plan = DeliveryPlanner.plan(noteNeedsEdit = false, enabledDestinations = emptySet())
    assertEquals(setOf(DeliveryPlanner.DEST_BUILTIN), plan.keys)
  }

  @Test
  fun releaseTargetsMatchDestinationSemantics() {
    // After approve/edit: Telegram goes pending (worker will send),
    // Samsung goes back to awaiting a manual share.
    assertEquals(DeliveryPlanner.STATUS_AWAITING_MANUAL, DeliveryPlanner.releasedStatus("samsung"))
    assertEquals(DeliveryPlanner.STATUS_PENDING, DeliveryPlanner.releasedStatus("telegram"))
    assertEquals(DeliveryPlanner.STATUS_PENDING, DeliveryPlanner.releasedStatus("builtin"))
  }
}
