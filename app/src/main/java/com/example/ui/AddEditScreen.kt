package com.example.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Category
import com.example.ui.viewmodel.EventViewModel
import com.example.util.IconMapper
import com.example.util.SoundPlayerHelper
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditScreen(
    viewModel: EventViewModel,
    eventId: Long?,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val events by viewModel.allEvents.collectAsState()
    val categories by viewModel.allCategories.collectAsState()

    val event = remember(eventId, events) {
        if (eventId != null) events.find { it.id == eventId } else null
    }

    // Form inputs
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedDateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var dueTime by remember { mutableStateOf("09:00") } // HH:mm format
    var selectedCategoryId by remember { mutableStateOf<Int>(1) } // Default Category ID -> 1
    var isRecurring by remember { mutableStateOf(false) }
    var recurrenceValue by remember { mutableStateOf("1") }
    var recurrenceUnit by remember { mutableStateOf("MONTHS") } // DAYS, WEEKS, MONTHS, YEARS
    var soundUri by remember { mutableStateOf("default") }
    var syncToCalendar by remember { mutableStateOf(false) }

    var showCategoryDialog by remember { mutableStateOf(false) }

    // Multi permission launcher for calendar permissions
    val calendarPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val readGranted = permissions[android.Manifest.permission.READ_CALENDAR] ?: false
        val writeGranted = permissions[android.Manifest.permission.WRITE_CALENDAR] ?: false
        syncToCalendar = readGranted && writeGranted
    }

    // Populate editing values
    LaunchedEffect(event) {
        if (event != null) {
            title = event.title
            description = event.description
            selectedDateMillis = event.initialDateMillis
            dueTime = event.dueTime
            selectedCategoryId = event.categoryId
            isRecurring = event.isRecurring
            recurrenceValue = event.recurrenceValue.toString()
            recurrenceUnit = event.recurrenceUnit
            soundUri = event.soundUri ?: "default"
            syncToCalendar = event.syncToCalendar
        }
    }

    // Date formatting helper
    val sdf = remember { SimpleDateFormat("EEE, MMM dd, yyyy", Locale.getDefault()) }
    val formattedDate = remember(selectedDateMillis) { sdf.format(Date(selectedDateMillis)) }

    Scaffold(
        topBar = {
            Surface(
                tonalElevation = 4.dp,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(64.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("back_button")) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back home")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (eventId == null) "Schedule Important Date" else "Modify Scheduled Date",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        if (title.trim().isNotEmpty()) {
                            viewModel.saveEvent(
                                id = eventId ?: 0,
                                title = title.trim(),
                                description = description.trim(),
                                initialDateMillis = selectedDateMillis,
                                dueTime = dueTime,
                                categoryId = selectedCategoryId,
                                isRecurring = isRecurring,
                                recurrenceValue = recurrenceValue.toIntOrNull() ?: 1,
                                recurrenceUnit = recurrenceUnit,
                                soundUri = soundUri,
                                syncToCalendar = syncToCalendar
                            )
                            onNavigateBack()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp)
                        .height(54.dp)
                        .testTag("save_event_button"),
                    enabled = title.trim().isNotEmpty(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = if (eventId == null) "Save and Schedule Reminder" else "Update Schedule Changes",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Title & Description fields
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("What event are we tracking?") },
                    placeholder = { Text("e.g. Haircut scheduling, Bike engine tuning, Rent pay") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_title_field"),
                    leadingIcon = { Icon(Icons.Default.EditCalendar, contentDescription = null) }
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description or Checklist notes (Optional)") },
                    placeholder = { Text("Add specific notes, mechanic shops, or references...") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .testTag("event_desc_field"),
                    leadingIcon = { Icon(Icons.Default.PlaylistAdd, contentDescription = null) }
                )
            }

            // Category Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Task & Date Category",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = { showCategoryDialog = true },
                        modifier = Modifier.testTag("create_category_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Custom")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    categories.forEach { category ->
                        val isSelected = selectedCategoryId == category.id
                        val color = try { Color(android.graphics.Color.parseColor(category.colorHex)) } catch (e: Exception) { Color.Gray }
                        val icon = IconMapper.getIconByName(category.iconName)

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) color.copy(alpha = 0.15f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                )
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedCategoryId = category.id }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = color,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    category.name,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Date & Time Selectors
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Trigger Date & Time Schedule",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Date Card Trigger
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                val calendar = Calendar.getInstance().apply {
                                    timeInMillis = selectedDateMillis
                                }
                                DatePickerDialog(
                                    context,
                                    { _, year, month, day ->
                                        val newCal = Calendar.getInstance().apply {
                                            set(year, month, day)
                                        }
                                        selectedDateMillis = newCal.timeInMillis
                                    },
                                    calendar.get(Calendar.YEAR),
                                    calendar.get(Calendar.MONTH),
                                    calendar.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.DateRange, contentDescription = "Date picker", tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Calendar Date", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formattedDate, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Time Card Trigger
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                val parts = dueTime.split(":")
                                val hour = parts.getOrNull(0)?.toIntOrNull() ?: 9
                                val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
                                TimePickerDialog(
                                    context,
                                    { _, hr, min ->
                                        dueTime = String.format("%02d:%02d", hr, min)
                                    },
                                    hour,
                                    minute,
                                    true
                                ).show()
                            },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.AccessTime, contentDescription = "Time picker", tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Reminder Time", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(dueTime, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Recurrence scheduler toggle and controls
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Autorenew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(
                                "Recurring Event Schedule",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                "Enable for repetitive routines",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = isRecurring,
                        onCheckedChange = { isRecurring = it },
                        modifier = Modifier.testTag("recurrence_switch")
                    )
                }

                AnimatedVisibility(
                    visible = isRecurring,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = recurrenceValue,
                            onValueChange = { recurrenceValue = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Interval Value") },
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("recurrence_value_field"),
                            singleLine = true
                        )

                        var showUnitDropdown by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.weight(1.5f)) {
                            OutlinedTextField(
                                value = when (recurrenceUnit) {
                                    "DAYS" -> "Days"
                                    "WEEKS" -> "Weeks"
                                    "MONTHS" -> "Months"
                                    "YEARS" -> "Years"
                                    else -> "Months"
                                },
                                onValueChange = {},
                                label = { Text("Recurrence Unit") },
                                readOnly = true,
                                trailingIcon = {
                                    IconButton(onClick = { showUnitDropdown = true }) {
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Units list")
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showUnitDropdown = true }
                            )

                            DropdownMenu(
                                expanded = showUnitDropdown,
                                onDismissRequest = { showUnitDropdown = false },
                                modifier = Modifier.fillMaxWidth(0.5f)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Days") },
                                    onClick = { recurrenceUnit = "DAYS"; showUnitDropdown = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("Weeks") },
                                    onClick = { recurrenceUnit = "WEEKS"; showUnitDropdown = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("Months") },
                                    onClick = { recurrenceUnit = "MONTHS"; showUnitDropdown = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("Years") },
                                    onClick = { recurrenceUnit = "YEARS"; showUnitDropdown = false }
                                )
                            }
                        }
                    }
                }
            }

            // Calendar Synchronization Check
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(
                                text = "System Calendar Sync",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Save to device Google / System Calendar",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = syncToCalendar,
                        onCheckedChange = { isEnabled ->
                            if (isEnabled) {
                                // Request standard device calendars permission read/write
                                calendarPermissionsLauncher.launch(
                                    arrayOf(
                                        android.Manifest.permission.READ_CALENDAR,
                                        android.Manifest.permission.WRITE_CALENDAR
                                    )
                                )
                            } else {
                                syncToCalendar = false
                            }
                        },
                        modifier = Modifier.testTag("calendar_sync_switch")
                    )
                }
            }

            // Custom Notification Sound Select block
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            "Custom Alert Warning Sound",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Tap to select and preview custom melodies",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val soundProfiles = remember {
                    listOf(
                        Pair("default", "Standard Notification"),
                        Pair("crystal_chime", "Crystal Chime Synth"),
                        Pair("radar_pulse", "Radar Pulse Warning"),
                        Pair("digital_beep", "Retro Digital Chime"),
                        Pair("zen_bowl", "Zen Bowl Resonance")
                    )
                }

                soundProfiles.forEach { profile ->
                    val isSelected = soundUri == profile.first
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                soundUri = profile.first
                                SoundPlayerHelper.playAlertSound(context, profile.first)
                            }
                            .testTag("sound_profile_card_${profile.first}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                           else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                        ),
                        border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        soundUri = profile.first
                                        SoundPlayerHelper.playAlertSound(context, profile.first)
                                    }
                                )
                                Text(
                                    profile.second,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }

                            IconButton(
                                onClick = { SoundPlayerHelper.playAlertSound(context, profile.first) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Test sound",
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCategoryDialog) {
        CategoryDialog(
            onDismissRequest = { showCategoryDialog = false },
            onSave = { name, colorHex, iconName ->
                viewModel.createCustomCategory(name, colorHex, iconName)
            }
        )
    }
}
