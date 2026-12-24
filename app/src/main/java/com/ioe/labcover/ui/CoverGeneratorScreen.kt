package com.ioe.labcover.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ioe.labcover.model.CalendarSystem
import com.ioe.labcover.model.CoverFont
import com.ioe.labcover.model.CoverTemplate
import com.ioe.labcover.model.CoverUiState
import com.ioe.labcover.model.DateFormatStyle
import com.ioe.labcover.model.FontScalePresets
import com.ioe.labcover.model.FontScaleSection
import com.ioe.labcover.model.IoeCatalog
import com.ioe.labcover.model.SubmissionMode
import com.ioe.labcover.render.CoverRenderer
import com.ioe.labcover.render.PdfExportManager
import com.ioe.labcover.ui.components.BsAdDatePickerDialog
import com.ioe.labcover.ui.components.CoverPreviewPane
import com.ioe.labcover.ui.components.EditorSectionCard
import com.ioe.labcover.ui.components.FontScaleControlRow
import com.ioe.labcover.ui.components.StudioDropdownField
import com.ioe.labcover.ui.components.StudioTextField
import com.ioe.labcover.util.BsDateConverter
import com.ioe.labcover.viewmodel.CoverViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CoverGeneratorScreen(
    viewModel: CoverViewModel,
    renderer: CoverRenderer,
    emblem: Bitmap?,
    isDarkMode: Boolean = false,
    onToggleDarkMode: () -> Unit = {},
    onExitApp: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showDatePicker by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var compactTabIndex by remember { mutableIntStateOf(0) } // 0 = Editor, 1 = Live A4 Preview
    var hasOpenedPreview by remember { mutableStateOf(false) }
    var showMyCovers by remember { mutableStateOf(false) }

    if (showMyCovers) {
        MyCoversScreen(onBack = { showMyCovers = false })
        return
    }

    BackHandler(onBack = onExitApp)

    val handlePrint: () -> Unit = {
        // Keep a copy in My Covers, then open the print dialog
        scope.launch {
            withContext(Dispatchers.IO) {
                PdfExportManager.saveToDownloads(context, renderer, state, emblem)
            }.onFailure { err ->
                snackbarHostState.showSnackbar("Could not save to My Covers: ${err.message}")
            }
        }
        PdfExportManager.printCover(context, renderer, state, emblem)
            .onFailure { err ->
                scope.launch { snackbarHostState.showSnackbar("Print failed: ${err.message}") }
            }
    }

    val handleSavePdf: () -> Unit = {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                PdfExportManager.saveToDownloads(context, renderer, state, emblem)
            }
            result.onSuccess { msg ->
                val action = snackbarHostState.showSnackbar(msg, actionLabel = "View")
                if (action == SnackbarResult.ActionPerformed) showMyCovers = true
            }
                .onFailure { err -> snackbarHostState.showSnackbar("Save failed: ${err.message}") }
        }
    }

    val handleSharePdf: () -> Unit = {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                PdfExportManager.sharePdf(context, renderer, state, emblem)
            }
            result.onFailure { err ->
                snackbarHostState.showSnackbar("Share failed: ${err.message}")
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary,
                            shadowElevation = 2.dp
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier
                                    .padding(7.dp)
                                    .size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "IOE Lab Cover",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                actions = {
                    IconButton(onClick = onToggleDarkMode) {
                        Icon(
                            if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = if (isDarkMode) "Switch to light mode" else "Switch to dark mode"
                        )
                    }
                    IconButton(onClick = { showMyCovers = true }) {
                        Icon(Icons.Rounded.Folder, contentDescription = "My saved covers")
                    }
                    IconButton(onClick = { showResetConfirm = true }) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset to sample")
                    }
                }
            )
        },
        floatingActionButton = {
            val isKeyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
            val isWide = LocalConfiguration.current.screenWidthDp >= 720
            if (!isKeyboardOpen && (isWide || compactTabIndex == 1)) {
                ExtendedFloatingActionButton(
                    onClick = handlePrint,
                    shape = RoundedCornerShape(16.dp),
                    icon = { Icon(Icons.Rounded.Print, contentDescription = null) },
                    text = { Text("Print", fontWeight = FontWeight.SemiBold) },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 8.dp,
                        pressedElevation = 10.dp
                    )
                )
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            val isWideScreen = maxWidth >= 720.dp

            if (isWideScreen) {
                // Tablet / Landscape split studio workspace
                Row(modifier = Modifier.fillMaxSize()) {
                    EditorPanel(
                        state = state,
                        viewModel = viewModel,
                        onOpenDatePicker = { showDatePicker = true },
                        onSavePdf = handleSavePdf,
                        onSharePdf = handleSharePdf,
                        onResetClick = { showResetConfirm = true },
                        modifier = Modifier
                            .width(380.dp)
                            .fillMaxHeight()
                    )
                    CoverPreviewPane(
                        state = state,
                        renderer = renderer,
                        emblem = emblem,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            } else {
                // Phone layout: sleek Editor / Live Preview segmented switcher
                Column(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 2.dp
                    ) {
                        Column {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                            SingleChoiceSegmentedButtonRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                            SegmentedButton(
                                selected = compactTabIndex == 0,
                                onClick = { compactTabIndex = 0 },
                                shape = SegmentedButtonDefaults.itemShape(0, 2),
                                icon = {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            ) {
                                Text("Editor")
                            }
                            SegmentedButton(
                                selected = compactTabIndex == 1,
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    hasOpenedPreview = true
                                    compactTabIndex = 1
                                },
                                shape = SegmentedButtonDefaults.itemShape(1, 2),
                                icon = {
                                    Icon(
                                        Icons.Rounded.Visibility,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            ) {
                                Text("Live A4 Preview")
                            }
                        }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        val isPreview = compactTabIndex == 1

                        // Keep Editor composed so tab switching is instant and preserves scroll position
                        EditorPanel(
                            state = state,
                            viewModel = viewModel,
                            onOpenDatePicker = { showDatePicker = true },
                            onSavePdf = handleSavePdf,
                            onSharePdf = handleSharePdf,
                            onResetClick = { showResetConfirm = true },
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                                .zIndex(if (isPreview) 0f else 1f)
                                .graphicsLayer { alpha = if (isPreview) 0f else 1f }
                        )

                        if (isPreview) {
                            // Prevent unconsumed taps in Preview margins from hitting hidden Editor fields
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(0.5f)
                                    .pointerInput(Unit) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                awaitPointerEvent().changes.forEach { it.consume() }
                                            }
                                        }
                                    }
                            )
                        }

                        if (hasOpenedPreview || isPreview) {
                            CoverPreviewPane(
                                state = state,
                                renderer = renderer,
                                emblem = emblem,
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 12.dp,
                                    bottom = 84.dp
                                ),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(if (isPreview) 1f else 0f)
                                    .graphicsLayer { alpha = if (isPreview) 1f else 0f }
                            )
                        }
                    }
                }
            }
        }
    }

    // Proper interactive BS / AD monthly calendar picker dialog
    if (showDatePicker) {
        BsAdDatePickerDialog(
            initialDate = state.submissionDate,
            onDismiss = { showDatePicker = false },
            onClear = {
                viewModel.onDateCleared()
                showDatePicker = false
            },
            onConfirm = { cal, ad, bs ->
                viewModel.onDateSelected(cal, ad, bs)
                showDatePicker = false
            }
        )
    }

    // Reset confirmation dialog
    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset to Sample?") },
            text = { Text("This will restore all fields, font sizes, and submission date back to the default sample cover.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.onResetToSample()
                        showResetConfirm = false
                        scope.launch { snackbarHostState.showSnackbar("Reset to sample defaults") }
                    }
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun EditorPanel(
    state: CoverUiState,
    viewModel: CoverViewModel,
    onOpenDatePicker: () -> Unit,
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit,
    onResetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Layout & Typography Card
        EditorSectionCard(title = "Cover Setup & Font", icon = Icons.Rounded.Tune) {
            Text(
                text = "Submission mode",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SubmissionMode.entries.forEachIndexed { idx, mode ->
                    SegmentedButton(
                        selected = state.submissionMode == mode,
                        onClick = { viewModel.onSubmissionModeChange(mode) },
                        shape = SegmentedButtonDefaults.itemShape(idx, SubmissionMode.entries.size)
                    ) {
                        Text(mode.label)
                    }
                }
            }

            // Cover type only matters for individual submissions (group is always compiled)
            AnimatedVisibility(visible = !state.isGroup) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Cover type",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        CoverTemplate.entries.forEachIndexed { idx, tpl ->
                            SegmentedButton(
                                selected = state.effectiveTemplate == tpl,
                                onClick = { viewModel.onTemplateChange(tpl) },
                                shape = SegmentedButtonDefaults.itemShape(idx, CoverTemplate.entries.size)
                            ) {
                                Text(tpl.label)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            StudioDropdownField(
                label = "Cover font",
                selectedText = state.coverFont.displayName,
                options = CoverFont.entries.map { it.displayName },
                onSelect = { name ->
                    CoverFont.entries.firstOrNull { it.displayName == name }
                        ?.let(viewModel::onCoverFontChange)
                }
            )
        }

        // 2. Institution Card
        EditorSectionCard(title = "Institution", icon = Icons.Rounded.AccountBalance) {
            FontScaleControlRow(
                currentPercent = state.sectionScales[FontScaleSection.INSTITUTION] ?: FontScalePresets.DEFAULT,
                onSelectPercent = { viewModel.onSectionScaleChange(FontScaleSection.INSTITUTION, it) },
                onReset = { viewModel.onResetSectionScale(FontScaleSection.INSTITUTION) }
            )
            Spacer(Modifier.height(10.dp))
            StudioTextField(
                label = "University",
                value = state.university,
                onValueChange = viewModel::onUniversityChange
            )
            Spacer(Modifier.height(10.dp))
            StudioTextField(
                label = "Institute",
                value = state.institute,
                onValueChange = viewModel::onInstituteChange
            )
            Spacer(Modifier.height(10.dp))
            StudioDropdownField(
                label = "Campus",
                selectedText = state.campus,
                options = IoeCatalog.campuses,
                onSelect = viewModel::onCampusChange
            )
        }

        // 3. Lab Report & Interactive BS/AD Date Card
        EditorSectionCard(title = "Lab Report", icon = Icons.Rounded.Description) {
            FontScaleControlRow(
                label = "Report font size",
                currentPercent = state.sectionScales[FontScaleSection.REPORT] ?: FontScalePresets.DEFAULT,
                onSelectPercent = { viewModel.onSectionScaleChange(FontScaleSection.REPORT, it) },
                onReset = { viewModel.onResetSectionScale(FontScaleSection.REPORT) }
            )
            Spacer(Modifier.height(10.dp))
            StudioTextField(
                label = "Report heading",
                value = state.heading,
                onValueChange = viewModel::onHeadingChange
            )
            Spacer(Modifier.height(10.dp))
            StudioTextField(
                label = "Text after heading",
                value = state.headingConnector,
                onValueChange = viewModel::onHeadingConnectorChange,
                placeholder = "e.g., ON (leave empty to hide)"
            )
            Spacer(Modifier.height(10.dp))
            StudioTextField(
                label = "Lab report title",
                value = state.title,
                onValueChange = viewModel::onTitleChange,
                placeholder = "e.g., Study of Synchronous Buck Converter",
                singleLine = false
            )

            AnimatedVisibility(visible = !state.hideLabNumber) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    StudioTextField(
                        label = "Lab number",
                        value = state.labNumber,
                        onValueChange = viewModel::onLabNumberChange,
                        placeholder = "e.g., 1 (auto-formatted as 01)",
                        numeric = true
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))

            // Submission Date Trigger Card (opens full BS / AD monthly calendar)
            Text(
                text = "Submission date",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))

            val selectedDate = state.submissionDate
            val equivalentSubtext = remember(selectedDate, state.dateFormatStyle) {
                if (selectedDate == null) {
                    "Tap to open interactive BS & AD calendar"
                } else if (selectedDate.calendar == CalendarSystem.BS) {
                    "BS · Equivalent AD: ${BsDateConverter.formatAd(selectedDate.adDate, state.dateFormatStyle)}"
                } else {
                    val bs = BsDateConverter.toBs(selectedDate.adDate)
                    if (bs != null) "AD · Equivalent BS: ${BsDateConverter.formatBs(bs, state.dateFormatStyle)}"
                    else "Gregorian (AD)"
                }
            }

            Surface(
                onClick = onOpenDatePicker,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedDate?.formattedText ?: "Pick BS / AD Date",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selectedDate != null) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                        Text(
                            text = equivalentSubtext,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "Date format",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            val previewDateLabels = remember(selectedDate) {
                val activeCal = selectedDate?.calendar ?: CalendarSystem.BS
                val activeAd = selectedDate?.adDate ?: BsDateConverter.todayAdInKathmandu()
                DateFormatStyle.entries.map { style ->
                    when (activeCal) {
                        CalendarSystem.BS -> {
                            val bs = BsDateConverter.toBs(activeAd)
                            if (bs != null) BsDateConverter.formatBs(bs, style)
                            else BsDateConverter.formatAd(activeAd, style)
                        }
                        CalendarSystem.AD -> BsDateConverter.formatAd(activeAd, style)
                    }
                }
            }
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                DateFormatStyle.entries.forEachIndexed { idx, style ->
                    SegmentedButton(
                        selected = state.dateFormatStyle == style,
                        onClick = { viewModel.onDateFormatStyleChange(style) },
                        shape = SegmentedButtonDefaults.itemShape(idx, DateFormatStyle.entries.size)
                    ) {
                        Text(previewDateLabels[idx], fontSize = 12.sp)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            FontScaleControlRow(
                label = "Date font size",
                currentPercent = state.sectionScales[FontScaleSection.DATE] ?: FontScalePresets.DEFAULT,
                onSelectPercent = { viewModel.onSectionScaleChange(FontScaleSection.DATE, it) },
                onReset = { viewModel.onResetSectionScale(FontScaleSection.DATE) }
            )
        }

        // 4. Submitted By Card (Individual or Group)
        if (!state.isGroup) {
            EditorSectionCard(title = "Submitted By", icon = Icons.Rounded.Person) {
                FontScaleControlRow(
                    currentPercent = state.sectionScales[FontScaleSection.INDIVIDUAL_BY] ?: FontScalePresets.DEFAULT,
                    onSelectPercent = { viewModel.onSectionScaleChange(FontScaleSection.INDIVIDUAL_BY, it) },
                    onReset = { viewModel.onResetSectionScale(FontScaleSection.INDIVIDUAL_BY) }
                )
                Spacer(Modifier.height(10.dp))
                StudioTextField(
                    label = "Full name",
                    value = state.studentName,
                    onValueChange = viewModel::onStudentNameChange
                )
                Spacer(Modifier.height(10.dp))
                StudioTextField(
                    label = "Roll number",
                    value = state.rollNumber,
                    onValueChange = viewModel::onRollNumberChange,
                    capitalization = KeyboardCapitalization.Characters
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudioTextField(
                        label = "Section",
                        value = state.section,
                        onValueChange = viewModel::onSectionChange,
                        modifier = Modifier.weight(1f)
                    )
                    StudioTextField(
                        label = "Subgroup",
                        value = state.subgroup,
                        onValueChange = viewModel::onSubgroupChange,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            EditorSectionCard(title = "Submitted By (Group)", icon = Icons.Rounded.Groups) {
                FontScaleControlRow(
                    currentPercent = state.sectionScales[FontScaleSection.GROUP_BY] ?: FontScalePresets.DEFAULT,
                    onSelectPercent = { viewModel.onSectionScaleChange(FontScaleSection.GROUP_BY, it) },
                    onReset = { viewModel.onResetSectionScale(FontScaleSection.GROUP_BY) }
                )
                Spacer(Modifier.height(10.dp))
                state.members.forEachIndexed { idx, member ->
                    if (idx > 0) Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioTextField(
                            label = "Member ${idx + 1} name",
                            value = member.name,
                            onValueChange = { viewModel.onMemberNameChange(idx, it) },
                            capitalization = KeyboardCapitalization.Words,
                            modifier = Modifier.weight(1.25f)
                        )
                        StudioTextField(
                            label = "Roll no.",
                            value = member.roll,
                            onValueChange = { viewModel.onMemberRollChange(idx, it) },
                            capitalization = KeyboardCapitalization.Characters,
                            modifier = Modifier.weight(0.95f)
                        )
                    }
                }
            }
        }

        // 5. Submitted To Card
        EditorSectionCard(title = "Submitted To", icon = Icons.Rounded.School) {
            FontScaleControlRow(
                currentPercent = state.sectionScales[FontScaleSection.TO] ?: FontScalePresets.DEFAULT,
                onSelectPercent = { viewModel.onSectionScaleChange(FontScaleSection.TO, it) },
                onReset = { viewModel.onResetSectionScale(FontScaleSection.TO) }
            )
            AnimatedVisibility(visible = state.isGroup) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    StudioTextField(
                        label = "Teacher's name",
                        value = state.teacherName,
                        onValueChange = viewModel::onTeacherNameChange,
                        placeholder = "e.g., Asst. Prof. ...",
                        capitalization = KeyboardCapitalization.Words
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            StudioDropdownField(
                label = "Department name",
                selectedText = state.department,
                placeholder = "Select a department",
                options = IoeCatalog.departmentsFor(state.campus),
                includeEmptyOption = true,
                emptyOptionLabel = "Select a department",
                onSelect = viewModel::onDepartmentChange
            )
        }

        // Bottom spacing so ExtendedFAB never overlaps the last buttons
        Spacer(Modifier.height(76.dp))
    }
}
