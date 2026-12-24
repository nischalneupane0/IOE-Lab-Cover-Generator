package com.ioe.labcover.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.ioe.labcover.model.AdDate
import com.ioe.labcover.model.BsDate
import com.ioe.labcover.model.CalendarSystem
import com.ioe.labcover.model.CoverFont
import com.ioe.labcover.model.CoverTemplate
import com.ioe.labcover.model.CoverUiState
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
        updateAndPersist { state ->
            if (state.submissionMode == mode) return@updateAndPersist state
            val oldEffective = state.effectiveTemplate
            val newTemplate = if (mode == SubmissionMode.GROUP) {
                CoverTemplate.COMPILED
            } else {
                state.lastIndividualTemplate
            }
            val newHeading = if (state.heading.trim() == CoverTemplate.defaultHeadingFor(state.submissionMode, oldEffective)) {
                CoverTemplate.defaultHeadingFor(mode, newTemplate)
            } else {
                state.heading
            }
            state.copy(
                submissionMode = mode,
                template = newTemplate,
                heading = newHeading
            )
        }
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

    fun onDateSelected(calendar: CalendarSystem, adDate: AdDate, bsDate: BsDate?) {
        val formatted = when (calendar) {
            CalendarSystem.BS -> {
                val resolvedBs = bsDate ?: BsDateConverter.toBs(adDate)
                if (resolvedBs != null) BsDateConverter.formatBs(resolvedBs)
                else BsDateConverter.formatAd(adDate)
            }
            CalendarSystem.AD -> BsDateConverter.formatAd(adDate)
        }
        updateAndPersist {
            it.copy(
                submissionDate = SelectedSubmissionDate(
                    adDate = adDate,
                    calendar = calendar,
                    formattedText = formatted
                )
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
        updateAndPersist { it.copy(rollNumber = value.take(CoverUiState.MAX_ROLL)) }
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
            updated[index] = updated[index].copy(roll = value.take(CoverUiState.MAX_ROLL))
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
        updateAndPersist { state ->
            val updated = state.sectionScales.toMutableMap()
            updated[section] = percent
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
        preferences.clear()
        _uiState.value = CoverUiState()
    }
}
