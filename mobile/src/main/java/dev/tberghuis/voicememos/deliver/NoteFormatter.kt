package dev.tberghuis.voicememos.deliver

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure text formatting for outbound note bodies (Telegram message, share sheet,
 * clipboard). Extracted so the bot-to-bot mention rule is unit-testable.
 *
 * The mention is APPENDED, never prepended: Telegram's bot-to-bot communication matches
 * on the message *containing* `/command@TargetBot`, so the Prompt.md note layout
 * ("Quick Note / date / blank / text") stays intact.
 */
object NoteFormatter {

  private val stampFmt = SimpleDateFormat("MMMM d, yyyy — h:mm a", Locale.getDefault())

  fun telegramBody(
    text: String,
    capturedAtMillis: Long,
    mentionBot: String,
  ): String {
    val body = "Quick Note\n${stampFmt.format(Date(capturedAtMillis))}\n\n$text"
    val mention = mentionBot.trim().removePrefix("@")
    return if (mention.isBlank()) body else "$body\n\n/note@$mention"
  }

  /** Share-sheet / clipboard variant (no bot mention — humans read these). */
  fun plainBody(text: String, capturedAtMillis: Long): String =
    "Quick Note\n${stampFmt.format(Date(capturedAtMillis))}\n\n$text"
}
