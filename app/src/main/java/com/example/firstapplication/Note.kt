package com.example.firstapplication

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(tableName = "notes", foreignKeys = [
    ForeignKey(
        entity = Tag::class,
        parentColumns = ["id"],
        childColumns = ["tagId"],
        onDelete = ForeignKey.CASCADE
    )
])
data class Note(
    @PrimaryKey val id: String,
    val content: String,
    val timestamp: Long,
    val tagId: String
)