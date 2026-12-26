package np.com.patro.offline

import np.com.patro.offline.engine.BsCalendarEngine
import np.com.patro.offline.model.BsDate
import np.com.patro.offline.widget.MonthGrid
import org.junit.Assert.assertEquals
import org.junit.Test

class MonthGridTest {
    @Test fun everyDayAppearsOnceInTheRightWeekdayColumn() {
        for (year in BsCalendarEngine.MIN_BS_YEAR..BsCalendarEngine.MAX_BS_YEAR) {
            for (month in 1..12) {
                val start = BsDate(year, month, 1)
                val days = BsCalendarEngine.getDaysInBsMonth(year, month)
                val slots = MonthGrid.slots(start)
                assertEquals(42, slots.size)
                assertEquals((1..days).map { start.copy(day = it) }, slots.filterNotNull())
                slots.forEachIndexed { i, date ->
                    if (date != null) assertEquals(i % 7, BsCalendarEngine.weekdayIndex(date))
                }
            }
        }
    }

    @Test fun navigationWrapsYearsAndStopsAtDataLimits() {
        val index = MonthGrid.index(BsDate(2083, 12, 12))
        assertEquals(BsDate(2084, 1, 1), MonthGrid.first(index + 1))
        assertEquals(BsDate(1970, 1, 1), MonthGrid.first(-1))
        assertEquals(BsDate(2100, 12, 1), MonthGrid.first(Int.MAX_VALUE))
    }
}
