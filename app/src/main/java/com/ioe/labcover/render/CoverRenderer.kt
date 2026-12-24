package com.ioe.labcover.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.ioe.labcover.model.CoverFont
import com.ioe.labcover.model.CoverUiState
import com.ioe.labcover.model.FontScaleSection
import kotlin.math.max
import kotlin.math.min

/**
 * Pure Kotlin vector A4 cover renderer (595.32 x 841.92 PostScript points).
 *
 * Shared by both the live Jetpack Compose preview and native Android PdfDocument export,
 * ensuring 1:1 visual parity with Cover App.html and crisp vector typography in exported PDFs.
 *
 * Pre-allocates Paint and RectF instances to keep rendering GC-free during interactive updates.
 */
class CoverRenderer {

    private val bgPaint = Paint().apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val borderBlackPaint = Paint().apply {
        color = Color.BLACK
        style = Paint.Style.FILL
        isAntiAlias = false
    }

    private val linePaint = Paint().apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 2.25f
        isAntiAlias = true
    }

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.FILL
    }

    private val emblemRect = RectF(231.40f, 50.55f, 231.40f + 131.35f, 50.55f + 144.95f)

    private val typefaceCache: Map<CoverFont, Typeface> = CoverFont.entries.associateWith { font ->
        when (font) {
            CoverFont.CAMBRIA -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
            CoverFont.TIMES_NEW_ROMAN -> Typeface.create("times", Typeface.BOLD)
            CoverFont.GEORGIA -> Typeface.create("georgia", Typeface.BOLD)
            CoverFont.ARIAL -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            CoverFont.CALIBRI -> Typeface.create("sans-serif", Typeface.BOLD)
        }
    }

    /**
     * Renders the complete A4 cover page onto [canvas].
     * Caller should scale [canvas] so its logical coordinate space is 595.32 x 841.92 pt.
     */
    fun draw(canvas: Canvas, state: CoverUiState, emblem: Bitmap?) {
        // 1. Crisp pure white A4 paper background
        canvas.drawRect(0f, 0f, PAGE_WIDTH, PAGE_HEIGHT, bgPaint)

        // Configure font family
        textPaint.typeface = typefaceCache[state.coverFont] ?: Typeface.DEFAULT_BOLD

        val institutionScale = state.scaleFor(FontScaleSection.INSTITUTION)
        // Old 90% is the new 100% baseline for the Lab Report section
        val reportScale = state.scaleFor(FontScaleSection.REPORT) * 0.9f
        val dateScale = state.scaleFor(FontScaleSection.DATE)
        val individualByScale = state.scaleFor(FontScaleSection.INDIVIDUAL_BY)
        val groupByScale = state.scaleFor(FontScaleSection.GROUP_BY)
        val toScale = state.scaleFor(FontScaleSection.TO)

        // Pre-compute wrapped campus lines so long affiliated college names wrap cleanly instead of shrinking
        val campusFontSize = 20.04f * institutionScale
        val campusLineHeight = 25f * institutionScale
        val campusLines = wrapTitle(state.campus.trim().uppercase(), campusFontSize, maxWidth = 455f)
        val campusOffset = (campusLines.size - 1) * campusLineHeight

        // Pre-compute wrapped title lines so titleOffset is known for vertical lines & lower blocks
        val titleFontSize = 20.04f * reportScale
        val titleLineHeight = 23f * reportScale
        val titleLines = wrapTitle(state.title.trim(), titleFontSize, maxWidth = 475f)
        val titleOffset = (titleLines.size - 1) * titleLineHeight
        val combinedOffset = campusOffset + titleOffset

        // 2. Decorative vertical lines (Individual mode only)
        if (!state.isGroup) {
            val lineScale = 1f - max(0f, combinedOffset - 46f) / 167.25f
            canvas.save()
            canvas.translate(0f, 454.64f + combinedOffset)
            canvas.scale(1f, lineScale)
            canvas.translate(0f, -454.64f)
            canvas.drawLine(297.27f, 454.64f, 297.28f, 621.89f, linePaint)
            canvas.drawLine(268.40f, 475.98f, 268.40f, 591.61f, linePaint)
            canvas.drawLine(326.15f, 471.85f, 326.15f, 587.48f, linePaint)
            canvas.restore()
        }

        // 3. Classic IOE double border frame (exact SVG geometry)
        drawDoubleBorder(canvas)

        // 4. Tribhuvan University official emblem
        if (emblem != null && !emblem.isRecycled) {
            canvas.drawBitmap(emblem, null, emblemRect, bitmapPaint)
        }

        // 5. Institution Header (centered)
        drawFittedText(
            canvas,
            state.university.trim(),
            CENTER_X,
            229.82f,
            20.04f * institutionScale,
            455f,
            Paint.Align.CENTER
        )
        drawFittedText(
            canvas,
            state.institute.trim(),
            CENTER_X,
            258.26f,
            20.04f * institutionScale,
            455f,
            Paint.Align.CENTER
        )
        // Multi-line wrapped campus name (centered, un-shrunk)
        textPaint.textSize = campusFontSize
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textScaleX = 1f
        campusLines.forEachIndexed { index, line ->
            if (line.isNotEmpty()) {
                canvas.drawText(line, CENTER_X, 286.73f + index * campusLineHeight, textPaint)
            }
        }

        // 6. Report Heading, "ON", Title & Lab Marker
        drawFittedText(
            canvas,
            state.heading.trim(),
            CENTER_X,
            347.45f + campusOffset,
            24.00f * reportScale,
            455f,
            Paint.Align.CENTER
        )
        drawFittedText(
            canvas,
            state.headingConnector.trim(),
            CENTER_X,
            376.73f + campusOffset,
            20.04f * reportScale,
            455f,
            Paint.Align.CENTER
        )

        // Multi-line wrapped title
        textPaint.textSize = titleFontSize
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textScaleX = 1f
        titleLines.forEachIndexed { index, line ->
            if (line.isNotEmpty()) {
                canvas.drawText(line, CENTER_X, 408.00f + campusOffset + index * titleLineHeight, textPaint)
            }
        }

        // Lab marker (Individual + Solo only)
        if (!state.hideLabNumber) {
            val rawLab = state.labNumber.trim()
            val formattedLab = if (rawLab.length == 1 && rawLab[0] in '0'..'9') "0$rawLab" else rawLab
            val labText = if (formattedLab.isNotEmpty()) "(LAB - $formattedLab)" else "(LAB -     )"
            drawFittedText(
                canvas,
                labText,
                CENTER_X,
                436.61f + combinedOffset,
                18.00f * reportScale,
                205f,
                Paint.Align.CENTER
            )
        }

        val dateValue = state.submissionDate?.formattedText?.trim().orEmpty()

        // 7. Submitted By / To / Date block
        if (state.isGroup) {
            drawGroupFooter(
                canvas = canvas,
                state = state,
                titleOffset = combinedOffset,
                groupByScale = groupByScale,
                toScale = toScale,
                dateScale = dateScale,
                dateValue = dateValue
            )
        } else {
            drawIndividualFooter(
                canvas = canvas,
                state = state,
                titleOffset = combinedOffset,
                individualByScale = individualByScale,
                toScale = toScale,
                dateScale = dateScale,
                dateValue = dateValue
            )
        }
    }

    private fun drawDoubleBorder(canvas: Canvas) {
        // Outer black frame: x = 30.96..571.44, y = 24.00..818.04 (thickness = 3.0pt)
        canvas.drawRect(30.96f, 24.00f, 571.44f, 27.00f, borderBlackPaint)   // Top outer
        canvas.drawRect(30.96f, 815.04f, 571.44f, 818.04f, borderBlackPaint) // Bottom outer
        canvas.drawRect(30.96f, 24.00f, 33.96f, 818.04f, borderBlackPaint)   // Left outer
        canvas.drawRect(568.44f, 24.00f, 571.44f, 818.04f, borderBlackPaint) // Right outer

        // Inner black frame: x = 36.96..565.44, y = 30.00..812.04 (thickness = 3.0pt)
        canvas.drawRect(36.96f, 30.00f, 565.44f, 33.00f, borderBlackPaint)   // Top inner
        canvas.drawRect(36.96f, 809.04f, 565.44f, 812.04f, borderBlackPaint) // Bottom inner
        canvas.drawRect(36.96f, 30.00f, 39.96f, 812.04f, borderBlackPaint)   // Left inner
        canvas.drawRect(562.42f, 30.00f, 565.44f, 812.04f, borderBlackPaint) // Right inner
    }

    private fun drawIndividualFooter(
        canvas: Canvas,
        state: CoverUiState,
        titleOffset: Float,
        individualByScale: Float,
        toScale: Float,
        dateScale: Float,
        dateValue: String
    ) {
        val dateLine = if (dateValue.isNotEmpty()) "Submission Date: $dateValue" else "Submission Date:"
        drawFittedText(
            canvas,
            dateLine,
            69.624f,
            668.74f + min(titleOffset, 25f),
            14.04f * dateScale,
            445f,
            Paint.Align.LEFT
        )

        // Left column: Submitted By
        drawFittedText(
            canvas,
            "SUBMITTED BY:",
            70.224f,
            718.30f,
            15.96f * individualByScale,
            237f,
            Paint.Align.LEFT
        )
        drawFittedText(
            canvas,
            "Name: ${state.studentName.trim()}",
            70.224f,
            744.30f,
            14.04f * individualByScale,
            237f,
            Paint.Align.LEFT
        )
        drawFittedText(
            canvas,
            "Roll No.: ${state.rollNumber.trim()}",
            70.224f,
            765.50f,
            14.04f * individualByScale,
            237f,
            Paint.Align.LEFT
        )
        val sec = state.section.trim()
        val sub = state.subgroup.trim()
        val sectionLine = "Section: $sec" + if (sub.isNotEmpty()) " (Sub-Group : $sub)" else ""
        drawFittedText(
            canvas,
            sectionLine,
            70.224f,
            786.70f,
            14.04f * individualByScale,
            237f,
            Paint.Align.LEFT
        )

        // Right column: Submitted To (shifted right for balanced spacing in Solo & Compiled)
        drawFittedText(
            canvas,
            "SUBMITTED TO:",
            348f,
            718.30f,
            15.96f * toScale,
            196f,
            Paint.Align.LEFT
        )
        drawDepartment(
            canvas = canvas,
            department = state.department.trim(),
            x = 348f,
            startY = 744.30f,
            fontSize = 14.04f * toScale,
            maxWidth = 196f,
            align = Paint.Align.LEFT
        )
    }

    private fun drawGroupFooter(
        canvas: Canvas,
        state: CoverUiState,
        titleOffset: Float,
        groupByScale: Float,
        toScale: Float,
        dateScale: Float,
        dateValue: String
    ) {
        val activeMembers = state.members.map { it.formatted() }.filter { it.isNotEmpty() }
        // Keep SUBMITTED BY higher up for short titles, and push down if the title wraps longer
        val lastTitleLineY = 408.00f + titleOffset
        val submittedByY = max(474f, lastTitleLineY + 52f)
        val memberSpacing = max(22f, 22f * groupByScale)
        val firstMemberOffset = 28f

        drawFittedText(
            canvas,
            "SUBMITTED BY:",
            CENTER_X,
            submittedByY,
            15.96f * groupByScale,
            451f,
            Paint.Align.CENTER
        )

        activeMembers.forEachIndexed { idx, line ->
            drawFittedText(
                canvas,
                line,
                CENTER_X,
                submittedByY + firstMemberOffset + memberSpacing * idx,
                14.04f * groupByScale,
                451f,
                Paint.Align.CENTER
            )
        }

        val lastMemberY = if (activeMembers.isNotEmpty()) {
            submittedByY + firstMemberOffset + memberSpacing * (activeMembers.size - 1)
        } else {
            submittedByY
        }
        val submittedToY = max(566f, lastMemberY + 44f)
        val teacher = state.teacherName.trim()

        drawFittedText(
            canvas,
            "SUBMITTED TO:",
            CENTER_X,
            submittedToY,
            15.96f * toScale,
            451f,
            Paint.Align.CENTER
        )

        if (teacher.isNotEmpty()) {
            drawFittedText(
                canvas,
                teacher,
                CENTER_X,
                submittedToY + 28f,
                14.04f * toScale,
                451f,
                Paint.Align.CENTER
            )
        }

        drawDepartment(
            canvas = canvas,
            department = state.department.trim(),
            x = CENTER_X,
            startY = submittedToY + if (teacher.isNotEmpty()) 50f else 28f,
            fontSize = 14.04f * toScale,
            maxWidth = 445f,
            align = Paint.Align.CENTER
        )

        drawFittedText(
            canvas,
            "Submission Date:",
            CENTER_X,
            755f,
            14.04f * dateScale,
            445f,
            Paint.Align.CENTER
        )
        if (dateValue.isNotEmpty()) {
            drawFittedText(
                canvas,
                dateValue,
                CENTER_X,
                776.356f,
                14.04f * dateScale,
                445f,
                Paint.Align.CENTER
            )
        }
    }

    private fun drawFittedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        fontSize: Float,
        maxWidth: Float,
        align: Paint.Align
    ) {
        if (text.isEmpty()) return
        textPaint.textSize = fontSize
        textPaint.textAlign = align
        textPaint.textScaleX = 1f
        val measured = textPaint.measureText(text)
        if (measured > maxWidth && measured > 0f) {
            textPaint.textScaleX = maxWidth / measured
        }
        canvas.drawText(text, x, y, textPaint)
        textPaint.textScaleX = 1f
    }

    private fun wrapTitle(value: String, fontSize: Float, maxWidth: Float): List<String> {
        if (value.isEmpty()) return listOf("")
        textPaint.textSize = fontSize
        textPaint.textScaleX = 1f

        val lines = mutableListOf<String>()
        var currentLine = ""
        val words = value.split(WHITESPACE_REGEX)

        for (word in words) {
            val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
            if (textPaint.measureText(candidate) <= maxWidth) {
                currentLine = candidate
                continue
            }
            if (currentLine.isNotEmpty()) {
                lines.add(currentLine)
            }
            currentLine = ""
            // Character-level wrap for very long unbreakable words
            for (ch in word) {
                if (currentLine.isNotEmpty() && textPaint.measureText(currentLine + ch) > maxWidth) {
                    lines.add(currentLine)
                    currentLine = ""
                }
                currentLine += ch
            }
        }
        lines.add(currentLine)
        return lines
    }

    private fun drawDepartment(
        canvas: Canvas,
        department: String,
        x: Float,
        startY: Float,
        fontSize: Float,
        maxWidth: Float,
        align: Paint.Align
    ) {
        textPaint.textSize = fontSize
        textPaint.textAlign = align
        textPaint.textScaleX = 1f

        val fullText = if (department.isEmpty()) "Department of" else "Department of $department"
        val words = fullText.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = ""

        for (word in words) {
            val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
            if (currentLine.isNotEmpty() && textPaint.measureText(candidate) > maxWidth) {
                lines.add(currentLine)
                currentLine = word
            } else {
                currentLine = candidate
            }
        }
        lines.add(currentLine)

        lines.forEachIndexed { idx, line ->
            canvas.drawText(line, x, startY + idx * 21.356f, textPaint)
        }
    }

    companion object {
        const val PAGE_WIDTH = 595.32f
        const val PAGE_HEIGHT = 841.92f
        const val PDF_WIDTH_INT = 595
        const val PDF_HEIGHT_INT = 842
        private const val CENTER_X = 297.66f
        private val WHITESPACE_REGEX = Regex("\\s+")
    }
}
