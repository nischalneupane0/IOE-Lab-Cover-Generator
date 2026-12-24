package com.ioe.labcover.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.ioe.labcover.model.AdDate
import com.ioe.labcover.model.BsDate
import com.ioe.labcover.model.CalendarSystem
import com.ioe.labcover.model.CoverFont
import com.ioe.labcover.model.CoverTemplate
import com.ioe.labcover.model.CoverUiState
import com.ioe.labcover.model.DateFormatStyle
import com.ioe.labcover.model.FontScalePresets
import com.ioe.labcover.model.FontScaleSection
import com.ioe.labcover.model.IoeCatalog
import com.ioe.labcover.model.SelectedSubmissionDate
import com.ioe.labcover.model.SubmissionMode
import com.ioe.labcover.util.BsDateConverter
import com.ioe.labcover.util.CoverPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CoverViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = CoverPreferences(application)

    private val _uiState = MutableStateFlow(preferences.load())
    val uiState: StateFlow<CoverUiState> = _uiState.asStateFlow()

    private fun updateAndPersist(transform: (CoverUiState) -> CoverUiState) {
        _uiState.update { current ->
            val updated = transform(current)
            preferences.save(updated)
            updated
        }
    }

    fun onSubmissionModeChange(mode: SubmissionMode) {
        val current = _uiState.value
        if (current.submissionMode == mode) return
        // Save the outgoing mode's draft separately, then load the target mode's own draft
        preferences.save(current, synchronous = true)
        val next = preferences.load(mode)
        preferences.saveActiveMode(mode)
        _uiState.value = next
    }

    fun onTemplateChange(newTemplate: CoverTemplate) {
        updateAndPersist { state ->
            if (state.isGroup && newTemplate == CoverTemplate.SOLO) return@updateAndPersist state
            val oldEffective = state.effectiveTemplate
            val newHeading = if (state.heading.trim() == oldEffective.defaultHeading) {
                newTemplate.defaultHeading
            } else {
                state.heading
            }
            state.copy(
                template = newTemplate,
                lastIndividualTemplate = if (!state.isGroup) newTemplate else state.lastIndividualTemplate,
                heading = newHeading
            )
        }
    }

    fun onCoverFontChange(font: CoverFont) {
        updateAndPersist { it.copy(coverFont = font) }
    }

    fun onUniversityChange(value: String) {
        updateAndPersist { it.copy(university = value.take(CoverUiState.MAX_UNIVERSITY)) }
    }

    fun onInstituteChange(value: String) {
        updateAndPersist { it.copy(institute = value.take(CoverUiState.MAX_INSTITUTE)) }
    }

    fun onCampusChange(newCampus: String) {
        updateAndPersist { state ->
            val options = IoeCatalog.departmentsFor(newCampus)
            val resolvedDepartment = when {
                state.department in options -> state.department
                options.size == 1 -> options.first()
                else -> ""
            }
            state.copy(
                campus = newCampus,
                department = resolvedDepartment
            )
        }
    }

    fun onHeadingChange(value: String) {
        updateAndPersist { it.copy(heading = value.take(CoverUiState.MAX_HEADING)) }
    }

    fun onHeadingConnectorChange(value: String) {
        updateAndPersist { it.copy(headingConnector = value.take(CoverUiState.MAX_CONNECTOR)) }
    }

    fun onTitleChange(value: String) {
        updateAndPersist { it.copy(title = value.take(CoverUiState.MAX_TITLE)) }
    }

    fun onLabNumberChange(value: String) {
        updateAndPersist { it.copy(labNumber = value.take(CoverUiState.MAX_LAB)) }
    }

    private fun formatSelectedDate(
        calendar: CalendarSystem,
        adDate: AdDate,
        bsDate: BsDate?,
        style: DateFormatStyle
    ): String = when (calendar) {
        CalendarSystem.BS -> {
            val resolvedBs = bsDate ?: BsDateConverter.toBs(adDate)
            if (resolvedBs != null) BsDateConverter.formatBs(resolvedBs, style)
            else BsDateConverter.formatAd(adDate, style)
        }
        CalendarSystem.AD -> BsDateConverter.formatAd(adDate, style)
    }

    fun onDateSelected(calendar: CalendarSystem, adDate: AdDate, bsDate: BsDate?) {
        updateAndPersist { state ->
            val formatted = formatSelectedDate(calendar, adDate, bsDate, state.dateFormatStyle)
            state.copy(
                submissionDate = SelectedSubmissionDate(
                    adDate = adDate,
                    calendar = calendar,
                    formattedText = formatted
                )
            )
        }
    }

    fun onDateFormatStyleChange(style: DateFormatStyle) {
        updateAndPersist { state ->
            val existing = state.submissionDate
            val updatedDate = existing?.copy(
                formattedText = formatSelectedDate(existing.calendar, existing.adDate, null, style)
            )
            state.copy(
                dateFormatStyle = style,
                submissionDate = updatedDate
            )
        }
    }

    fun onDateCleared() {
        updateAndPersist { it.copy(submissionDate = null) }
    }

    fun onStudentNameChange(value: String) {
        updateAndPersist { it.copy(studentName = value.take(CoverUiState.MAX_NAME)) }
    }

    fun onRollNumberChange(value: String) {
        updateAndPersist { it.copy(rollNumber = value.uppercase().take(CoverUiState.MAX_ROLL)) }
    }

    fun onSectionChange(value: String) {
        updateAndPersist { it.copy(section = value.take(CoverUiState.MAX_SECTION)) }
    }

    fun onSubgroupChange(value: String) {
        updateAndPersist { it.copy(subgroup = value.take(CoverUiState.MAX_SUBGROUP)) }
    }

    fun onMemberNameChange(index: Int, value: String) {
        updateAndPersist { state ->
            if (index !in state.members.indices) return@updateAndPersist state
            val updated = state.members.toMutableList()
            updated[index] = updated[index].copy(name = value.take(CoverUiState.MAX_NAME))
            state.copy(members = updated)
        }
    }

    fun onMemberRollChange(index: Int, value: String) {
        updateAndPersist { state ->
            if (index !in state.members.indices) return@updateAndPersist state
            val updated = state.members.toMutableList()
            updated[index] = updated[index].copy(roll = value.uppercase().take(CoverUiState.MAX_ROLL))
            state.copy(members = updated)
        }
    }

    fun onTeacherNameChange(value: String) {
        updateAndPersist { it.copy(teacherName = value.take(CoverUiState.MAX_TEACHER)) }
    }

    fun onDepartmentChange(value: String) {
        updateAndPersist { it.copy(department = value) }
    }

    fun onSectionScaleChange(section: FontScaleSection, percent: Int) {
        val clamped = percent.coerceIn(FontScalePresets.MIN, FontScalePresets.MAX)
        updateAndPersist { state ->
            val updated = state.sectionScales.toMutableMap()
            updated[section] = clamped
            state.copy(sectionScales = updated)
        }
    }

    fun onResetSectionScale(section: FontScaleSection) {
        onSectionScaleChange(section, FontScalePresets.DEFAULT)
    }

    fun flushPreferences() {
        preferences.save(_uiState.value, synchronous = true)
    }

    fun onResetToSample() {
        val mode = _uiState.value.submissionMode
        preferences.clear(mode)
        _uiState.value = preferences.defaultStateFor(mode)
    }
}
