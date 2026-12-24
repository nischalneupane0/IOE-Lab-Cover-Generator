package com.ioe.labcover.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ioe.labcover.model.AdDate
import com.ioe.labcover.model.BsDate
import com.ioe.labcover.model.CalendarSystem
import com.ioe.labcover.model.SelectedSubmissionDate
import com.ioe.labcover.ui.theme.NepalSaturdayAccent
import com.ioe.labcover.util.BsDateConverter

/**
 * Interactive visual monthly calendar picker supporting both Bikram Sambat (BS: 1978-2099)
 * and Gregorian (AD) calendars with live BS <-> AD equivalence, quick year/month jumping,
 * Nepal timezone "Today" shortcut, and Saturday weekend highlighting.
 */
@Composable
fun BsAdDatePickerDialog(
    initialDate: SelectedSubmissionDate?,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
    onConfirm: (CalendarSystem, AdDate, BsDate?) -> Unit
) {
    val todayAd = remember { BsDateConverter.todayAdInKathmandu() }
    val todayBs = remember { BsDateConverter.todayBsInKathmandu() }

    val startAd = initialDate?.adDate ?: todayAd
    val startBs = remember(startAd) { BsDateConverter.toBs(startAd) ?: todayBs }

    var activeCalendar by remember { mutableStateOf(initialDate?.calendar ?: CalendarSystem.BS) }
    var selectedAd by remember { mutableStateOf(startAd) }
    var selectedBs by remember { mutableStateOf(startBs) }

    // Currently viewed month/year in the calendar grid
    var viewBsYear by remember { mutableIntStateOf(startBs.year) }
    var viewBsMonth by remember { mutableIntStateOf(startBs.month) }
    var viewAdYear by remember { mutableIntStateOf(startAd.year) }
    var viewAdMonth by remember { mutableIntStateOf(startAd.month) }

    // Toggle between day grid and quick year selector grid
    var showYearPicker by remember { mutableStateOf(false) }

    val convertedEquivalent = remember(activeCalendar, selectedAd, selectedBs) {
        if (activeCalendar == CalendarSystem.BS) {
            "Equivalent AD: ${BsDateConverter.formatAd(BsDateConverter.toAd(selectedBs))}"
        } else {
            val bs = BsDateConverter.toBs(selectedAd)
            if (bs != null) "Equivalent BS: ${BsDateConverter.formatBs(bs)}"
            else "BS conversion is available for 1978–2099 BS."
        }
    }

    val primarySelectedTitle = remember(activeCalendar, selectedAd, selectedBs) {
        if (activeCalendar == CalendarSystem.BS) BsDateConverter.formatBs(selectedBs)
        else BsDateConverter.formatAd(selectedAd)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Submission Date",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Jump to Today (Asia/Kathmandu)
                    FilledTonalButton(
                        onClick = {
                            selectedAd = todayAd
                            selectedBs = todayBs
                            viewAdYear = todayAd.year
                            viewAdMonth = todayAd.month
                            viewBsYear = todayBs.year
                            viewBsMonth = todayBs.month
                            showYearPicker = false
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Today,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Today", fontSize = 12.sp)
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Calendar System Switcher (BS / AD)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    CalendarSystem.entries.forEachIndexed { idx, system ->
                        SegmentedButton(
                            selected = activeCalendar == system,
                            onClick = {
                                if (activeCalendar == system) return@SegmentedButton
                                if (system == CalendarSystem.AD) {
                                    val ad = BsDateConverter.toAd(selectedBs)
                                    selectedAd = ad
                                    viewAdYear = ad.year
                                    viewAdMonth = ad.month
                                    activeCalendar = CalendarSystem.AD
                                    showYearPicker = false
                                } else {
                                    val bs = BsDateConverter.toBs(selectedAd)
                                    if (bs != null) {
                                        selectedBs = bs
                                        viewBsYear = bs.year
                                        viewBsMonth = bs.month
                                        activeCalendar = CalendarSystem.BS
                                        showYearPicker = false
                                    }
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = CalendarSystem.entries.size
                            )
                        ) {
                            Text(
                                text = system.fullLabel,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Selected Date Preview Banner with Equivalent Date
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = primarySelectedTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = convertedEquivalent,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.5.sp
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Month & Year Navigation Bar
                val monthTitle = if (activeCalendar == CalendarSystem.BS) {
                    "${BsDateConverter.bsMonthNames[viewBsMonth - 1]} $viewBsYear"
                } else {
                    "${BsDateConverter.adMonthNames[viewAdMonth - 1]} $viewAdYear"
                }

                val canGoPrev = if (activeCalendar == CalendarSystem.BS) {
                    !(viewBsYear == BsDateConverter.FIRST_BS_YEAR && viewBsMonth == 1)
                } else {
                    !(viewAdYear == 1921 && viewAdMonth == 1)
                }

                val canGoNext = if (activeCalendar == CalendarSystem.BS) {
                    !(viewBsYear == BsDateConverter.LAST_BS_YEAR && viewBsMonth == 12)
                } else {
                    !(viewAdYear == 2045 && viewAdMonth == 12)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Tappable Month + Year dropdown trigger
                    Surface(
                        onClick = { showYearPicker = !showYearPicker },
                        shape = RoundedCornerShape(10.dp),
                        color = if (showYearPicker) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            Color.Transparent
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = monthTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = if (showYearPicker) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "Select year",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            enabled = canGoPrev && !showYearPicker,
                            onClick = {
                                if (activeCalendar == CalendarSystem.BS) {
                                    if (viewBsMonth == 1) {
                                        viewBsYear -= 1
                                        viewBsMonth = 12
                                    } else {
                                        viewBsMonth -= 1
                                    }
                                } else {
                                    if (viewAdMonth == 1) {
                                        viewAdYear -= 1
                                        viewAdMonth = 12
                                    } else {
                                        viewAdMonth -= 1
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                        }
                        IconButton(
                            enabled = canGoNext && !showYearPicker,
                            onClick = {
                                if (activeCalendar == CalendarSystem.BS) {
                                    if (viewBsMonth == 12) {
                                        viewBsYear += 1
                                        viewBsMonth = 1
                                    } else {
                                        viewBsMonth += 1
                                    }
                                } else {
                                    if (viewAdMonth == 12) {
                                        viewAdYear += 1
                                        viewAdMonth = 1
                                    } else {
                                        viewAdMonth += 1
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Body: Either Quick Year Grid OR Full 7-Column Calendar Grid
                AnimatedContent(
                    targetState = showYearPicker,
                    label = "calendar_year_switch"
                ) { pickingYear ->
                    if (pickingYear) {
                        YearSelectionGrid(
                            years = if (activeCalendar == CalendarSystem.BS) {
                                (BsDateConverter.FIRST_BS_YEAR..BsDateConverter.LAST_BS_YEAR).toList()
                            } else {
                                (1921..2045).toList()
                            },
                            selectedYear = if (activeCalendar == CalendarSystem.BS) viewBsYear else viewAdYear,
                            onSelectYear = { chosenYear ->
                                if (activeCalendar == CalendarSystem.BS) {
                                    viewBsYear = chosenYear
                                    val maxD = BsDateConverter.daysInBsMonth(chosenYear, viewBsMonth)
                                    val updatedBs = BsDate(chosenYear, viewBsMonth, selectedBs.day.coerceAtMost(maxD))
                                    selectedBs = updatedBs
                                    selectedAd = BsDateConverter.toAd(updatedBs)
                                } else {
                                    viewAdYear = chosenYear
                                    val maxD = BsDateConverter.daysInAdMonth(chosenYear, viewAdMonth)
                                    val updatedAd = AdDate(chosenYear, viewAdMonth, selectedAd.day.coerceAtMost(maxD))
                                    selectedAd = updatedAd
                                    BsDateConverter.toBs(updatedAd)?.let { selectedBs = it }
                                }
                                showYearPicker = false
                            }
                        )
                    } else {
                        CalendarMonthGrid(
                            activeCalendar = activeCalendar,
                            year = if (activeCalendar == CalendarSystem.BS) viewBsYear else viewAdYear,
                            month = if (activeCalendar == CalendarSystem.BS) viewBsMonth else viewAdMonth,
                            selectedBs = selectedBs,
                            selectedAd = selectedAd,
                            todayBs = todayBs,
                            todayAd = todayAd,
                            onSelectDay = { day ->
                                if (activeCalendar == CalendarSystem.BS) {
                                    val newBs = BsDate(viewBsYear, viewBsMonth, day)
                                    selectedBs = newBs
                                    selectedAd = BsDateConverter.toAd(newBs)
                                } else {
                                    val newAd = AdDate(viewAdYear, viewAdMonth, day)
                                    selectedAd = newAd
                                    BsDateConverter.toBs(newAd)?.let { selectedBs = it }
                                }
                            }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(10.dp))

                // Action Row: Clear | Cancel | Use Date
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onClear) {
                        Text("Clear", color = MaterialTheme.colorScheme.error)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (activeCalendar == CalendarSystem.BS) {
                                    val ad = BsDateConverter.toAd(selectedBs)
                                    onConfirm(CalendarSystem.BS, ad, selectedBs)
                                } else {
                                    onConfirm(CalendarSystem.AD, selectedAd, BsDateConverter.toBs(selectedAd))
                                }
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Use Date")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarMonthGrid(
    activeCalendar: CalendarSystem,
    year: Int,
    month: Int,
    selectedBs: BsDate,
    selectedAd: AdDate,
    todayBs: BsDate,
    todayAd: AdDate,
    onSelectDay: (Int) -> Unit
) {
    val firstDow = remember(activeCalendar, year, month) {
        if (activeCalendar == CalendarSystem.BS) {
            BsDateConverter.firstDayOfWeekOfBsMonth(year, month)
        } else {
            BsDateConverter.firstDayOfWeekOfAdMonth(year, month)
        }
    }
    val daysCount = remember(activeCalendar, year, month) {
        if (activeCalendar == CalendarSystem.BS) {
            BsDateConverter.daysInBsMonth(year, month)
        } else {
            BsDateConverter.daysInAdMonth(year, month)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Weekday header row (Sun..Sat)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            BsDateConverter.weekdayShortLabels.forEachIndexed { col, label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (col == 6) NepalSaturdayAccent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Calendar cells (always 6 rows max so dialog height stays rock-steady)
        val totalCells = firstDow + daysCount
        val rows = ((totalCells + 6) / 7).coerceAtLeast(5)

        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                for (col in 0 until 7) {
                    val cellIndex = row * 7 + col
                    val day = cellIndex - firstDow + 1
                    if (day in 1..daysCount) {
                        val isSelected = if (activeCalendar == CalendarSystem.BS) {
                            selectedBs.year == year && selectedBs.month == month && selectedBs.day == day
                        } else {
                            selectedAd.year == year && selectedAd.month == month && selectedAd.day == day
                        }
                        val isToday = if (activeCalendar == CalendarSystem.BS) {
                            todayBs.year == year && todayBs.month == month && todayBs.day == day
                        } else {
                            todayAd.year == year && todayAd.month == month && todayAd.day == day
                        }
                        val isSaturday = col == 6

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.08f)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        else -> Color.Transparent
                                    }
                                )
                                .then(
                                    if (isToday && !isSelected) {
                                        Modifier.border(
                                            width = 1.5.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = CircleShape
                                        )
                                    } else Modifier
                                )
                                .clickable { onSelectDay(day) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day.toString(),
                                fontSize = 13.5.sp,
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    isSaturday -> NepalSaturdayAccent
                                    isToday -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    } else {
                        Spacer(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.08f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun YearSelectionGrid(
    years: List<Int>,
    selectedYear: Int,
    onSelectYear: (Int) -> Unit
) {
    val gridState = rememberLazyGridState()
    LaunchedEffect(selectedYear) {
        val targetIdx = years.indexOf(selectedYear).coerceAtLeast(0)
        gridState.scrollToItem((targetIdx - 6).coerceAtLeast(0))
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        state = gridState,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 220.dp, max = 260.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(years, key = { it }) { yr ->
            val isSelected = yr == selectedYear
            Surface(
                onClick = { onSelectYear(yr) },
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = yr.toString(),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
