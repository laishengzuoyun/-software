package com.example.firstapplication

import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.viewinterop.AndroidView
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.ScatterChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.data.ScatterData
import com.github.mikephil.charting.data.ScatterDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.firstapplication.ui.theme.FirstApplicationTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FirstApplicationTheme {
                FirstApplicationApp()
            }
        }
    }
}

@PreviewScreenSizes
@Composable
fun FirstApplicationApp(context: Context = LocalContext.current) {
    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.HOME) }
    
    // 获取正确的Application实例
    val application = context.applicationContext as? Application
        ?: error("无法获取Application实例")
    
    val viewModel = viewModel<NoteViewModel>(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            return NoteViewModel(application) as T
        }
    })

    NavigationSuiteScaffold(
        navigationSuiteItems = { 
            AppDestinations.entries.forEach { 
                item(
                    icon = { 
                        Icon(
                            it.icon,
                            contentDescription = it.label
                        )
                    },
                    label = { Text(it.label) },
                    selected = it == currentDestination,
                    onClick = { currentDestination = it }
                )
            }
        }
    ) {
        Scaffold(modifier = Modifier.fillMaxSize()) {
            innerPadding ->
            when (currentDestination) {
                AppDestinations.HOME -> HomeScreen(
                    modifier = Modifier.padding(innerPadding),
                    viewModel = viewModel
                )
                AppDestinations.CATEGORY -> CategoryScreen(
                    modifier = Modifier.padding(innerPadding),
                    viewModel = viewModel
                )
                AppDestinations.ANALYSIS -> AnalysisScreen(
                    modifier = Modifier.padding(innerPadding),
                    viewModel = viewModel
                )
            }
        }
        
        // 所有对话框显示逻辑移到这里，确保在任何屏幕都能显示
        if (viewModel.showAddNoteDialog.value) {
            AddNoteDialog(viewModel = viewModel)
        }
        
        if (viewModel.showCreateTagDialog.value) {
            CreateTagDialog(viewModel = viewModel)
        }
        
        if (viewModel.showNoteDetail.value && viewModel.selectedNote.value != null) {
            NoteDetailDialog(viewModel = viewModel)
        }
        
        // 删除标签确认对话框
        if (viewModel.showDeleteTagConfirm.value && viewModel.tagToDelete.value != null) {
            DeleteTagConfirmDialog(viewModel = viewModel)
        }
        
        // 删除笔记确认对话框
        if (viewModel.showDeleteNoteConfirm.value && viewModel.noteToDelete.value != null) {
            DeleteNoteConfirmDialog(viewModel = viewModel)
        }
    }
}

enum class AppDestinations(
    val label: String,
    val icon: ImageVector,
) {
    HOME("首页", Icons.Default.Home),
    CATEGORY("分类", Icons.Default.Category),
    ANALYSIS("分析", Icons.Default.Analytics),
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(modifier: Modifier, viewModel: NoteViewModel) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Button(
            onClick = { viewModel.showAddNoteDialog.value = true },
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "添加内容")
            Text("添加内容", modifier = Modifier.padding(start = 8.dp))
        }
        
        if (viewModel.notes.isNotEmpty()) {
            Text("最近记录", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
            
            // 获取最近3条记录，按时间倒序排列
            val recentNotes = viewModel.notes.sortedByDescending { it.timestamp }.take(3)
            
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(recentNotes) { note ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        onClick = { 
                            viewModel.selectedNote.value = note
                            viewModel.showNoteDetail.value = true
                        }
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            // 根据note.tagId找到对应的标签
                            val tagName = viewModel.tags.find { it.id == note.tagId }?.name ?: "无标签"
                            Text(
                                "${formatDateTime(note.timestamp)} - $tagName",
                                fontSize = 12.sp,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            Text(
                                note.content,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(
                                    onClick = { viewModel.confirmDeleteNote(note) },
                                    modifier = Modifier.padding(4.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "删除记录")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Text("暂无记录", modifier = Modifier.padding(16.dp))
        }
        

    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddNoteDialog(viewModel: NoteViewModel) {
    val selectedTagId = viewModel.selectedTag.value
    val selectedTag = viewModel.tags.find { it.id == selectedTagId }
    val isAnalyticalTag = selectedTag?.isAnalytical ?: false
    
    AlertDialog(
        onDismissRequest = { viewModel.showAddNoteDialog.value = false },
        title = { Text("添加记录") },
        text = {
            Column {
                Text("选择标签:", fontWeight = FontWeight.Bold)
                
                if (viewModel.tags.isEmpty()) {
                    Text("暂无标签，请创建标签")
                } else {
                    viewModel.tags.forEach { tag ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(4.dp)
                        ) {
                            val isSelected = viewModel.selectedTag.value == tag.id
                            if (isSelected) {
                                Button(
                                    onClick = { viewModel.selectedTag.value = tag.id },
                                    modifier = Modifier.padding(end = 8.dp)
                                ) {
                                    Text(tag.name)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { viewModel.selectedTag.value = tag.id },
                                    modifier = Modifier.padding(end = 8.dp)
                                ) {
                                    Text(tag.name)
                                }
                            }
                            IconButton(
                                onClick = { viewModel.confirmDeleteTag(tag) }
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "删除标签")
                            }
                        }
                    }
                }
                
                Button(
                    onClick = { 
                        viewModel.showCreateTagDialog.value = true
                        viewModel.showAddNoteDialog.value = false
                    },
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Text("创建新标签")
                }
                
                Divider(modifier = Modifier.padding(vertical = 16.dp))
                
                Text("记录内容:", fontWeight = FontWeight.Bold)
                
                // 根据标签类型决定输入框行为
                if (isAnalyticalTag) {
                    // 数据分析标签，只能输入数字
                    OutlinedTextField(
                        value = viewModel.noteContent.value,
                        onValueChange = { newValue ->
                            // 只允许输入数字和小数点
                            val filtered = newValue.filter { it.isDigit() || it == '.' }
                            // 确保只有一个小数点
                            val parts = filtered.split('.')
                            if (parts.size > 2) return@OutlinedTextField
                            // 限制小数点后两位
                            if (parts.size == 2 && parts[1].length > 2) return@OutlinedTextField
                            viewModel.noteContent.value = filtered
                        },
                        label = { Text("请输入数字(最多两位小数)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    // 普通标签，允许输入任意内容
                    OutlinedTextField(
                        value = viewModel.noteContent.value,
                        onValueChange = { viewModel.noteContent.value = it },
                        label = { Text("请输入内容") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { 
                    viewModel.addNote()
                    viewModel.showAddNoteDialog.value = false
                },
                enabled = viewModel.selectedTag.value != null && viewModel.noteContent.value.isNotBlank()
            ) {
                Text("记录")
            }
        },
        dismissButton = {
            Button(onClick = { viewModel.showAddNoteDialog.value = false }) {
                Text("取消")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTagDialog(viewModel: NoteViewModel) {
    AlertDialog(
        onDismissRequest = { viewModel.showCreateTagDialog.value = false },
        title = { Text("创建新标签") },
        text = {
            Column {
                OutlinedTextField(
                    value = viewModel.newTagName.value,
                    onValueChange = { viewModel.newTagName.value = it },
                    label = { Text("标签名称") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                // 添加数据分析功能开关
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "开启数据分析",
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = viewModel.enableAnalytics.value,
                        onCheckedChange = { viewModel.enableAnalytics.value = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { 
                    // 先获取标签名称，再清空输入框
                    val tagName = viewModel.newTagName.value
                    if (tagName.isNotBlank()) {
                        viewModel.addTag(tagName, viewModel.enableAnalytics.value)
                    }
                    viewModel.showCreateTagDialog.value = false
                    viewModel.showAddNoteDialog.value = true
                },
                enabled = viewModel.newTagName.value.isNotBlank()
            ) {
                Text("确定")
            }
        },
        dismissButton = {
            Button(onClick = { 
                viewModel.newTagName.value = ""
                viewModel.enableAnalytics.value = false
                viewModel.showCreateTagDialog.value = false
                viewModel.showAddNoteDialog.value = true
            }) {
                Text("取消")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteTagConfirmDialog(viewModel: NoteViewModel) {
    val tag = viewModel.tagToDelete.value ?: return
    
    AlertDialog(
        onDismissRequest = { viewModel.cancelDelete() },
        title = { Text("删除标签") },
        text = {
            Text("确定要删除标签'${tag.name}'吗？此操作会删除该标签下的所有记录。")
        },
        confirmButton = {
            Button(onClick = {
                viewModel.deleteTag(tag.id)
            }) {
                Text("删除")
            }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.cancelDelete() }) {
                Text("取消")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteNoteConfirmDialog(viewModel: NoteViewModel) {
    val note = viewModel.noteToDelete.value ?: return
    
    AlertDialog(
        onDismissRequest = { viewModel.cancelDelete() },
        title = { Text("删除记录") },
        text = {
            Text("确定要删除这条记录吗？")
        },
        confirmButton = {
            Button(onClick = {
                viewModel.deleteNote(note.id)
            }) {
                Text("删除")
            }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.cancelDelete() }) {
                Text("取消")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDetailDialog(viewModel: NoteViewModel) {
    val note = viewModel.selectedNote.value ?: return
    
    AlertDialog(
        onDismissRequest = { viewModel.showNoteDetail.value = false },
        title = { Text("记录详情") },
        text = {
            Column {
                Text(
                    formatDateTime(note.timestamp),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(note.content)
            }
        },
        confirmButton = {
            Button(onClick = { viewModel.showNoteDetail.value = false }) {
                Text("关闭")
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CategoryScreen(modifier: Modifier, viewModel: NoteViewModel) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        LazyColumn {
            items(viewModel.tags) { tag ->
                // 根据viewModel中的expandedTags判断标签是否展开
                val isExpanded = viewModel.expandedTags.contains(tag.id)
                val tagNotes = viewModel.getNotesByTag(tag.id)
                
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                tag.name,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (tag.isAnalytical) {
                                Text(
                                    " DA",
                                    fontSize = 14.sp,
                                    color = Color.Gray,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                        
                        Row {
                            IconButton(
                                onClick = { viewModel.toggleTagExpanded(tag.id) }
                            ) {
                                Icon(
                                    if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = if (isExpanded) "收起" else "展开"
                                )
                            }
                            IconButton(
                                onClick = { viewModel.confirmDeleteTag(tag) }
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "删除标签")
                            }
                        }
                    }
                    
                    if (isExpanded && tagNotes.isNotEmpty()) {
                        Column(modifier = Modifier.padding(start = 16.dp)) {
                            tagNotes.forEach { note ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp),
                                    onClick = { 
                                        viewModel.selectedNote.value = note
                                        viewModel.showNoteDetail.value = true
                                    }
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            formatDateTime(note.timestamp),
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(bottom = 4.dp)
                                        )
                                        Text(
                                            note.content,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            IconButton(
                                                onClick = { viewModel.confirmDeleteNote(note) },
                                                modifier = Modifier.padding(4.dp)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "删除记录")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Divider(modifier = Modifier.padding(8.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisScreen(modifier: Modifier, viewModel: NoteViewModel) {
    val analyticalTags = viewModel.tags.filter { it.isAnalytical }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            "数据分析",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        // 选择标签下拉栏
        Text("选择标签:", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
        if (analyticalTags.isEmpty()) {
            Text("暂无开启数据分析的标签", color = Color.Gray)
        } else {
            var expanded by remember { mutableStateOf(false) }
            
            Box(modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { expanded = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        viewModel.selectedAnalysisTag.value?.let {
                            analyticalTags.find { tag -> tag.id == it }?.name + " DA"
                        } ?: "请选择标签"
                    )
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    analyticalTags.forEach { tag ->
                        DropdownMenuItem(
                            text = { Text(tag.name + " DA") },
                            onClick = {
                                viewModel.selectedAnalysisTag.value = tag.id
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // 图表类型选择
        Text("图表类型:", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
        Row {
            Button(
                onClick = { viewModel.chartType.value = NoteViewModel.ChartType.LINE },
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Text("折线图")
            }
            Button(
                onClick = { viewModel.chartType.value = NoteViewModel.ChartType.SCATTER },
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Text("散点图")
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // 图表展示
        if (viewModel.selectedAnalysisTag.value != null) {
            when (viewModel.chartType.value) {
                NoteViewModel.ChartType.LINE -> {
                    LineChartView(viewModel = viewModel)
                }
                NoteViewModel.ChartType.SCATTER -> {
                    // 散点图的横轴和纵轴标签选择
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("横轴:", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                            var expandedX by remember { mutableStateOf(false) }
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { expandedX = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        viewModel.selectedXAxisTag.value?.let {
                                            analyticalTags.find { tag -> tag.id == it }?.name + " DA"
                                        } ?: "选择标签"
                                    )
                                }
                                DropdownMenu(
                                    expanded = expandedX,
                                    onDismissRequest = { expandedX = false }
                                ) {
                                    analyticalTags.forEach { tag ->
                                        DropdownMenuItem(
                                            text = { Text(tag.name + " DA") },
                                            onClick = {
                                                viewModel.selectedXAxisTag.value = tag.id
                                                expandedX = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("纵轴:", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                            var expandedY by remember { mutableStateOf(false) }
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { expandedY = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        viewModel.selectedYAxisTag.value?.let {
                                            analyticalTags.find { tag -> tag.id == it }?.name + " DA"
                                        } ?: "选择标签"
                                    )
                                }
                                DropdownMenu(
                                    expanded = expandedY,
                                    onDismissRequest = { expandedY = false }
                                ) {
                                    analyticalTags.forEach { tag ->
                                        DropdownMenuItem(
                                            text = { Text(tag.name + " DA") },
                                            onClick = {
                                                viewModel.selectedYAxisTag.value = tag.id
                                                expandedY = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    ScatterChartView(viewModel = viewModel)
                }
            }
        } else {
            Text("请选择标签以查看图表", color = Color.Gray, modifier = Modifier.padding(16.dp))
        }
    }
}

@Composable
fun LineChartView(viewModel: NoteViewModel) {
    val selectedTagId = viewModel.selectedAnalysisTag.value
    if (selectedTagId == null) return
    
    val tagNotes = viewModel.getNotesByTag(selectedTagId)
    val dataPoints = tagNotes.mapNotNull { note ->
        note.content.toDoubleOrNull()?.let {value ->
            Pair(note.timestamp, value)
        }
    }.sortedBy { it.first }
    
    if (dataPoints.isEmpty()) {
        Text("该标签下暂无有效数据", color = Color.Gray, modifier = Modifier.padding(16.dp))
        return
    }
    
    AndroidView(
        factory = {
            LineChart(it).apply {
                // 设置图表属性
                description.isEnabled = false
                setTouchEnabled(true)
                setDrawGridBackground(false)
                setScaleEnabled(true)
                setPinchZoom(true)
                
                // 设置X轴
                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    setDrawGridLines(false)
                    valueFormatter = object : ValueFormatter() {
                        override fun getFormattedValue(value: Float): String {
                            val index = value.toInt()
                            if (index >= 0 && index < dataPoints.size) {
                                val timestamp = dataPoints[index].first
                                return java.text.SimpleDateFormat("yyyy/MM/dd", java.util.Locale.getDefault()).format(java.util.Date(timestamp))
                            }
                            return ""
                        }
                    }
                    setLabelCount(minOf(5, dataPoints.size), true)
                    setGranularity(1f)
                    setGranularityEnabled(true)
                }
                
                // 设置Y轴
                axisLeft.apply {
                    setDrawGridLines(true)
                    setLabelCount(5, true)
                }
                axisRight.isEnabled = false
                
                // 设置数据，使用索引作为X轴值
                val entries = dataPoints.mapIndexed { index, point -> 
                    Entry(index.toFloat(), point.second.toFloat()) 
                }
                val dataSet = LineDataSet(entries, "数据").apply {
                    color = 0xFF0000FF.toInt()
                    lineWidth = 2f
                    setCircleColor(0xFF0000FF.toInt())
                    circleRadius = 4f
                    setDrawCircleHole(false)
                    valueTextSize = 10f
                }
                
                data = LineData(dataSet)
                
                // 设置视图范围，确保所有数据都能显示
                if (entries.isNotEmpty()) {
                    val minX = -0.5f
                    val maxX = (entries.size - 0.5f).toFloat()
                    val minY = entries.minByOrNull { it.y }?.y ?: 0f
                    val maxY = entries.maxByOrNull { it.y }?.y ?: 0f
                    
                    // 添加一些边距，使数据不贴边
                    val yRange = maxY - minY
                    
                    axisLeft.axisMinimum = if (yRange == 0f) minY - 1f else minY - yRange * 0.1f
                    axisLeft.axisMaximum = if (yRange == 0f) maxY + 1f else maxY + yRange * 0.1f
                    xAxis.axisMinimum = minX
                    xAxis.axisMaximum = maxX
                }
                
                invalidate()
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(400.dp)
    )
}

@Composable
fun ScatterChartView(viewModel: NoteViewModel) {
    val selectedXTagId = viewModel.selectedXAxisTag.value
    val selectedYTagId = viewModel.selectedYAxisTag.value
    
    if (selectedXTagId == null || selectedYTagId == null) {
        Text("请选择横轴和纵轴标签", color = Color.Gray, modifier = Modifier.padding(16.dp))
        return
    }
    
    val xTagNotes = viewModel.getNotesByTag(selectedXTagId)
    val yTagNotes = viewModel.getNotesByTag(selectedYTagId)
    
    // 按时间戳匹配数据点
    val xDataMap = xTagNotes.associateBy { it.timestamp }
    val yDataMap = yTagNotes.associateBy { it.timestamp }
    
    val commonTimestamps = xDataMap.keys.intersect(yDataMap.keys)
    val dataPoints = commonTimestamps.mapNotNull {
        val xValue = xDataMap[it]?.content?.toDoubleOrNull()
        val yValue = yDataMap[it]?.content?.toDoubleOrNull()
        if (xValue != null && yValue != null) {
            Pair(xValue, yValue)
        } else null
    }
    
    if (dataPoints.isEmpty()) {
        Text("无匹配的数据点", color = Color.Gray, modifier = Modifier.padding(16.dp))
        return
    }
    
    AndroidView(
        factory = {
            ScatterChart(it).apply {
                // 设置图表属性
                description.isEnabled = false
                setTouchEnabled(true)
                setDrawGridBackground(false)
                setScaleEnabled(true)
                setPinchZoom(true)
                
                // 设置X轴和Y轴
                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    setDrawGridLines(true)
                }
                axisLeft.apply {
                    setDrawGridLines(true)
                }
                axisRight.isEnabled = false
                
                // 设置数据
                val entries = dataPoints.map { Entry(it.first.toFloat(), it.second.toFloat()) }
                val dataSet = ScatterDataSet(entries, "数据点").apply {
                    color = 0xFFFF0000.toInt()
                    scatterShapeSize = 8f
                    valueTextSize = 10f
                }
                
                data = ScatterData(dataSet)
                invalidate()
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(400.dp)
    )
}

fun formatDateTime(timestamp: Long): String {
    val date = java.util.Date(timestamp)
    val formatter = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
    return formatter.format(date)
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    FirstApplicationTheme {
        // 创建一个应用上下文的模拟对象
        val mockApp = object : Application() {}
        
        // 创建一个空的ViewModel，不添加测试数据
        val mockViewModel = NoteViewModel(mockApp)
        
        HomeScreen(modifier = Modifier, viewModel = mockViewModel)
    }
}