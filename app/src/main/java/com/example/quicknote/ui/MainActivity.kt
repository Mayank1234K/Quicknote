package com.example.quicknote.ui

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.quicknote.R
import com.example.quicknote.data.Note
import com.example.quicknote.data.NoteDatabase
import kotlinx.android.synthetic.main.activity_main.*
import kotlinx.coroutines.launch
import java.util.*

class MainActivity : AppCompatActivity() {
    private lateinit var db: NoteDatabase
    private val REQUEST_CODE_SPEECH = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        db = NoteDatabase.getDatabase(this)
        val noteDao = db.noteDao()
        noteRecyclerView.layoutManager = LinearLayoutManager(this)

        noteDao.getAllNotes().observe(this) { notes ->
            noteRecyclerView.adapter = NoteAdapter(notes) { note ->
                lifecycleScope.launch {
                    noteDao.delete(note)
                    Toast.makeText(this@MainActivity, "Note deleted", Toast.LENGTH_SHORT).show()
                }
            }
        }

        addNoteButton.setOnClickListener {
            showAddNoteDialog(noteDao)
        }
    }

    private fun showAddNoteDialog(noteDao: com.example.quicknote.data.NoteDao) {
        val input = EditText(this)
        input.hint = "Type your note or tap mic"

        AlertDialog.Builder(this)
            .setTitle("Add Note")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val text = input.text.toString()
                if (text.isNotEmpty()) {
                    lifecycleScope.launch {
                        noteDao.insert(Note(content = text))
                    }
                }
            }
            .setNegativeButton("Mic") { _, _ ->
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                startActivityForResult(intent, REQUEST_CODE_SPEECH)
            }
            .show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_SPEECH && resultCode == RESULT_OK) {
            val result = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = result?.get(0)
            spokenText?.let {
                val note = Note(content = it)
                lifecycleScope.launch {
                    db.noteDao().insert(note)
                }
            }
        }
    }
}
