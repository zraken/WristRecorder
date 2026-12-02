package dev.tberghuis.voicememos.note

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteTest {

  private val sample = Note(
    id = "1700000000000-1234",
    text = "buy oat milk",
    capturedAtIso = "2026-12-02T09:15:30.000+01:00",
    mode = RecognitionMode.SYSTEM_FALLBACK,
    language = "en-US",
  )

  @Test
  fun roundTripsAllFields() {
    val back = Note.fromJson(sample.toJson())
    assertNotNull(back)
    assertEquals(sample, back)
  }

  @Test
  fun needsEditRoundTripsWhenTrue() {
    val flagged = sample.copy(needsEdit = true)
    val json = flagged.toJson()
    assertTrue(json.contains("\"needsEdit\":true"))
    assertEquals(true, Note.fromJson(json)?.needsEdit)
  }

  @Test
  fun needsEditOmittedFromJsonWhenFalse() {
    // Older phones must not choke and payloads stay minimal.
    assertFalse(sample.toJson().contains("needsEdit"))
    assertFalse(Note.fromJson(sample.toJson())!!.needsEdit)
  }

  @Test
  fun missingNeedsEditKeyDefaultsFalse() {
    val legacy = """{"id":"a","text":"t","capturedAtIso":"x","mode":"on-device","language":""}"""
    val note = Note.fromJson(legacy)
    assertNotNull(note)
    assertFalse(note!!.needsEdit)
    assertEquals(RecognitionMode.ON_DEVICE, note.mode)
  }

  @Test
  fun malformedJsonReturnsNull() {
    assertNull(Note.fromJson("{not json"))
    assertNull(Note.fromJson("""{"id":"x"}""")) // missing required fields
  }

  @Test
  fun unknownModeWireFallsBackToSystem() {
    assertEquals(
      RecognitionMode.SYSTEM_FALLBACK,
      RecognitionMode.fromWire("quantum-telepathy"),
    )
    assertEquals(RecognitionMode.SYSTEM_FALLBACK, RecognitionMode.fromWire(null))
  }

  @Test
  fun labelsAreNeutral() {
    assertEquals("On-device", RecognitionMode.labelFor("on-device"))
    // the old alarming "fallback" wording must not resurface
    assertEquals("Built-in", RecognitionMode.labelFor("system-fallback"))
    assertEquals("Built-in", RecognitionMode.labelFor(null))
  }
}
