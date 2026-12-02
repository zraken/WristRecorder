package dev.tberghuis.voicememos.deliver

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteFormatterTest {

  // Fixed epoch far in the past; format-independent assertions only.
  private val ts = 1_700_000_000_000L

  @Test
  fun bodyStartsWithQuickNoteHeaderAndBlankLineBeforeText() {
    val body = NoteFormatter.telegramBody("buy oat milk", ts, mentionBot = "")
    assertTrue(body.startsWith("Quick Note\n"))
    assertTrue(body.contains("\n\nbuy oat milk"))
    assertFalse(body.contains("/note@"))
  }

  @Test
  fun mentionIsAppendedNeverPrepended() {
    // Telegram bot-to-bot delivery matches on the message CONTAINING the command
    // mention; appending preserves the note layout the spec defines.
    val body = NoteFormatter.telegramBody("buy oat milk", ts, mentionBot = "openclaw_bot")
    assertTrue(body.endsWith("\n\n/note@openclaw_bot"))
    assertTrue(body.indexOf("buy oat milk") < body.indexOf("/note@"))
  }

  @Test
  fun mentionNormalizesAtSignAndWhitespace() {
    val a = NoteFormatter.telegramBody("x", ts, mentionBot = "@openclaw_bot")
    val b = NoteFormatter.telegramBody("x", ts, mentionBot = "  openclaw_bot  ")
    assertEquals(a, b)
    assertTrue(a.endsWith("/note@openclaw_bot"))
  }

  @Test
  fun blankMentionProducesPlainBodyIdenticalToShareVariant() {
    val tg = NoteFormatter.telegramBody("hello", ts, mentionBot = "   ")
    val plain = NoteFormatter.plainBody("hello", ts)
    assertEquals(plain, tg)
  }
}
