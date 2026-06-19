package com.example.ui.view

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.NormEntity
import com.example.ui.viewmodel.NormViewModel
import com.example.ui.viewmodel.SyncUiState
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: NormViewModel,
    modifier: Modifier = Modifier
) {
    val filteredNorms by viewModel.filteredNorms.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val sheetUrl by viewModel.sheetUrl.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val selectedNorm by viewModel.selectedNorm.collectAsStateWithLifecycle()
    val enteredVolume by viewModel.enteredVolume.collectAsStateWithLifecycle()
    val availableGrades by viewModel.availableGrades.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(0) } // 0 = Tra cứu, 1 = Bảng tính Google
    var showAddDialog by remember { mutableStateOf(false) }
    var normToEdit by remember { mutableStateOf<NormEntity?>(null) }

    val context = LocalContext.current

    // Auto-select first item if none is selected
    LaunchedEffect(filteredNorms) {
        if (selectedNorm == null && filteredNorms.isNotEmpty()) {
            viewModel.selectNorm(filteredNorms.first())
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(
                tonalElevation = 8.dp,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                NavigationBarItem(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    icon = { Icon(Icons.Default.Build, contentDescription = "Tra cứu") },
                    label = { Text("Tra cứu & Máy tính", fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Normal) },
                    modifier = Modifier.testTag("nav_btn_calculator")
                )
                NavigationBarItem(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Tải cấu hình") },
                    label = { Text("Bảng tính Google", fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Normal) },
                    modifier = Modifier.testTag("nav_btn_settings")
                )
            }
        },
        floatingActionButton = {
            if (activeTab == 1) {
                FloatingActionButton(
                    onClick = {
                        normToEdit = null
                        showAddDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.testTag("add_custom_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Thêm định mức thủ công")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Header Image Panel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_construction_banner),
                    contentDescription = "Banner xây dựng",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // Overlay Gradient
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "Tra Định Mức Vữa & Bê Tông",
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Vữa xây dựng • Cấp phối chuẩn • Nhập Google Sheets",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            // Tabs implementation
            when (activeTab) {
                0 -> {
                    // TAB 1: Lookup & Interactive Calculator
                    LookupAndCalculatorView(
                        searchQuery = searchQuery,
                        selectedCategory = selectedCategory,
                        filteredNorms = filteredNorms,
                        selectedNorm = selectedNorm,
                        enteredVolume = enteredVolume,
                        availableGrades = availableGrades,
                        onSearchChange = { viewModel.updateSearchQuery(it) },
                        onCategoryChange = { viewModel.updateSelectedCategory(it) },
                        onNormSelect = { viewModel.selectNorm(it) },
                        onVolumeChange = { viewModel.updateVolume(it) }
                    )
                }
                1 -> {
                    // TAB 2: Sync Config & Database Administration
                    SyncAndSettingsView(
                        sheetUrl = sheetUrl,
                        syncState = syncState,
                        norms = filteredNorms,
                        onUrlChange = { viewModel.updateSheetUrl(it) },
                        onSyncClick = { viewModel.syncData() },
                        onResetClick = { viewModel.resetToDefaults() },
                        onDeleteNorm = { viewModel.deleteNorm(it) },
                        onEditNorm = {
                            normToEdit = it
                            showAddDialog = true
                        },
                        onDismissState = { viewModel.dismissSyncState() }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        NormFormDialog(
            normToEdit = normToEdit,
            onDismiss = { showAddDialog = false },
            onSave = { norm ->
                if (normToEdit == null) {
                    viewModel.addCustomNorm(norm)
                } else {
                    viewModel.updateCustomNorm(norm.copy(id = normToEdit!!.id))
                }
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LookupAndCalculatorView(
    searchQuery: String,
    selectedCategory: String,
    filteredNorms: List<NormEntity>,
    selectedNorm: NormEntity?,
    enteredVolume: String,
    availableGrades: List<String> = emptyList(),
    onSearchChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onNormSelect: (NormEntity) -> Unit,
    onVolumeChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        // Interactive Calculator Panel
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (selectedNorm != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SuggestionChip(
                                    onClick = { },
                                    label = { Text(selectedNorm.category) },
                                    colors = SuggestionChipDefaults.suggestionChipColors(
                                        containerColor = if (selectedNorm.category == "Bê tông")
                                            MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                                    )
                                )
                                Text(
                                    text = "Mác: ${selectedNorm.grade}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = selectedNorm.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Input Volume Box
                        OutlinedTextField(
                            value = enteredVolume,
                            onValueChange = { onVolumeChange(it) },
                            maxLines = 1,
                            label = { Text("Thể tích (m³)") },
                            isError = enteredVolume.toDoubleOrNull() == null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .width(110.dp)
                                .testTag("volume_input"),
                            shape = RoundedCornerShape(12.dp),
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        )
                    }

                    // Calculation breakdown (Dynamic multiplier)
                    val volume = enteredVolume.replace(",", ".").toDoubleOrNull() ?: 1.0
                    val isConcrete = selectedNorm.category == "Bê tông"

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "VẬT LIỆU BẮT BUỘC CHO TRỘN ${volume} m³:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Cement Card
                        MaterialBreakdownCard(
                            title = "Xi măng",
                            valueString = "${String.format("%.1f", selectedNorm.cement * volume)} Kg",
                            noteString = "~ ${ceil((selectedNorm.cement * volume) / 50.0).toInt()} bao (50kg)",
                            icon = Icons.Default.List,
                            cardColor = MaterialTheme.colorScheme.primaryContainer,
                            textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )

                        // Sand Card
                        MaterialBreakdownCard(
                            title = "Cát vàng",
                            valueString = "${String.format("%.3f", selectedNorm.sand * volume)} m³",
                            noteString = if (selectedNorm.sand > 0) "~ ${ceil((selectedNorm.sand * volume) * 1.6 * 10).toInt() / 10.0} Tấn" else "N/A",
                            icon = Icons.Default.List,
                            cardColor = MaterialTheme.colorScheme.secondaryContainer,
                            textColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Stone Card
                        MaterialBreakdownCard(
                            title = "Đá 1x2",
                            valueString = if (isConcrete) "${String.format("%.3f", selectedNorm.stone * volume)} m³" else "Chỉ dùng Bê tông",
                            noteString = if (isConcrete && selectedNorm.stone > 0) "~ ${ceil((selectedNorm.stone * volume) * 1.5 * 10).toInt() / 10.0} Tấn" else "N/A",
                            icon = Icons.Default.List,
                            cardColor = MaterialTheme.colorScheme.tertiaryContainer,
                            textColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )

                        // Water Card
                        MaterialBreakdownCard(
                            title = "Nước sạch",
                            valueString = "${String.format("%.1f", selectedNorm.water * volume)} Lít",
                            noteString = "~ ${ceil((selectedNorm.water * volume) / 18.0).toInt()} Thùng (18L)",
                            icon = Icons.Default.Info,
                            cardColor = MaterialTheme.colorScheme.surfaceVariant,
                            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    
                    if (selectedNorm.note.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "ℹ️ ${selectedNorm.note}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Chọn một cấp phối phía dưới để tính toán vật thể",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        var showGradeDropdown by remember { mutableStateOf(false) }

        Divider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)

        // Filters and Searches
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Tìm kiếm") },
            trailingIcon = {
                Box {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Xóa")
                            }
                        }
                        IconButton(
                            onClick = { showGradeDropdown = !showGradeDropdown },
                            modifier = Modifier.testTag("search_grades_dropdown_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Danh sách Mác",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    
                    DropdownMenu(
                        expanded = showGradeDropdown,
                        onDismissRequest = { showGradeDropdown = false },
                        modifier = Modifier
                            .widthIn(min = 200.dp, max = 280.dp)
                            .testTag("grades_dropdown")
                    ) {
                        Text(
                            text = "Mác từ Google Sheet 📋",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Divider(modifier = Modifier.padding(bottom = 4.dp))
                        if (availableGrades.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Chưa có mác. Hãy đồng bộ ở Tab 2") },
                                onClick = { showGradeDropdown = false }
                            )
                        } else {
                            availableGrades.forEach { grade ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = grade,
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    },
                                    onClick = {
                                        onSearchChange(grade)
                                        showGradeDropdown = false
                                    },
                                    modifier = Modifier.testTag("grade_item_$grade")
                                )
                            }
                        }
                    }
                }
            },
            placeholder = { Text("Tìm theo mác vữa, tên bê tông, đá...") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .testTag("search_input"),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        // Show horizontal scrollable chips row under search field if available
        if (availableGrades.isNotEmpty()) {
            Text(
                text = "Xem nhanh Mác từ Google Sheet:",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
            )
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(availableGrades) { grade ->
                    val isSelected = searchQuery.equals(grade, ignoreCase = true)
                    SuggestionChip(
                        onClick = {
                            if (isSelected) onSearchChange("") else onSearchChange(grade)
                        },
                        label = {
                            Text(
                                text = grade,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.testTag("quick_grade_chip_$grade")
                    )
                }
            }
        }

        // Horizontal Category Tab Bar
        val categories = listOf("Tất cả", "Bê tông", "Vữa xây")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { cat ->
                val selected = selectedCategory == cat
                val testTagSuffix = if (cat == "Tất cả") "tat_ca" else if (cat == "Bê tông") "be_tong" else "vua_xay"
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("category_tab_$testTagSuffix")
                        .clickable { onCategoryChange(cat) }
                ) {
                    Text(
                        text = cat,
                        modifier = Modifier
                            .padding(vertical = 8.dp)
                            .fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Normal List display
        if (filteredNorms.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Không tìm thấy cấp khối nào khớp.",
                        color = MaterialTheme.colorScheme.outline,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(filteredNorms, key = { it.id }) { norm ->
                    NormItemRow(
                        norm = norm,
                        isSelected = selectedNorm?.id == norm.id,
                        onClick = { onNormSelect(norm) }
                    )
                }
            }
        }
    }
}

@Composable
fun NormItemRow(
    norm: NormEntity,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("norm_item_row_${norm.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            else
                MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 1.dp),
        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = norm.name,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                
                Spacer(modifier = Modifier.width(8.dp))
                
                SuggestionChip(
                    onClick = {},
                    label = { Text(norm.grade, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(6.dp)
                    )
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Quick Materials grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickMeter(label = "Xi", value = "${norm.cement.toInt()} Kg", icon = Icons.Default.List)
                QuickMeter(label = "Cát", value = "${norm.sand} m³", icon = Icons.Default.List)
                if (norm.category == "Bê tông") {
                    QuickMeter(label = "Đá", value = "${norm.stone} m³", icon = Icons.Default.List)
                }
                QuickMeter(label = "Nước", value = "${norm.water.toInt()} L", icon = Icons.Default.Info)
            }
        }
    }
}

@Composable
fun QuickMeter(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = MaterialTheme.colorScheme.secondary
        )
        Text(text = "$label: $value", style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun MaterialBreakdownCard(
    title: String,
    valueString: String,
    noteString: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    cardColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = cardColor.copy(alpha = 0.9f))
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = textColor.copy(alpha = 0.8f)
                )
                Text(text = title, color = textColor.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = valueString, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(text = noteString, color = textColor.copy(alpha = 0.7f), fontSize = 10.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncAndSettingsView(
    sheetUrl: String,
    syncState: SyncUiState,
    norms: List<NormEntity>,
    onUrlChange: (String) -> Unit,
    onSyncClick: () -> Unit,
    onResetClick: () -> Unit,
    onDeleteNorm: (NormEntity) -> Unit,
    onEditNorm: (NormEntity) -> Unit,
    onDismissState: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Nhập liên kết Google Sheets của Bạn",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Vào Google Sheets, nhấn Chia sẻ -> Bất kỳ ai có liên kết đều có thể Xem, rồi dán đường dẫn vào đây để đồng bộ bảng định mức xây dựng của bạn.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = sheetUrl,
                        onValueChange = onUrlChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("url_input"),
                        label = { Text("Đường dẫn Google Sheets") },
                        placeholder = { Text("Dán link Google Sheets ở đây") },
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onSyncClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sync_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Đồng bộ ngay", color = Color.White)
                        }

                        OutlinedButton(
                            onClick = onResetClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reset_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Khôi phục mẫu")
                        }
                    }
                }
            }
        }

        // Display Synchronous Feedbacks
        if (syncState != SyncUiState.Idle) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = when (syncState) {
                            SyncUiState.Loading -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            is SyncUiState.Success -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            is SyncUiState.Error -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                            else -> MaterialTheme.colorScheme.surface
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                when (syncState) {
                                    SyncUiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    is SyncUiState.Success -> Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    is SyncUiState.Error -> Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    else -> Unit
                                }
                                Text(
                                    text = when (syncState) {
                                        SyncUiState.Loading -> "Đang tải dữ liệu từ Google Sheets..."
                                        is SyncUiState.Success -> "Tải cấu hình xong!"
                                        is SyncUiState.Error -> "Gặp sự cố đồng bộ"
                                        else -> ""
                                    },
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            IconButton(onClick = onDismissState) {
                                Icon(Icons.Default.Close, contentDescription = "Tắt thông báo")
                            }
                        }
                        
                        val msg = when (syncState) {
                            is SyncUiState.Success -> syncState.message
                            is SyncUiState.Error -> syncState.errorMessage
                            else -> null
                        }
                        if (msg != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = msg, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Custom database items
        item {
            Text(
                text = "Quản lý dữ liệu (${norms.size} định mức hiện có)",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
            )
        }

        items(norms, key = { it.id }) { norm ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = norm.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Xi măng: ${norm.cement}kg | Cát: ${norm.sand}m³" +
                                   (if (norm.category == "Bê tông") " | Đá: ${norm.stone}m³" else "") +
                                   " | Nước: ${norm.water}L",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (norm.note.isNotEmpty()) {
                            Text(text = norm.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                    Row {
                        IconButton(onClick = { onEditNorm(norm) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Sửa", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onDeleteNorm(norm) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Xóa", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NormFormDialog(
    normToEdit: NormEntity?,
    onDismiss: () -> Unit,
    onSave: (NormEntity) -> Unit
) {
    var name by remember { mutableStateOf(normToEdit?.name ?: "") }
    var category by remember { mutableStateOf(normToEdit?.category ?: "Bê tông") }
    var grade by remember { mutableStateOf(normToEdit?.grade ?: "M250") }
    var cement by remember { mutableStateOf(normToEdit?.cement?.toString() ?: "350") }
    var sand by remember { mutableStateOf(normToEdit?.sand?.toString() ?: "0.45") }
    var stone by remember { mutableStateOf(normToEdit?.stone?.toString() ?: "0.8") }
    var water by remember { mutableStateOf(normToEdit?.water?.toString() ?: "185") }
    var note by remember { mutableStateOf(normToEdit?.note ?: "") }

    var categoryExpanded by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Header (Pinned)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = if (normToEdit == null) "Thêm Định Mức Mới" else "Sửa Định Mức",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Divider(color = MaterialTheme.colorScheme.outlineVariant)

                // Middle Form Fields (Scrollable within Card's bounded height)
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Tên định mức/Cấp phối") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }

                    // Dropdown category
                    item {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = category,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Danh mục") },
                                trailingIcon = {
                                    IconButton(onClick = { categoryExpanded = !categoryExpanded }) {
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { categoryExpanded = !categoryExpanded },
                                shape = RoundedCornerShape(10.dp)
                            )
                            DropdownMenu(
                                expanded = categoryExpanded,
                                onDismissRequest = { categoryExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Bê tông") },
                                    onClick = {
                                        category = "Bê tông"
                                        categoryExpanded = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Vữa xây") },
                                    onClick = {
                                        category = "Vữa xây"
                                        stone = "0.0"
                                        categoryExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = grade,
                            onValueChange = { grade = it },
                            label = { Text("Mác / Cấp độ bền (ví dụ: M250, M75)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = cement,
                            onValueChange = { cement = it },
                            label = { Text("Xi măng (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = sand,
                            onValueChange = { sand = it },
                            label = { Text("Cát vàng/Cát mịn (m³)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }

                    if (category == "Bê tông") {
                        item {
                            OutlinedTextField(
                                value = stone,
                                onValueChange = { stone = it },
                                label = { Text("Đá 1x2 (m³)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = water,
                            onValueChange = { water = it },
                            label = { Text("Nước sạch (Lít)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("Ghi chú (ví dụ: Độ sụt, Loại xi măng)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }

                Divider(color = MaterialTheme.colorScheme.outlineVariant)

                // Footer (Pinned - always visible at the bottom)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Hủy")
                        }
                        Button(
                            onClick = {
                                val c = cement.toDoubleOrNull() ?: 0.0
                                val s = sand.toDoubleOrNull() ?: 0.0
                                val d = stone.toDoubleOrNull() ?: 0.0
                                val w = water.toDoubleOrNull() ?: 0.0
                                if (name.isNotEmpty() && category.isNotEmpty()) {
                                    onSave(
                                        NormEntity(
                                            name = name,
                                            category = category,
                                            grade = grade,
                                            cement = c,
                                            sand = s,
                                            stone = if (category == "Bê tông") d else 0.0,
                                            water = w,
                                            note = note
                                        )
                                    )
                                }
                            },
                            enabled = name.isNotEmpty(),
                            modifier = Modifier.weight(1.5f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Lưu định mức")
                        }
                    }
                }
            }
        }
    }
}
