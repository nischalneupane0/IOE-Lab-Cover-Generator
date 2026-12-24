package com.ioe.labcover.util

import com.ioe.labcover.model.AdDate
import com.ioe.labcover.model.BsDate
import com.ioe.labcover.model.DateFormatStyle
import java.util.Calendar
import java.util.TimeZone

/**
 * Pure Kotlin Bikram Sambat (BS) <-> Gregorian (AD) calendar converter & calendar grid math.
 *
 * Uses the exact 1978-2099 BS month-length table and anchor (1978-01-01 BS = 1921-04-13 AD)
 * from nepali-date-converter 2.0.5 (Shubham Dhakal, MIT) as bundled in Cover App.html.
 *
 * Precomputes cumulative year-start day offsets for O(1) toAd() and O(log N) toBs() conversions,
 * and uses Howard Hinnant's timezone-free civil-day algorithm (API 24+ safe).
 */
object BsDateConverter {

    const val FIRST_BS_YEAR = 1978
    const val LAST_BS_YEAR = 2099

    val bsMonthNames: List<String> = listOf(
        "Baisakh", "Jestha", "Ashadh", "Shrawan", "Bhadra", "Ashwin",
        "Kartik", "Mangshir", "Poush", "Magh", "Falgun", "Chaitra"
    )

    val adMonthNames: List<String> = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private val adMonthShortNames: List<String> = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    val weekdayShortLabels: List<String> = listOf(
        "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"
    )

    private val bsMonthLengths: Array<IntArray> = arrayOf(
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 1978
        intArrayOf(31,31,32,32,31,30,30,29,30,29,30,30), // 1979
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 1980
        intArrayOf(31,31,31,32,31,31,29,30,30,29,30,30), // 1981
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 1982
        intArrayOf(31,31,32,32,31,30,30,29,30,29,30,30), // 1983
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 1984
        intArrayOf(31,31,31,32,31,31,29,30,30,29,30,30), // 1985
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 1986
        intArrayOf(31,32,31,32,31,30,30,29,30,29,30,30), // 1987
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 1988
        intArrayOf(31,31,31,32,31,31,30,29,30,29,30,30), // 1989
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 1990
        intArrayOf(31,32,31,32,31,30,30,29,30,29,30,30), // 1991
        intArrayOf(31,32,31,32,31,30,30,30,29,30,29,31), // 1992
        intArrayOf(31,31,31,32,31,31,30,29,30,29,30,30), // 1993
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 1994
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,30), // 1995
        intArrayOf(31,32,31,32,31,30,30,30,29,30,29,31), // 1996
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 1997
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 1998
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 1999
        intArrayOf(30,32,31,32,31,30,30,30,29,30,29,31), // 2000
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2001
        intArrayOf(31,31,32,32,31,30,30,29,30,29,30,30), // 2002
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 2003
        intArrayOf(30,32,31,32,31,30,30,30,29,30,29,31), // 2004
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2005
        intArrayOf(31,31,32,32,31,30,30,29,30,29,30,30), // 2006
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 2007
        intArrayOf(31,31,31,32,31,31,29,30,30,29,29,31), // 2008
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2009
        intArrayOf(31,31,32,32,31,30,30,29,30,29,30,30), // 2010
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 2011
        intArrayOf(31,31,31,32,31,31,29,30,30,29,30,30), // 2012
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2013
        intArrayOf(31,31,32,32,31,30,30,29,30,29,30,30), // 2014
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 2015
        intArrayOf(31,31,31,32,31,31,29,30,30,29,30,30), // 2016
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2017
        intArrayOf(31,32,31,32,31,30,30,29,30,29,30,30), // 2018
        intArrayOf(31,32,31,32,31,30,30,30,29,30,29,31), // 2019
        intArrayOf(31,31,31,32,31,31,30,29,30,29,30,30), // 2020
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2021
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,30), // 2022
        intArrayOf(31,32,31,32,31,30,30,30,29,30,29,31), // 2023
        intArrayOf(31,31,31,32,31,31,30,29,30,29,30,30), // 2024
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2025
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 2026
        intArrayOf(30,32,31,32,31,30,30,30,29,30,29,31), // 2027
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2028
        intArrayOf(31,31,32,31,32,30,30,29,30,29,30,30), // 2029
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 2030
        intArrayOf(30,32,31,32,31,30,30,30,29,30,29,31), // 2031
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2032
        intArrayOf(31,31,32,32,31,30,30,29,30,29,30,30), // 2033
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 2034
        intArrayOf(30,32,31,32,31,31,29,30,30,29,29,31), // 2035
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2036
        intArrayOf(31,31,32,32,31,30,30,29,30,29,30,30), // 2037
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 2038
        intArrayOf(31,31,31,32,31,31,29,30,30,29,30,30), // 2039
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2040
        intArrayOf(31,31,32,32,31,30,30,29,30,29,30,30), // 2041
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 2042
        intArrayOf(31,31,31,32,31,31,29,30,30,29,30,30), // 2043
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2044
        intArrayOf(31,32,31,32,31,30,30,29,30,29,30,30), // 2045
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 2046
        intArrayOf(31,31,31,32,31,31,30,29,30,29,30,30), // 2047
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2048
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,30), // 2049
        intArrayOf(31,32,31,32,31,30,30,30,29,30,29,31), // 2050
        intArrayOf(31,31,31,32,31,31,30,29,30,29,30,30), // 2051
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2052
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,30), // 2053
        intArrayOf(31,32,31,32,31,30,30,30,29,30,29,31), // 2054
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2055
        intArrayOf(31,31,32,31,32,30,30,29,30,29,30,30), // 2056
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 2057
        intArrayOf(30,32,31,32,31,30,30,30,29,30,29,31), // 2058
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2059
        intArrayOf(31,31,32,32,31,30,30,29,30,29,30,30), // 2060
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 2061
        intArrayOf(30,32,31,32,31,31,29,30,29,30,29,31), // 2062
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2063
        intArrayOf(31,31,32,32,31,30,30,29,30,29,30,30), // 2064
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 2065
        intArrayOf(31,31,31,32,31,31,29,30,30,29,29,31), // 2066
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2067
        intArrayOf(31,31,32,32,31,30,30,29,30,29,30,30), // 2068
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 2069
        intArrayOf(31,31,31,32,31,31,29,30,30,29,30,30), // 2070
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2071
        intArrayOf(31,32,31,32,31,30,30,29,30,29,30,30), // 2072
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 2073
        intArrayOf(31,31,31,32,31,31,30,29,30,29,30,30), // 2074
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2075
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,30), // 2076
        intArrayOf(31,32,31,32,31,30,30,30,29,30,29,31), // 2077
        intArrayOf(31,31,31,32,31,31,30,29,30,29,30,30), // 2078
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2079
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,30), // 2080
        intArrayOf(31,32,31,32,31,30,30,30,29,30,29,31), // 2081
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2082
        intArrayOf(31,31,32,31,31,31,30,29,30,29,30,30), // 2083
        intArrayOf(31,31,32,31,31,30,30,30,29,30,30,30), // 2084
        intArrayOf(31,32,31,32,30,31,30,30,29,30,30,30), // 2085
        intArrayOf(30,32,31,32,31,30,30,30,29,30,30,30), // 2086
        intArrayOf(31,31,32,31,31,31,30,30,29,30,30,30), // 2087
        intArrayOf(30,31,32,32,30,31,30,30,29,30,30,30), // 2088
        intArrayOf(30,32,31,32,31,30,30,30,29,30,30,30), // 2089
        intArrayOf(30,32,31,32,31,30,30,30,29,30,30,30), // 2090
        intArrayOf(31,31,32,31,31,31,30,30,29,30,30,30), // 2091
        intArrayOf(30,31,32,32,31,30,30,30,29,30,30,30), // 2092
        intArrayOf(30,32,31,32,31,30,30,30,29,30,30,30), // 2093
        intArrayOf(31,31,32,31,31,30,30,30,29,30,30,30), // 2094
        intArrayOf(31,31,32,31,31,31,30,29,30,30,30,30), // 2095
        intArrayOf(30,31,32,32,31,30,30,29,30,29,30,30), // 2096
        intArrayOf(31,32,31,32,31,30,30,30,29,30,30,30), // 2097
        intArrayOf(31,31,32,31,31,31,29,30,29,30,29,31), // 2098
        intArrayOf(31,32,31,32,31,30,30,30,29,29,30,31), // 2099
    )

    // Precomputed prefix sums: yearStartOffsets[i] = total days before (FIRST_BS_YEAR + i)-01-01 BS
    private val yearStartOffsets: IntArray = IntArray(bsMonthLengths.size + 1).also { offsets ->
        var acc = 0
        for (i in bsMonthLengths.indices) {
            offsets[i] = acc
            var yearDays = 0
            for (d in bsMonthLengths[i]) yearDays += d
            acc += yearDays
        }
        offsets[bsMonthLengths.size] = acc
    }

    private val totalBsDays: Int = yearStartOffsets.last()
    private val firstAdEpochDay: Int = daysFromCivil(1921, 4, 13)

    fun daysInBsMonth(year: Int, month: Int): Int {
        val idx = year - FIRST_BS_YEAR
        if (idx !in bsMonthLengths.indices || month !in 1..12) return 30
        return bsMonthLengths[idx][month - 1]
    }

    fun isAdLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysInAdMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isAdLeapYear(year)) 29 else 28
        else -> 30
    }

    /**
     * Converts a BS date (1978..2099) to its exact Gregorian (AD) date in O(1).
     */
    fun toAd(bs: BsDate): AdDate {
        val yearIdx = (bs.year - FIRST_BS_YEAR).coerceIn(0, bsMonthLengths.lastIndex)
        val monthIdx = (bs.month - 1).coerceIn(0, 11)
        val maxDay = bsMonthLengths[yearIdx][monthIdx]
        val clampedDay = bs.day.coerceIn(1, maxDay)

        var elapsed = yearStartOffsets[yearIdx] + (clampedDay - 1)
        val months = bsMonthLengths[yearIdx]
        for (m in 0 until monthIdx) {
            elapsed += months[m]
        }
        return civilFromDays(firstAdEpochDay + elapsed)
    }

    /**
     * Converts a Gregorian (AD) date to BS in O(log N), or null if outside 1978-2099 BS.
     */
    fun toBs(ad: AdDate): BsDate? {
        val remainingTotal = daysFromCivil(ad.year, ad.month, ad.day) - firstAdEpochDay
        if (remainingTotal < 0 || remainingTotal >= totalBsDays) return null

        // Binary search year index where yearStartOffsets[idx] <= remainingTotal < yearStartOffsets[idx + 1]
        var low = 0
        var high = bsMonthLengths.lastIndex
        while (low <= high) {
            val mid = (low + high) ushr 1
            val start = yearStartOffsets[mid]
            val end = yearStartOffsets[mid + 1]
            when {
                remainingTotal < start -> high = mid - 1
                remainingTotal >= end -> low = mid + 1
                else -> {
                    var rem = remainingTotal - start
                    val months = bsMonthLengths[mid]
                    for (m in 0 until 12) {
                        val len = months[m]
                        if (rem < len) {
                            return BsDate(FIRST_BS_YEAR + mid, m + 1, rem + 1)
                        }
                        rem -= len
                    }
                    return null
                }
            }
        }
        return null
    }

    /**
     * Returns day of week for an AD date: 0 = Sun, 1 = Mon, ..., 6 = Sat.
     */
    fun dayOfWeekAd(ad: AdDate): Int {
        val z = daysFromCivil(ad.year, ad.month, ad.day)
        return ((z + 4) % 7 + 7) % 7
    }

    /**
     * Returns day of week (0 = Sun .. 6 = Sat) for the 1st of the given AD month.
     */
    fun firstDayOfWeekOfAdMonth(year: Int, month: Int): Int =
        dayOfWeekAd(AdDate(year, month, 1))

    /**
     * Returns day of week (0 = Sun .. 6 = Sat) for the 1st of the given BS month.
     */
    fun firstDayOfWeekOfBsMonth(year: Int, month: Int): Int =
        dayOfWeekAd(toAd(BsDate(year, month, 1)))

    fun formatBs(bs: BsDate, style: DateFormatStyle = DateFormatStyle.LONG): String = when (style) {
        DateFormatStyle.LONG -> {
            val name = bsMonthNames.getOrElse(bs.month - 1) { bsMonthNames.first() }
            "$name ${bs.day}, ${bs.year}"
        }
        DateFormatStyle.SLASH -> "%04d/%02d/%02d".format(bs.year, bs.month, bs.day)
    }

    fun formatAd(ad: AdDate, style: DateFormatStyle = DateFormatStyle.LONG): String = when (style) {
        DateFormatStyle.LONG -> {
            val name = adMonthShortNames.getOrElse(ad.month - 1) { adMonthShortNames.first() }
            "$name ${ad.day}, ${ad.year}"
        }
        DateFormatStyle.SLASH -> "%04d/%02d/%02d".format(ad.year, ad.month, ad.day)
    }

    fun todayAdInKathmandu(): AdDate {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kathmandu"))
        return AdDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun todayBsInKathmandu(): BsDate =
        toBs(todayAdInKathmandu()) ?: BsDate(2083, 1, 1)

    // Howard Hinnant's civil-to-epoch-days algorithm (1970-01-01 = 0)
    internal fun daysFromCivil(y: Int, m: Int, d: Int): Int {
        val yr = y - if (m <= 2) 1 else 0
        val era = (if (yr >= 0) yr else yr - 399) / 400
        val yoe = yr - era * 400
        val mp = m + if (m > 2) -3 else 9
        val doy = (153 * mp + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    internal fun civilFromDays(z: Int): AdDate {
        val z2 = z + 719468
        val era = (if (z2 >= 0) z2 else z2 - 146096) / 146097
        val doe = z2 - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        var y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = mp + if (mp < 10) 3 else -9
        if (m <= 2) y += 1
        return AdDate(y, m, d)
    }
}
