package com.example.firstapplication

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface NoteDao {
    // Tag operations
    @Query("SELECT * FROM tags ORDER BY name")
    suspend fun getAllTags(): List<Tag>
    
    @Insert
    suspend fun insertTag(tag: Tag)
    
    @Update
    suspend fun updateTag(tag: Tag)
    
    @Delete
    suspend fun deleteTag(tag: Tag)
    
    // Note operations
    @Query("SELECT * FROM notes ORDER BY timestamp DESC")
    suspend fun getAllNotes(): List<Note>
    
    @Query("SELECT * FROM notes WHERE tagId = :tagId ORDER BY timestamp DESC")
    suspend fun getNotesByTag(tagId: String): List<Note>
    
    @Insert
    suspend fun insertNote(note: Note)
    
    @Update
    suspend fun updateNote(note: Note)
    
    @Delete
    suspend fun deleteNote(note: Note)
}