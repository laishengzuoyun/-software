package com.example.firstapplication

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SharedPreferencesRepository(private val context: Context) : NoteRepository(null) {
    private val sharedPreferences: SharedPreferences by lazy {
        context.getSharedPreferences("note_preferences", Context.MODE_PRIVATE)
    }
    private val gson = Gson()

    override suspend fun getAllTags(): List<Tag> {
        return withContext(Dispatchers.IO) {
            val tagsJson = sharedPreferences.getString("tags", "[]")
            val type = object : TypeToken<List<Tag>>() {}.type
            gson.fromJson(tagsJson, type) ?: emptyList()
        }
    }

    override suspend fun insertTag(tag: Tag) {
        withContext(Dispatchers.IO) {
            val tags = getAllTags().toMutableList()
            tags.add(tag)
            val tagsJson = gson.toJson(tags)
            sharedPreferences.edit().putString("tags", tagsJson).apply()
        }
    }

    override suspend fun deleteTag(tag: Tag) {
        withContext(Dispatchers.IO) {
            val tags = getAllTags().toMutableList()
            tags.remove(tag)
            val tagsJson = gson.toJson(tags)
            sharedPreferences.edit().putString("tags", tagsJson).apply()
        }
    }

    override suspend fun getAllNotes(): List<Note> {
        return withContext(Dispatchers.IO) {
            val notesJson = sharedPreferences.getString("notes", "[]")
            val type = object : TypeToken<List<Note>>() {}.type
            gson.fromJson(notesJson, type) ?: emptyList()
        }
    }

    override suspend fun getNotesByTag(tagId: String): List<Note> {
        return withContext(Dispatchers.IO) {
            getAllNotes().filter { it.tagId == tagId }
        }
    }

    override suspend fun insertNote(note: Note) {
        withContext(Dispatchers.IO) {
            val notes = getAllNotes().toMutableList()
            notes.add(note)
            val notesJson = gson.toJson(notes)
            sharedPreferences.edit().putString("notes", notesJson).apply()
        }
    }

    override suspend fun deleteNote(note: Note) {
        withContext(Dispatchers.IO) {
            val notes = getAllNotes().toMutableList()
            notes.remove(note)
            val notesJson = gson.toJson(notes)
            sharedPreferences.edit().putString("notes", notesJson).apply()
        }
    }
}