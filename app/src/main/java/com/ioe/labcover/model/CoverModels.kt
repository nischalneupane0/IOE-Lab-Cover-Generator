package com.ioe.labcover.model

import androidx.compose.runtime.Immutable

enum class SubmissionMode(val label: String) {
    INDIVIDUAL("Individual"),
    GROUP("Group")
}

enum class CoverTemplate(val label: String, val defaultHeading: String) {
    SOLO("Solo", "A LAB REPORT"),
    COMPILED("Compiled", "A COMPILED LAB REPORT");

    companion object {
        /** Group covers default to plain "A LAB REPORT"; users can add "COMPILED" themselves. */
        const val GROUP_DEFAULT_HEADING = "A LAB REPORT"

        fun defaultHeadingFor(mode: SubmissionMode, template: CoverTemplate): String =
            if (mode == SubmissionMode.GROUP) GROUP_DEFAULT_HEADING else template.defaultHeading
    }
}

enum class CoverFont(val displayName: String, val isSerif: Boolean) {
    CAMBRIA("Cambria", true),
    TIMES_NEW_ROMAN("Times New Roman", true),
    GEORGIA("Georgia", true),
    ARIAL("Arial", false),
    CALIBRI("Calibri", false)
}

enum class FontScaleSection(val label: String) {
    INSTITUTION("Institution"),
    REPORT("Lab Report"),
    DATE("Date"),
    INDIVIDUAL_BY("Submitted By"),
    GROUP_BY("Group Members"),
    TO("Submitted To")
}

enum class CalendarSystem(val shortLabel: String, val fullLabel: String) {
    BS("BS", "Bikram Sambat (BS)"),
    AD("AD", "Gregorian (AD)")
}

enum class DateFormatStyle(val label: String) {
    LONG("Poush 9, 2083"),
    SLASH("2083/09/09")
}

@Immutable
data class GroupMember(
    val name: String = "",
    val roll: String = ""
) {
    fun formatted(): String {
        val cleanName = name.trim()
        val cleanRoll = roll.trim()
        return listOfNotNull(
            cleanName.takeIf { it.isNotEmpty() },
            cleanRoll.takeIf { it.isNotEmpty() }?.let { "($it)" }
        ).joinToString(" ")
    }
}

@Immutable
data class AdDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
)

@Immutable
data class BsDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..32
)

@Immutable
data class SelectedSubmissionDate(
    val adDate: AdDate,
    val calendar: CalendarSystem,
    val formattedText: String
)

object FontScalePresets {
    const val MIN = 50
    const val MAX = 150
    const val STEP = 5
    const val DEFAULT = 100
}

object IoeCatalog {
    val campuses: List<String> = listOf(
        // Constituent Campuses (5)
        "Pulchowk Campus",
        "Thapathali Campus",
        "Purwanchal Campus",
        "Pashchimanchal Campus",
        "Chitwan Engineering Campus",
        // Affiliated Colleges (10)
        "Advanced College of Engineering and Management",
        "Himalaya College of Engineering",
        "Janakpur Engineering College",
        "Kantipur Engineering College",
        "Kathford International College of Engineering and Management",
        "Kathmandu Engineering College",
        "Khwopa College of Engineering",
        "Lalitpur Engineering College",
        "National College of Engineering",
        "Sagarmatha Engineering College"
    )

    val departmentsByCampus: Map<String, List<String>> = mapOf(
        "Pulchowk Campus" to listOf(
            "Applied Sciences and Chemical Engineering",
            "Architecture",
            "Civil Engineering",
            "Electrical Engineering",
            "Electronics and Computer Engineering",
            "Mechanical and Aerospace Engineering"
        ),
        "Thapathali Campus" to listOf(
            "Applied Sciences",
            "Architecture",
            "Automobile and Mechanical Engineering",
            "Civil Engineering",
            "Electronics and Computer Engineering",
            "Industrial Engineering"
        ),
        "Purwanchal Campus" to listOf(
            "Agricultural Engineering",
            "Applied Sciences",
            "Architecture",
            "Civil Engineering",
            "Electrical Engineering",
            "Electronics and Computer Engineering",
            "Mechanical Engineering"
        ),
        "Pashchimanchal Campus" to listOf(
            "Applied Sciences",
            "Civil Engineering",
            "Electrical Engineering",
            "Electronics and Computer Engineering",
            "Geomatics Engineering",
            "Mechanical and Automobile Engineering"
        ),
        "Chitwan Engineering Campus" to listOf(
            "Architecture"
        ),
        "Advanced College of Engineering and Management" to listOf(
            "Applied Sciences",
            "Civil Engineering",
            "Computer Engineering",
            "Electrical Engineering",
            "Electronics and Communication Engineering"
        ),
        "Himalaya College of Engineering" to listOf(
            "Applied Sciences",
            "Architecture",
            "Civil Engineering",
            "Computer Engineering",
            "Electronics and Communication Engineering"
        ),
        "Janakpur Engineering College" to listOf(
            "Applied Sciences",
            "Civil Engineering",
            "Computer Engineering",
            "Electronics and Communication Engineering"
        ),
        "Kantipur Engineering College" to listOf(
            "Applied Sciences",
            "Civil Engineering",
            "Computer Engineering",
            "Electrical Engineering",
            "Electronics and Communication Engineering"
        ),
        "Kathford International College of Engineering and Management" to listOf(
            "Applied Sciences",
            "Civil Engineering",
            "Computer Engineering",
            "Electronics and Communication Engineering"
        ),
        "Kathmandu Engineering College" to listOf(
            "Applied Sciences",
            "Architecture",
            "Civil Engineering",
            "Computer Engineering",
            "Electrical Engineering",
            "Electronics and Communication Engineering"
        ),
        "Khwopa College of Engineering" to listOf(
            "Applied Sciences",
            "Civil Engineering",
            "Computer Engineering",
            "Electrical Engineering"
        ),
        "Lalitpur Engineering College" to listOf(
            "Applied Sciences",
            "Civil Engineering",
            "Computer Engineering"
        ),
        "National College of Engineering" to listOf(
            "Applied Sciences",
            "Civil Engineering",
            "Computer Engineering",
            "Electrical Engineering",
            "Electronics and Communication Engineering"
        ),
        "Sagarmatha Engineering College" to listOf(
            "Applied Sciences",
            "Civil Engineering",
            "Computer Engineering",
            "Electronics and Communication Engineering"
        )
    )

    fun departmentsFor(campus: String): List<String> =
        departmentsByCampus[campus] ?: emptyList()
}

@Immutable
data class CoverUiState(
    val submissionMode: SubmissionMode = SubmissionMode.INDIVIDUAL,
    val template: CoverTemplate = CoverTemplate.SOLO,
    val lastIndividualTemplate: CoverTemplate = CoverTemplate.SOLO,
    val coverFont: CoverFont = CoverFont.CAMBRIA,

    // Institution
    val university: String = "TRIBHUVAN UNIVERSITY",
    val institute: String = "INSTITUTE OF ENGINEERING",
    val campus: String = "Pulchowk Campus",

    // Lab report
    val heading: String = CoverTemplate.SOLO.defaultHeading,
    val headingConnector: String = "ON",
    val title: String = "",
    val labNumber: String = "",
    val submissionDate: SelectedSubmissionDate? = null,
    val dateFormatStyle: DateFormatStyle = DateFormatStyle.LONG,

    // Individual submitted by
    val studentName: String = "Nischal Neupane",
    val rollNumber: String = "079BEL053",
    val section: String = "CD",
    val subgroup: String = "C",

    // Group submitted by (4 members)
    val members: List<GroupMember> = listOf(
        GroupMember(name = "Nischal Neupane", roll = "079BEL053"),
        GroupMember(),
        GroupMember(),
        GroupMember()
    ),

    // Submitted to
    val teacherName: String = "",
    val department: String = "",

    // Per-section font size percentages (80, 90, 100, 105, 115)
    val sectionScales: Map<FontScaleSection, Int> = FontScaleSection.entries.associateWith {
        FontScalePresets.DEFAULT
    }
) {
    val isGroup: Boolean get() = submissionMode == SubmissionMode.GROUP
    val effectiveTemplate: CoverTemplate get() = if (isGroup) CoverTemplate.COMPILED else template
    val hideLabNumber: Boolean get() = isGroup || effectiveTemplate == CoverTemplate.COMPILED

    fun scaleFor(section: FontScaleSection): Float =
        (sectionScales[section] ?: FontScalePresets.DEFAULT) / 100f

    companion object {
        const val MAX_UNIVERSITY = 85
        const val MAX_INSTITUTE = 85
        const val MAX_HEADING = 65
        const val MAX_CONNECTOR = 20
        const val MAX_TITLE = 130
        const val MAX_LAB = 12
        const val MAX_NAME = 65
        const val MAX_ROLL = 32
        const val MAX_SECTION = 16
        const val MAX_SUBGROUP = 16
        const val MAX_TEACHER = 90
    }
}
