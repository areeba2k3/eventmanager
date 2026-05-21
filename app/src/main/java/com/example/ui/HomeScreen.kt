package com.example.ui

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Category
import com.example.data.model.Event
import com.example.ui.viewmodel.EventViewModel
import com.example.util.CalendarSyncHelper
import com.example.util.IconMapper
import com.example.util.SoundPlayerHelper
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: EventViewModel,
    onAddEditRequest: (eventId: Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val events by viewModel.allEvents.collectAsState()
    val categories by viewModel.allCategories.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Int?>(null) } // null = All
    var sortBy by remember { mutableStateOf("due_date") } // "due_date", "title", "created"
    var isCalendarSyncedAll by remember { mutableStateOf(CalendarSyncHelper.isCalendarPermissionGranted(context)) }

    // Standard Multi-Permission Launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val readCal = permissions[android.Manifest.permission.READ_CALENDAR] ?: false
        val writeCal = permissions[android.Manifest.permission.WRITE_CALENDAR] ?: false
        isCalendarSyncedAll = readCal && writeCal
    }

    // Filtered / Sorted lists
    val filteredEvents = remember(events, searchQuery, selectedCategoryId, sortBy) {
        var list = events.filter { event ->
            val matchesSearch = event.title.contains(searchQuery, ignoreCase = true) ||
                    event.description.contains(searchQuery, ignoreCase = true)
            val matchesCategory = selectedCategoryId == null || event.categoryId == selectedCategoryId
            matchesSearch && matchesCategory
        }

        list = when (sortBy) {
            "title" -> list.sortedBy { it.title.lowercase() }
            "created" -> list.sortedByDescending { it.createdAtMillis }
            else -> list.sortedBy { it.getNextDueDateMillis() }
        }
        list
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Dates & Reminders",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = "Track important events and schedules",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            if (!isCalendarSyncedAll) {
                                permissionLauncher.launch(
                                    arrayOf(
                                        android.Manifest.permission.READ_CALENDAR,
                                        android.Manifest.permission.WRITE_CALENDAR
                                    )
                                )
                            } else {
                                // Sync all scheduled calendar entries
                                events.filter { it.syncToCalendar }.forEach { event ->
                                    viewModel.saveEvent(
                                        id = event.id,
                                        title = event.title,
                                        description = event.description,
                                        initialDateMillis = event.initialDateMillis,
                                        dueTime = event.dueTime,
                                        categoryId = event.categoryId,
                                        isRecurring = event.isRecurring,
                                        recurrenceValue = event.recurrenceValue,
                                        recurrenceUnit = event.recurrenceUnit,
                                        soundUri = event.soundUri ?: "default",
                                        syncToCalendar = true
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (isCalendarSyncedAll) MaterialTheme.colorScheme.primaryContainer 
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                    ) {
                        Icon(
                            imageVector = if (isCalendarSyncedAll) Icons.Default.Sync else Icons.Default.CalendarToday,
                            contentDescription = "Sync Calendar",
                            tint = if (isCalendarSyncedAll) MaterialTheme.colorScheme.onPrimaryContainer 
                                   else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Search & Sort bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search dates...", fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear text")
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("search_field"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Sort menu trigger
                    var showSortMenu by remember { mutableStateOf(false) }
                    Box {
                        FilledTonalIconButton(
                            onClick = { showSortMenu = true },
                            modifier = Modifier.size(52.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Sort, contentDescription = "Sort Options")
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Sort by Near Due") },
                                leadingIcon = { Icon(Icons.Default.Today, contentDescription = null) },
                                onClick = { sortBy = "due_date"; showSortMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Sort by Event Title") },
                                leadingIcon = { Icon(Icons.Default.Title, contentDescription = null) },
                                onClick = { sortBy = "title"; showSortMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Sort by Date Added") },
                                leadingIcon = { Icon(Icons.Default.AccessTime, contentDescription = null) },
                                onClick = { sortBy = "created"; showSortMenu = false }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Detailed Categories Horizontal LazyRow
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategoryId == null,
                            onClick = { selectedCategoryId = null },
                            label = { Text("All Dates") },
                            leadingIcon = { Icon(Icons.Default.EventNote, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }

                    items(categories) { category ->
                        val color = try { Color(android.graphics.Color.parseColor(category.colorHex)) } catch (e: Exception) { MaterialTheme.colorScheme.secondary }
                        val icon = IconMapper.getIconByName(category.iconName)
                        FilterChip(
                            selected = selectedCategoryId == category.id,
                            onClick = { selectedCategoryId = category.id },
                            label = { Text(category.name) },
                            leadingIcon = { 
                                Icon(
                                    imageVector = icon, 
                                    contentDescription = null, 
                                    modifier = Modifier.size(16.dp),
                                    tint = if (selectedCategoryId == category.id) MaterialTheme.colorScheme.onPrimary else color
                                ) 
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onAddEditRequest(null) },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Schedule Date") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .padding(bottom = 16.dp, end = 8.dp)
                    .testTag("add_event_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (filteredEvents.isEmpty()) {
                EmptyStateCard(
                    hasSearchQuery = searchQuery.isNotEmpty() || selectedCategoryId != null,
                    onClearFilters = {
                        searchQuery = ""
                        selectedCategoryId = null
                    },
                    onAddAction = { onAddEditRequest(null) }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredEvents, key = { it.id }) { event ->
                        val category = categories.find { it.id == event.categoryId }
                        EventItemCard(
                            event = event,
                            category = category,
                            onComplete = { viewModel.completeEvent(event) },
                            onEdit = { onAddEditRequest(event.id) },
                            onDelete = { viewModel.deleteEvent(event) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EventItemCard(
    event: Event,
    category: Category?,
    onComplete: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val cardContext = LocalContext.current
    val catColor = remember(category) {
        try {
            Color(android.graphics.Color.parseColor(category?.colorHex ?: "#607D8B"))
        } catch (e: Exception) {
            Color.Gray
        }
    }

    val catIcon = remember(category) {
        IconMapper.getIconByName(category?.iconName)
    }

    val sdf = remember { SimpleDateFormat("EEE, MMM dd, yyyy", Locale.getDefault()) }
    val nextDueDate = event.getNextDueDateMillis()
    val formattedDate = remember(nextDueDate) { sdf.format(Date(nextDueDate)) }
    
    // Relative days calculator
    val daysRemaining = remember(nextDueDate) {
        val diff = nextDueDate - System.currentTimeMillis()
        val days = (diff / (1000 * 60 * 60 * 24)).toInt()
        val isToday = sdf.format(Date(nextDueDate)) == sdf.format(Date())
        when {
            isToday -> "Today"
            days == 1 -> "Tomorrow"
            days < 0 -> "Overdue by ${-days} days"
            else -> "$days days left"
        }
    }

    val isOverdue = daysRemaining.startsWith("Overdue")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
            .testTag("event_item_card_${event.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp),
        border = if (isOverdue) CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.error)) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Checkoff action button with category outline or fill
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(catColor.copy(alpha = 0.15f))
                    .clickable { onComplete() }
                    .testTag("complete_checkbox_${event.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (event.lastCompletedDateMillis != null) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = "Check off",
                    tint = catColor,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Text center content
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(catColor.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = catIcon,
                                contentDescription = null,
                                tint = catColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = category?.name ?: "Other",
                                fontSize = 10.sp,
                                color = catColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (event.isRecurring) {
                        val recurrenceLabel = when (event.recurrenceUnit) {
                            "DAYS" -> "Every ${event.recurrenceValue} Days"
                            "WEEKS" -> "Every ${event.recurrenceValue} Weeks"
                            "MONTHS" -> "Every ${event.recurrenceValue} Months"
                            "YEARS" -> "Every ${event.recurrenceValue} Years"
                            else -> "Recurring"
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.tertiaryContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    Icons.Default.Autorenew,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    recurrenceLabel,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = event.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (event.description.isNotEmpty()) {
                    Text(
                        text = event.description,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Event,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "$formattedDate at ${event.dueTime}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Due alert Badge + deletion options
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isOverdue) MaterialTheme.colorScheme.errorContainer
                            else if (daysRemaining == "Today" || daysRemaining == "Tomorrow") Color(0xFFFFF3E0)
                            else MaterialTheme.colorScheme.primaryContainer
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = daysRemaining,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isOverdue) MaterialTheme.colorScheme.onErrorContainer
                        else if (daysRemaining == "Today" || daysRemaining == "Tomorrow") Color(0xFFE65100)
                        else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                var showItemMenu by remember { mutableStateOf(false) }
                Box {
                    IconButton(
                        onClick = { showItemMenu = true },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Event choices",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = showItemMenu,
                        onDismissRequest = { showItemMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit Event") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = { onEdit(); showItemMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Play Sound Match") },
                            leadingIcon = { Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = { 
                                SoundPlayerHelper.playAlertSound(cardContext, event.soundUri)
                                showItemMenu = false 
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                            onClick = { onDelete(); showItemMenu = false }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    hasSearchQuery: Boolean,
    onClearFilters: () -> Unit,
    onAddAction: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .testTag("empty_state_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Analytics,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(40.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = if (hasSearchQuery) "No matching dates found" else "Time tracker is empty",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (hasSearchQuery) 
                    "Try revising your filters, searches, or categories." 
                    else "Keep track of repetitive servicing, haircuts, payments, and appointments all in one convenient hub.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            if (hasSearchQuery) {
                Button(
                    onClick = onClearFilters,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text("Clear Filter Filters")
                }
            } else {
                Button(
                    onClick = onAddAction,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Schedule First Event")
                }
            }
        }
    }
}
