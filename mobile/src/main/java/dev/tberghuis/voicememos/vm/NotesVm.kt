package dev.tberghuis.voicememos.vm

import android.app.Application
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.tberghuis.voicememos.data.NotesDb
import dev.tberghuis.voicememos.data.NotesRepository
import dev.tberghuis.voicememos.data.NoteWithDelivery
import dev.tberghuis.voicememos.deliver.DeliveryWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NotesVm(application: Application) : AndroidViewModel(application) {

  private val repo = NotesRepository(NotesDb.getInstance(application))

  /** Emitted whenever the DB may have changed (new note, delivery result, manual edit). */
  private val changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

  var notes by mutableStateOf<List<NoteWithDelivery>>(emptyList())
    private set
  var query by mutableStateOf("")
    private set

  /** Filter: only notes flagged "needs edit" on the watch. */
  var needsEditOnly by mutableStateOf(false)
    private set

  fun onNeedsEditFilter(v: Boolean) {
    needsEditOnly = v
    viewModelScope.launch { reload() }
  }

  fun needsEditCount(): Int = notes.count { it.needsEdit }

  init {
    viewModelScope.launch {
      changes.debounce(200).collect { reload() }
    }
    // Delivery results are written by the WorkManager job in another context; poll lightly
    // so the status chips converge without an IPC mechanism.
    viewModelScope.launch {
      while (isActive) {
        reload()
        delay(2500)
      }
    }
  }

  fun onQueryChange(q: String) {
    query = q
    viewModelScope.launch { reload() }
  }

  fun notifyChanged() {
    changes.tryEmit(Unit)
  }

  private fun reload() {
    viewModelScope.launch {
      val list = withContext(Dispatchers.IO) { repo.list(query.ifBlank { null }) }
        .let { if (needsEditOnly) it.filter { n -> n.needsEdit } else it }
      notes = list
    }
  }

  /** Finish a "needs edit" note without changing it: releases held deliveries. */
  fun approve(noteId: String) {
    viewModelScope.launch {
      withContext(Dispatchers.IO) { repo.approve(noteId) }
      DeliveryWorker.enqueue(getApplication())
      notifyChanged()
    }
  }

  fun updateText(id: String, text: String) {
    viewModelScope.launch {
      withContext(Dispatchers.IO) { repo.updateText(id, text) }
      // Saving an edit completes the note — forward anything held for it.
      DeliveryWorker.enqueue(getApplication())
      notifyChanged()
    }
  }

  fun delete(id: String) {
    viewModelScope.launch {
      withContext(Dispatchers.IO) { repo.delete(id) }
      notifyChanged()
    }
  }

  fun retryFailedDeliveries() {
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        repo.list(null).forEach { n ->
          n.deliveries[NotesDb.DEST_TELEGRAM]
            ?.takeIf { it.status == NotesDb.STATUS_FAILED }
            ?.let { repo.setDeliveryStatus(n.id, NotesDb.DEST_TELEGRAM, NotesDb.STATUS_PENDING) }
        }
      }
      DeliveryWorker.enqueue(getApplication())
      notifyChanged()
    }
  }

  fun retryNote(note: NoteWithDelivery) {
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        repo.setDeliveryStatus(note.id, NotesDb.DEST_TELEGRAM, NotesDb.STATUS_PENDING)
      }
      DeliveryWorker.enqueue(getApplication())
      notifyChanged()
    }
  }

  fun markSamsungShared(noteId: String) {
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        repo.setDeliveryStatus(noteId, NotesDb.DEST_SAMSUNG, NotesDb.STATUS_SUCCESS)
      }
      notifyChanged()
    }
  }

  /** Share-sheet intent labeled per Prompt.md: Samsung Notes via standard Android SEND. */
  fun shareIntent(n: NoteWithDelivery): Intent {
    val body = shareText(n)
    return Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, "Quick Note")
      putExtra(Intent.EXTRA_TEXT, body)
    }
  }

  fun shareText(n: NoteWithDelivery): String = repo.formattedForExport(n)
}
