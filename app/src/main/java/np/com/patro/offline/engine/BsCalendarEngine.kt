package np.com.patro.offline.engine

import np.com.patro.offline.model.AdDate
import np.com.patro.offline.model.BsDate
import np.com.patro.offline.model.DateDiffResult
import kotlin.math.abs

/**
 * Pure-offline Bikram Sambat (BS) <-> Gregorian (AD) Calendar Engine.
 * Covers BS 1970..2100 (AD 1913-04-13 .. 2044-04-13) with Nepal Standard Time (UTC+05:45)
 * day-boundary resolution and zero dependency on java.time (runs natively on minSdk 24+).
 */
object BsCalendarEngine {

    const val MIN_BS_YEAR = 1970
    const val MAX_BS_YEAR = 2100

    // 1970-01-01 BS = 1913-04-13 AD (Sunday)
    private val ANCHOR_BS_1970_EPOCH_DAY = adToEpochDay(1913, 4, 13)

    // Nepal Standard Time is strictly UTC+05:45
    const val NST_OFFSET_MILLIS = (5L * 60L + 45L) * 60_000L
    const val DAY_MILLIS = 86_400_000L

    // Verified Nepali Surya Siddhanta BS month-day lengths (BS 1970..2100)
    private val BS_MONTH_DAYS: Map<Int, IntArray> = mapOf(
        1970 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        1971 to intArrayOf(31, 31, 32, 31, 32, 30, 30, 29, 30, 29, 30, 30),
        1972 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        1973 to intArrayOf(30, 32, 32, 31, 31, 30, 30, 30, 29, 30, 29, 31),
        1974 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        1975 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        1976 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        1977 to intArrayOf(31, 31, 32, 31, 31, 31, 29, 30, 29, 30, 29, 31),
        1978 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        1979 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        1980 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        1981 to intArrayOf(31, 31, 32, 31, 31, 31, 29, 30, 29, 30, 30, 30),
        1982 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        1983 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        1984 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        1985 to intArrayOf(31, 31, 32, 31, 31, 31, 29, 30, 29, 30, 30, 30),
        1986 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        1987 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        1988 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        1989 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        1990 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        1991 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        1992 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        1993 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        1994 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        1995 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        1996 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        1997 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        1998 to intArrayOf(31, 31, 32, 31, 32, 30, 30, 29, 30, 29, 30, 30),
        1999 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2000 to intArrayOf(30, 32, 32, 31, 31, 30, 30, 30, 29, 30, 29, 31),
        2001 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2002 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2003 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2004 to intArrayOf(30, 32, 32, 31, 31, 30, 30, 30, 29, 30, 29, 31),
        2005 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2006 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2007 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2008 to intArrayOf(31, 31, 32, 31, 31, 31, 29, 30, 29, 30, 30, 30),
        2009 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2010 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2011 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2012 to intArrayOf(31, 31, 32, 31, 31, 31, 29, 30, 29, 30, 30, 30),
        2013 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2014 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2015 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2016 to intArrayOf(31, 31, 32, 31, 31, 31, 29, 30, 29, 30, 30, 30),
        2017 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2018 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        2019 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2020 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2021 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2022 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        2023 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2024 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2025 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2026 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2027 to intArrayOf(30, 32, 32, 31, 31, 30, 30, 30, 29, 30, 29, 31),
        2028 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2029 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2030 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2031 to intArrayOf(30, 32, 32, 31, 31, 30, 30, 30, 29, 30, 29, 31),
        2032 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2033 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2034 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2035 to intArrayOf(31, 31, 32, 31, 31, 31, 29, 30, 29, 30, 29, 31),
        2036 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2037 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2038 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2039 to intArrayOf(31, 31, 32, 31, 31, 31, 29, 30, 29, 30, 30, 30),
        2040 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2041 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2042 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2043 to intArrayOf(31, 31, 32, 31, 31, 31, 29, 30, 29, 30, 30, 30),
        2044 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2045 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2046 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2047 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2048 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2049 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        2050 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2051 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2052 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2053 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        2054 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2055 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2056 to intArrayOf(31, 31, 32, 31, 32, 30, 30, 29, 30, 29, 30, 30),
        2057 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2058 to intArrayOf(30, 32, 32, 31, 31, 30, 30, 30, 29, 30, 29, 31),
        2059 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2060 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2061 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2062 to intArrayOf(30, 32, 32, 31, 31, 31, 29, 30, 29, 30, 29, 31),
        2063 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2064 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2065 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2066 to intArrayOf(31, 31, 32, 31, 31, 31, 29, 30, 29, 30, 30, 30),
        2067 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2068 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2069 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2070 to intArrayOf(31, 31, 32, 31, 31, 31, 29, 30, 29, 30, 30, 30),
        2071 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2072 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2073 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2074 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2075 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2076 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        2077 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2078 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2079 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2080 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        2081 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2082 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2083 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2084 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2085 to intArrayOf(30, 32, 32, 31, 31, 30, 30, 30, 29, 30, 29, 31),
        2086 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2087 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2088 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2089 to intArrayOf(30, 32, 32, 31, 31, 30, 30, 30, 29, 30, 29, 31),
        2090 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2091 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2092 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2093 to intArrayOf(31, 31, 32, 31, 31, 31, 29, 30, 29, 30, 29, 31),
        2094 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 29, 30, 30, 30),
        2095 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2096 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2097 to intArrayOf(31, 31, 32, 31, 31, 31, 29, 30, 29, 30, 30, 30),
        2098 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2099 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2100 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31)
    )

    // Precomputed start epochDay of each BS year 1970..2101 (index = year - 1970)
    private val YEAR_START_EPOCH_DAYS: LongArray = LongArray(MAX_BS_YEAR - MIN_BS_YEAR + 2).also { arr ->
        var cursor = ANCHOR_BS_1970_EPOCH_DAY
        arr[0] = cursor
        for (year in MIN_BS_YEAR..MAX_BS_YEAR) {
            val months = BS_MONTH_DAYS.getValue(year)
            var sum = 0
            for (d in months) sum += d
            cursor += sum.toLong()
            arr[year - MIN_BS_YEAR + 1] = cursor
        }
    }

    val MIN_AD_DATE: AdDate = epochDayToAd(YEAR_START_EPOCH_DAYS[0])
    val MAX_AD_DATE: AdDate = epochDayToAd(YEAR_START_EPOCH_DAYS[YEAR_START_EPOCH_DAYS.size - 1] - 1L)

    fun isAdLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun getDaysInAdMonth(year: Int, month: Int): Int {
        return when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isAdLeapYear(year)) 29 else 28
            else -> throw IllegalArgumentException("Invalid AD month: $month")
        }
    }

    fun isAdDateValid(year: Int, month: Int, day: Int): Boolean {
        if (month !in 1..12) return false
        val maxDay = getDaysInAdMonth(year, month)
        return day in 1..maxDay
    }

    fun getDaysInBsMonth(year: Int, month: Int): Int {
        val row = BS_MONTH_DAYS[year]
            ?: throw IllegalArgumentException("BS year out of supported range ($MIN_BS_YEAR..$MAX_BS_YEAR): $year")
        if (month !in 1..12) throw IllegalArgumentException("Invalid BS month: $month")
        return row[month - 1]
    }

    fun getDaysInBsYear(year: Int): Int {
        val row = BS_MONTH_DAYS[year]
            ?: throw IllegalArgumentException("BS year out of supported range ($MIN_BS_YEAR..$MAX_BS_YEAR): $year")
        return row.sum()
    }

    fun isBsDateValid(year: Int, month: Int, day: Int): Boolean {
        if (year !in MIN_BS_YEAR..MAX_BS_YEAR || month !in 1..12) return false
        return day in 1..getDaysInBsMonth(year, month)
    }

    fun adToEpochDay(ad: AdDate): Long = adToEpochDay(ad.year, ad.month, ad.day)

    fun adToEpochDay(year: Int, month: Int, day: Int): Long {
        require(isAdDateValid(year, month, day)) { "Invalid AD date: $year-$month-$day" }
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        val jdn = day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
        return jdn.toLong() - 2440588L
    }

    fun epochDayToAd(epochDay: Long): AdDate {
        val jdn = epochDay + 2440588L
        val a = jdn + 32044L
        val b = (4L * a + 3L) / 146097L
        val c = a - (146097L * b) / 4L
        val d = (4L * c + 3L) / 1461L
        val e = c - (1461L * d) / 4L
        val m = (5L * e + 2L) / 153L
        val day = (e - (153L * m + 2L) / 5L + 1L).toInt()
        val month = (m + 3L - 12L * (m / 10L)).toInt()
        val year = (100L * b + d - 4800L + (m / 10L)).toInt()
        return AdDate(year, month, day)
    }

    fun bsToEpochDay(bs: BsDate): Long {
        require(isBsDateValid(bs.year, bs.month, bs.day)) {
            "Invalid BS date: ${bs.year}-${bs.month}-${bs.day}"
        }
        var dayOffset = YEAR_START_EPOCH_DAYS[bs.year - MIN_BS_YEAR]
        val row = BS_MONTH_DAYS.getValue(bs.year)
        for (m in 0 until (bs.month - 1)) {
            dayOffset += row[m].toLong()
        }
        dayOffset += (bs.day - 1).toLong()
        return dayOffset
    }

    fun bsToAd(bs: BsDate): AdDate = epochDayToAd(bsToEpochDay(bs))

    fun epochDayToBs(epochDay: Long): BsDate {
        val minDay = YEAR_START_EPOCH_DAYS[0]
        val maxExclusive = YEAR_START_EPOCH_DAYS[YEAR_START_EPOCH_DAYS.size - 1]
        require(epochDay in minDay until maxExclusive) {
            "Date out of supported BS range ($MIN_BS_YEAR..$MAX_BS_YEAR): epochDay=$epochDay"
        }

        // Binary search for BS year
        var lo = 0
        var hi = MAX_BS_YEAR - MIN_BS_YEAR
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (YEAR_START_EPOCH_DAYS[mid] <= epochDay) {
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        val yearIndex = hi
        val bsYear = MIN_BS_YEAR + yearIndex
        var remaining = (epochDay - YEAR_START_EPOCH_DAYS[yearIndex]).toInt()
        val row = BS_MONTH_DAYS.getValue(bsYear)
        var bsMonth = 1
        while (bsMonth <= 12) {
            val daysInMonth = row[bsMonth - 1]
            if (remaining < daysInMonth) {
                return BsDate(bsYear, bsMonth, remaining + 1)
            }
            remaining -= daysInMonth
            bsMonth++
        }
        error("Unreachable BS month overflow for epochDay=$epochDay")
    }

    fun adToBs(ad: AdDate): BsDate = epochDayToBs(adToEpochDay(ad))

    /** Returns 0 = Sunday .. 6 = Saturday */
    fun weekdayIndexFromEpochDay(epochDay: Long): Int =
        (((epochDay + 4L) % 7L + 7L) % 7L).toInt()

    fun weekdayIndex(ad: AdDate): Int = weekdayIndexFromEpochDay(adToEpochDay(ad))

    fun weekdayIndex(bs: BsDate): Int = weekdayIndexFromEpochDay(bsToEpochDay(bs))

    fun addDays(bs: BsDate, deltaDays: Int): BsDate =
        epochDayToBs(bsToEpochDay(bs) + deltaDays.toLong())

    fun addDays(ad: AdDate, deltaDays: Int): AdDate =
        epochDayToAd(adToEpochDay(ad) + deltaDays.toLong())

    fun daysBetween(start: AdDate, end: AdDate): Long =
        adToEpochDay(end) - adToEpochDay(start)

    fun daysBetween(start: BsDate, end: BsDate): Long =
        bsToEpochDay(end) - bsToEpochDay(start)

    fun todayAdInNepal(nowMillis: Long = System.currentTimeMillis()): AdDate {
        val nstEpochDay = Math.floorDiv(nowMillis + NST_OFFSET_MILLIS, DAY_MILLIS)
        return epochDayToAd(nstEpochDay)
    }

    fun todayBsInNepal(nowMillis: Long = System.currentTimeMillis()): BsDate {
        val nstEpochDay = Math.floorDiv(nowMillis + NST_OFFSET_MILLIS, DAY_MILLIS)
        return epochDayToBs(nstEpochDay)
    }

    /**
     * Exact NST UTC epoch millis for a given AD date and NST time-of-day (hour, minute).
     */
    fun nepalDateTimeToUtcMillis(ad: AdDate, hour: Int, minute: Int): Long {
        val epochDay = adToEpochDay(ad)
        val nstMidnight = epochDay * DAY_MILLIS
        val timeOffset = (hour * 60L + minute) * 60_000L
        return nstMidnight + timeOffset - NST_OFFSET_MILLIS
    }

    fun calculateAdDifference(start: AdDate, end: AdDate): DateDiffResult {
        val totalDays = daysBetween(start, end)
        val isNeg = totalDays < 0
        val (from, to) = if (isNeg) end to start else start to end

        var years = to.year - from.year
        var months = to.month - from.month
        var days = to.day - from.day

        if (days < 0) {
            months -= 1
            val prevMonthYear = if (to.month == 1) to.year - 1 else to.year
            val prevMonth = if (to.month == 1) 12 else to.month - 1
            days += getDaysInAdMonth(prevMonthYear, prevMonth)
        }
        if (months < 0) {
            years -= 1
            months += 12
        }

        val absTotal = abs(totalDays)
        return DateDiffResult(
            years = years,
            months = months,
            days = days,
            totalDays = totalDays,
            totalWeeks = absTotal / 7L,
            remainingDays = absTotal % 7L,
            isNegative = isNeg
        )
    }

    fun calculateBsDifference(start: BsDate, end: BsDate): DateDiffResult {
        val totalDays = daysBetween(start, end)
        val isNeg = totalDays < 0
        val (from, to) = if (isNeg) end to start else start to end

        var years = to.year - from.year
        var months = to.month - from.month
        var days = to.day - from.day

        if (days < 0) {
            months -= 1
            val prevYear = if (to.month == 1) to.year - 1 else to.year
            val prevMonth = if (to.month == 1) 12 else to.month - 1
            val prevLen = if (prevYear >= MIN_BS_YEAR) getDaysInBsMonth(prevYear, prevMonth) else 30
            days += prevLen
        }
        if (months < 0) {
            years -= 1
            months += 12
        }

        val absTotal = abs(totalDays)
        return DateDiffResult(
            years = years,
            months = months,
            days = days,
            totalDays = totalDays,
            totalWeeks = absTotal / 7L,
            remainingDays = absTotal % 7L,
            isNegative = isNeg
        )
    }
}
