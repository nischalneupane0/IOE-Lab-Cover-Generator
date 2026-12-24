package com.ioe.labcover.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import com.ioe.labcover.model.AdDate
import com.ioe.labcover.model.CalendarSystem
import com.ioe.labcover.model.CoverFont
import com.ioe.labcover.model.CoverTemplate
import com.ioe.labcover.model.CoverUiState
import com.ioe.labcover.model.DateFormatStyle
import com.ioe.labcover.model.FontScalePresets
import com.ioe.labcover.model.FontScaleSection
import com.ioe.labcover.model.GroupMember
import com.ioe.labcover.model.IoeCatalog
import com.ioe.labcover.model.SelectedSubmissionDate
import com.ioe.labcover.model.SubmissionMode

/**
 * Lightweight SharedPreferences persistence keeping **separate drafts** for
 * Individual and Group submission modes so neither leaks into the other.
 */
class CoverPreferences(context: Context) {

    private val appContext = context.applicationContext
    private val metaPrefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val individualPrefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_INDIVIDUAL, Context.MODE_PRIVATE)
    private val groupPrefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_GROUP, Context.MODE_PRIVATE)

    init {
        migrateLegacyPrefsIfNeeded()
    }

    private fun prefsFor(mode: SubmissionMode): SharedPreferences =
        if (mode == SubmissionMode.GROUP) groupPrefs else individualPrefs

    /** One-time migration from the old single shared prefs file into its mode's separate store. */
    private fun migrateLegacyPrefsIfNeeded() {
        if (metaPrefs.getBoolean(KEY_MIGRATED_SEPARATE, false)) return
        if (metaPrefs.contains(KEY_UNIVERSITY)) {
            val legacyMode = runCatching {
                SubmissionMode.valueOf(metaPrefs.getString(KEY_SUBMISSION_MODE, SubmissionMode.INDIVIDUAL.name)!!)
            }.getOrDefault(SubmissionMode.INDIVIDUAL)
            val legacyState = readFromPrefs(metaPrefs, legacyMode)
            save(legacyState, synchronous = true)
            metaPrefs.edit().putString(KEY_ACTIVE_MODE, legacyMode.name).commit()
        }
        metaPrefs.edit().putBoolean(KEY_MIGRATED_SEPARATE, true).commit()
    }

    fun loadActiveMode(): SubmissionMode = runCatching {
        SubmissionMode.valueOf(metaPrefs.getString(KEY_ACTIVE_MODE, SubmissionMode.INDIVIDUAL.name)!!)
    }.getOrDefault(SubmissionMode.INDIVIDUAL)

    @SuppressLint("ApplySharedPref")
    fun saveActiveMode(mode: SubmissionMode, synchronous: Boolean = false) {
        val editor = metaPrefs.edit().putString(KEY_ACTIVE_MODE, mode.name)
        if (synchronous) editor.commit() else editor.apply()
    }

    fun defaultStateFor(mode: SubmissionMode): CoverUiState = if (mode == SubmissionMode.GROUP) {
        CoverUiState(
            submissionMode = SubmissionMode.GROUP,
            template = CoverTemplate.COMPILED,
            heading = CoverTemplate.GROUP_DEFAULT_HEADING
        )
    } else {
        CoverUiState(
            submissionMode = SubmissionMode.INDIVIDUAL,
            template = CoverTemplate.SOLO,
            heading = CoverTemplate.SOLO.defaultHeading
        )
    }

    fun load(mode: SubmissionMode = loadActiveMode()): CoverUiState {
        val store = prefsFor(mode)
        if (!store.contains(KEY_UNIVERSITY)) return defaultStateFor(mode)
        return readFromPrefs(store, mode)
    }

    private fun readFromPrefs(prefs: SharedPreferences, mode: SubmissionMode): CoverUiState {
        val defaultTemplate = if (mode == SubmissionMode.GROUP) CoverTemplate.COMPILED else CoverTemplate.SOLO
        val template = runCatching {
            CoverTemplate.valueOf(prefs.getString(KEY_TEMPLATE, defaultTemplate.name)!!)
        }.getOrDefault(defaultTemplate)

        val lastIndividual = runCatching {
            CoverTemplate.valueOf(prefs.getString(KEY_LAST_INDIV_TEMPLATE, CoverTemplate.SOLO.name)!!)
        }.getOrDefault(CoverTemplate.SOLO)

        val font = runCatching {
            CoverFont.valueOf(prefs.getString(KEY_FONT, CoverFont.CAMBRIA.name)!!)
        }.getOrDefault(CoverFont.CAMBRIA)

        val campus = prefs.getString(KEY_CAMPUS, IoeCatalog.campuses.first())
            ?.takeIf { it in IoeCatalog.departmentsByCampus }
            ?: IoeCatalog.campuses.first()

        val savedDept = prefs.getString(KEY_DEPARTMENT, "") ?: ""
        val validDept = if (savedDept in IoeCatalog.departmentsFor(campus)) savedDept else ""

        val members = (0 until 4).map { idx ->
            GroupMember(
                name = prefs.getString("member_name_$idx", if (idx == 0) "Nischal Neupane" else "") ?: "",
                roll = prefs.getString("member_roll_$idx", if (idx == 0) "079BEL053" else "") ?: ""
            )
        }

        val scales = FontScaleSection.entries.associateWith { section ->
            prefs.getInt("scale_${section.name}", FontScalePresets.DEFAULT)
                .coerceIn(FontScalePresets.MIN, FontScalePresets.MAX)
        }

        val dateFormatStyle = runCatching {
            DateFormatStyle.valueOf(prefs.getString(KEY_DATE_FORMAT_STYLE, DateFormatStyle.LONG.name)!!)
        }.getOrDefault(DateFormatStyle.LONG)

        val dateAdY = prefs.getInt(KEY_DATE_AD_Y, -1)
        val dateAdM = prefs.getInt(KEY_DATE_AD_M, -1)
        val dateAdD = prefs.getInt(KEY_DATE_AD_D, -1)
        val dateCal = prefs.getString(KEY_DATE_CAL, null)
        val dateText = prefs.getString(KEY_DATE_TEXT, null)
        val selectedDate = if (dateAdY > 0 && dateAdM in 1..12 && dateAdD in 1..31 && dateCal != null && !dateText.isNullOrBlank()) {
            runCatching {
                SelectedSubmissionDate(
                    adDate = AdDate(dateAdY, dateAdM, dateAdD),
                    calendar = CalendarSystem.valueOf(dateCal),
                    formattedText = dateText
                )
            }.getOrNull()
        } else null

        val defaultHeading = CoverTemplate.defaultHeadingFor(mode, template)
        val savedHeading = prefs.getString(KEY_HEADING, defaultHeading) ?: defaultHeading
        val resolvedHeading = if (mode == SubmissionMode.GROUP && savedHeading.trim() == CoverTemplate.COMPILED.defaultHeading) {
            CoverTemplate.GROUP_DEFAULT_HEADING
        } else {
            savedHeading
        }

        return CoverUiState(
            submissionMode = mode,
            template = if (mode == SubmissionMode.GROUP) CoverTemplate.COMPILED else template,
            lastIndividualTemplate = lastIndividual,
            coverFont = font,
            university = prefs.getString(KEY_UNIVERSITY, "TRIBHUVAN UNIVERSITY") ?: "TRIBHUVAN UNIVERSITY",
            institute = prefs.getString(KEY_INSTITUTE, "INSTITUTE OF ENGINEERING") ?: "INSTITUTE OF ENGINEERING",
            campus = campus,
            heading = resolvedHeading,
            headingConnector = prefs.getString(KEY_CONNECTOR, "ON") ?: "ON",
            title = prefs.getString(KEY_TITLE, "") ?: "",
            labNumber = prefs.getString(KEY_LAB_NUMBER, "") ?: "",
            submissionDate = selectedDate,
            dateFormatStyle = dateFormatStyle,
            studentName = prefs.getString(KEY_STUDENT_NAME, "Nischal Neupane") ?: "",
            rollNumber = prefs.getString(KEY_ROLL_NUMBER, "079BEL053") ?: "",
            section = prefs.getString(KEY_SECTION, "CD") ?: "",
            subgroup = prefs.getString(KEY_SUBGROUP, "C") ?: "",
            members = members,
            teacherName = prefs.getString(KEY_TEACHER, "") ?: "",
            department = validDept,
            sectionScales = scales
        )
    }

    @SuppressLint("ApplySharedPref")
    fun save(state: CoverUiState, synchronous: Boolean = false) {
        val store = prefsFor(state.submissionMode)
        val editor = store.edit().apply {
            putString(KEY_SUBMISSION_MODE, state.submissionMode.name)
            putString(KEY_TEMPLATE, state.template.name)
            putString(KEY_LAST_INDIV_TEMPLATE, state.lastIndividualTemplate.name)
            putString(KEY_FONT, state.coverFont.name)
            putString(KEY_UNIVERSITY, state.university)
            putString(KEY_INSTITUTE, state.institute)
            putString(KEY_CAMPUS, state.campus)
            putString(KEY_HEADING, state.heading)
            putString(KEY_CONNECTOR, state.headingConnector)
            putString(KEY_TITLE, state.title)
            putString(KEY_LAB_NUMBER, state.labNumber)
            putString(KEY_STUDENT_NAME, state.studentName)
            putString(KEY_ROLL_NUMBER, state.rollNumber)
            putString(KEY_SECTION, state.section)
            putString(KEY_SUBGROUP, state.subgroup)
            putString(KEY_TEACHER, state.teacherName)
            putString(KEY_DEPARTMENT, state.department)
            putString(KEY_DATE_FORMAT_STYLE, state.dateFormatStyle.name)

            state.members.forEachIndexed { idx, member ->
                putString("member_name_$idx", member.name)
                putString("member_roll_$idx", member.roll)
            }

            state.sectionScales.forEach { (section, scale) ->
                putInt("scale_${section.name}", scale)
            }

            val date = state.submissionDate
            if (date != null) {
                putInt(KEY_DATE_AD_Y, date.adDate.year)
                putInt(KEY_DATE_AD_M, date.adDate.month)
                putInt(KEY_DATE_AD_D, date.adDate.day)
                putString(KEY_DATE_CAL, date.calendar.name)
                putString(KEY_DATE_TEXT, date.formattedText)
            } else {
                remove(KEY_DATE_AD_Y)
                remove(KEY_DATE_AD_M)
                remove(KEY_DATE_AD_D)
                remove(KEY_DATE_CAL)
                remove(KEY_DATE_TEXT)
            }
        }
        if (synchronous) {
            editor.commit()
        } else {
            editor.apply()
        }
        saveActiveMode(state.submissionMode, synchronous = synchronous)
    }

    fun clear(mode: SubmissionMode) {
        prefsFor(mode).edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "ioe_lab_cover_prefs"
        private const val PREFS_INDIVIDUAL = "ioe_lab_cover_prefs_individual"
        private const val PREFS_GROUP = "ioe_lab_cover_prefs_group"
        private const val KEY_ACTIVE_MODE = "active_mode"
        private const val KEY_MIGRATED_SEPARATE = "migrated_separate_v1"
        private const val KEY_SUBMISSION_MODE = "submission_mode"
        private const val KEY_TEMPLATE = "template"
        private const val KEY_LAST_INDIV_TEMPLATE = "last_indiv_template"
        private const val KEY_FONT = "font"
        private const val KEY_UNIVERSITY = "university"
        private const val KEY_INSTITUTE = "institute"
        private const val KEY_CAMPUS = "campus"
        private const val KEY_HEADING = "heading"
        private const val KEY_CONNECTOR = "heading_connector"
        private const val KEY_TITLE = "title"
        private const val KEY_LAB_NUMBER = "lab_number"
        private const val KEY_STUDENT_NAME = "student_name"
        private const val KEY_ROLL_NUMBER = "roll_number"
        private const val KEY_SECTION = "section"
        private const val KEY_SUBGROUP = "subgroup"
        private const val KEY_TEACHER = "teacher"
        private const val KEY_DEPARTMENT = "department"
        private const val KEY_DATE_AD_Y = "date_ad_y"
        private const val KEY_DATE_AD_M = "date_ad_m"
        private const val KEY_DATE_AD_D = "date_ad_d"
        private const val KEY_DATE_CAL = "date_cal"
        private const val KEY_DATE_TEXT = "date_text"
        private const val KEY_DATE_FORMAT_STYLE = "date_format_style"
    }
}
