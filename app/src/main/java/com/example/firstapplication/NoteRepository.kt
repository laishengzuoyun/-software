package com.example.firstapplication

open class NoteRepository(private val noteDao: NoteDao?) {
    // Tag operations
    open suspend fun getAllTags(): List<Tag> {
        if (noteDao == null) {
            println("DAO为空，返回空标签列表")
            return emptyList()
        }
        val tags = noteDao.getAllTags()
        println("从数据库获取标签: ${tags.size}个")
        return tags
    }
    
    open suspend fun insertTag(tag: Tag) {
        if (noteDao == null) {
            println("DAO为空，无法保存标签")
            return
        }
        println("保存标签到数据库: ${tag.id}, ${tag.name}")
        noteDao.insertTag(tag)
        println("标签保存成功")
    }
    
    open suspend fun deleteTag(tag: Tag) {
        if (noteDao == null) {
            println("DAO为空，无法删除标签")
            return
        }
        noteDao.deleteTag(tag)
    }
    
    // Note operations
    open suspend fun getAllNotes(): List<Note> {
        if (noteDao == null) {
            println("DAO为空，返回空笔记列表")
            return emptyList()
        }
        val notes = noteDao.getAllNotes()
        println("从数据库获取笔记: ${notes.size}个")
        return notes
    }
    
    open suspend fun getNotesByTag(tagId: String): List<Note> {
        if (noteDao == null) {
            println("DAO为空，返回空笔记列表")
            return emptyList()
        }
        return noteDao.getNotesByTag(tagId)
    }
    
    open suspend fun insertNote(note: Note) {
        if (noteDao == null) {
            println("DAO为空，无法保存笔记")
            return
        }
        println("保存笔记到数据库: ${note.id}, ${note.content}, 标签ID: ${note.tagId}")
        noteDao.insertNote(note)
        println("笔记保存成功")
    }
    
    open suspend fun deleteNote(note: Note) {
        if (noteDao == null) {
            println("DAO为空，无法删除笔记")
            return
        }
        noteDao.deleteNote(note)
    }
}