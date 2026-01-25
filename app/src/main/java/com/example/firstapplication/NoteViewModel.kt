package com.example.firstapplication

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.UUID

class NoteViewModel(application: Application) : AndroidViewModel(application) {
    private lateinit var repository: NoteRepository
    val tags = mutableStateListOf<Tag>()
    val notes = mutableStateListOf<Note>()
    val selectedTag = mutableStateOf<String?>(null)
    val noteContent = mutableStateOf("")
    val showAddNoteDialog = mutableStateOf(false)
    val showCreateTagDialog = mutableStateOf(false)
    val newTagName = mutableStateOf("")
    val expandedTags = mutableStateListOf<String>()
    // 数据分析功能状态
    val enableAnalytics = mutableStateOf(false)
    val selectedNote = mutableStateOf<Note?>(null)
    val showNoteDetail = mutableStateOf(false)
    // 删除确认对话框状态
    val showDeleteTagConfirm = mutableStateOf(false)
    val showDeleteNoteConfirm = mutableStateOf(false)
    val tagToDelete = mutableStateOf<Tag?>(null)
    val noteToDelete = mutableStateOf<Note?>(null)
    // 分析相关状态
    val selectedAnalysisTag = mutableStateOf<String?>(null)
    val chartType = mutableStateOf(ChartType.LINE)
    val selectedXAxisTag = mutableStateOf<String?>(null)
    val selectedYAxisTag = mutableStateOf<String?>(null)
    
    enum class ChartType {
        LINE,
        SCATTER
    }

    init {
        println("NoteViewModel初始化开始")
        try {
            // 使用SharedPreferences作为存储方案，避开Room的生成类问题
            println("开始创建SharedPreferences仓库")
            repository = SharedPreferencesRepository(application)
            println("仓库初始化完成")
            loadData()
        } catch (e: Exception) {
            // 记录错误但不崩溃
            println("初始化失败: ${e.message}")
            e.printStackTrace()
            // 初始化一个空仓库避免崩溃
            repository = object : NoteRepository(null) {
                override suspend fun insertTag(tag: Tag) {} // 空实现
                override suspend fun insertNote(note: Note) {} // 空实现
            }
        }
    }

    private fun loadData() {
        // 使用ViewModelScope确保协程与ViewModel生命周期绑定
        viewModelScope.launch(Dispatchers.IO) {
            try {
                println("开始加载数据")
                // 先加载所有标签
                val loadedTags = repository.getAllTags()
                // 再加载所有笔记
                val loadedNotes = repository.getAllNotes()
                
                // 调试信息
                println("加载的数据 - 标签数量: ${loadedTags.size}, 笔记数量: ${loadedNotes.size}")
                loadedTags.forEach { println("标签: ${it.id}, ${it.name}") }
                loadedNotes.forEach { println("笔记: ${it.id}, ${it.content}, 标签ID: ${it.tagId}") }
                
                withContext(Dispatchers.Main) {
                    // 更新标签列表
                    tags.clear()
                    tags.addAll(loadedTags)
                    
                    // 更新笔记列表
                    notes.clear()
                    notes.addAll(loadedNotes)
                    
                    println("UI数据更新完成")
                }
            } catch (e: Exception) {
                // 记录错误但不崩溃
                println("加载数据失败: ${e.message}")
                e.printStackTrace()
            }
        }
    }

    fun addTag(name: String, isAnalytical: Boolean = false) {
        if (name.isBlank()) return
        if (tags.any { it.name == name }) return
        
        val newTag = Tag(UUID.randomUUID().toString(), name, isAnalytical)
        
        // 先更新UI让用户立即看到效果
        tags.add(newTag)
        selectedTag.value = newTag.id
        newTagName.value = ""
        enableAnalytics.value = false
        
        // 然后尝试保存到数据库
        viewModelScope.launch(Dispatchers.IO) {
            try {
                println("开始保存标签到数据库: $newTag")
                repository.insertTag(newTag)
                println("标签保存成功")
            } catch (e: Exception) {
                // 记录错误
                println("保存标签失败: ${e.message}")
                e.printStackTrace()
                
                // 如果保存失败，从UI中移除刚才添加的标签
                withContext(Dispatchers.Main) {
                    tags.remove(newTag)
                }
            }
        }
    }

    fun addNote() {
        if (noteContent.value.isBlank() || selectedTag.value == null) return
        
        val newNote = Note(
            id = UUID.randomUUID().toString(),
            content = noteContent.value,
            timestamp = System.currentTimeMillis(),
            tagId = selectedTag.value!!
        )
        
        // 先更新UI让用户立即看到效果
        notes.add(newNote)
        noteContent.value = ""
        selectedTag.value = null
        
        // 然后尝试保存到数据库
        viewModelScope.launch(Dispatchers.IO) {
            try {
                println("开始保存笔记到数据库: $newNote")
                repository.insertNote(newNote)
                println("笔记保存成功")
            } catch (e: Exception) {
                // 记录错误
                println("保存笔记失败: ${e.message}")
                e.printStackTrace()
                
                // 如果保存失败，从UI中移除刚才添加的笔记
                withContext(Dispatchers.Main) {
                    notes.remove(newNote)
                }
            }
        }
    }

    // 执行删除标签操作
    fun deleteTag(tagId: String) {
        val tagToDelete = tagToDelete.value ?: return
        
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.deleteTag(tagToDelete)
                withContext(Dispatchers.Main) {
                    tags.removeIf { it.id == tagId }
                    notes.removeIf { it.tagId == tagId }
                    expandedTags.remove(tagId)
                    cancelDelete() // 关闭确认对话框
                }
            } catch (e: Exception) {
                // 记录错误但不崩溃
                e.printStackTrace()
            }
        }
    }

    // 执行删除笔记操作
    fun deleteNote(noteId: String) {
        val noteToDelete = noteToDelete.value ?: return
        
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.deleteNote(noteToDelete)
                withContext(Dispatchers.Main) {
                    notes.removeIf { it.id == noteId }
                    if (selectedNote.value?.id == noteId) {
                        selectedNote.value = null
                        showNoteDetail.value = false
                    }
                    cancelDelete() // 关闭确认对话框
                }
            } catch (e: Exception) {
                // 记录错误但不崩溃
                e.printStackTrace()
            }
        }
    }

    fun getNotesByTag(tagId: String): List<Note> {
        return notes.filter { it.tagId == tagId }.sortedByDescending { it.timestamp }
    }

    fun toggleTagExpanded(tagId: String) {
        if (expandedTags.contains(tagId)) {
            expandedTags.remove(tagId)
        } else {
            expandedTags.add(tagId)
        }
    }
    
    // 显示删除标签的确认对话框
    fun confirmDeleteTag(tag: Tag) {
        tagToDelete.value = tag
        showDeleteTagConfirm.value = true
    }
    
    // 显示删除笔记的确认对话框
    fun confirmDeleteNote(note: Note) {
        noteToDelete.value = note
        showDeleteNoteConfirm.value = true
    }
    
    // 取消删除操作
    fun cancelDelete() {
        showDeleteTagConfirm.value = false
        showDeleteNoteConfirm.value = false
        tagToDelete.value = null
        noteToDelete.value = null
    }

    fun showNoteDetail(note: Note) {
        selectedNote.value = note
        showNoteDetail.value = true
    }

    fun closeNoteDetail() {
        showNoteDetail.value = false
        selectedNote.value = null
    }
}
