package np.com.patro.offline.widget

import np.com.patro.offline.engine.BsCalendarEngine
import np.com.patro.offline.model.BsDate

internal object MonthGrid {
    fun index(date: BsDate) = date.year * 12 + date.month - 1

    fun first(index: Int): BsDate {
        val safe = index.coerceIn(BsCalendarEngine.MIN_BS_YEAR * 12, BsCalendarEngine.MAX_BS_YEAR * 12 + 11)
        return BsDate(safe / 12, safe % 12 + 1, 1)
    }

    fun slots(month: BsDate): List<BsDate?> {
        val first = month.copy(day = 1)
        val offset = BsCalendarEngine.weekdayIndex(first)
        val days = BsCalendarEngine.getDaysInBsMonth(first.year, first.month)
        return List(42) { i ->
            val day = i - offset + 1
            if (day in 1..days) first.copy(day = day) else null
        }
    }
}
