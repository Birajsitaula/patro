package np.com.patro.offline.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import np.com.patro.offline.engine.BsCalendarEngine
import np.com.patro.offline.engine.EventRecurrenceEngine
import np.com.patro.offline.model.AdDate
import np.com.patro.offline.model.BsDate
import np.com.patro.offline.model.PersonalEvent
import np.com.patro.offline.model.ResolvedDayEvent
import java.io.File

class PersonalEventRepository(context: Context) {

    private val appContext = context.applicationContext
    private val storageFile = File(appContext.filesDir, "personal_events.json")
    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()
    private val lock = Any()

    fun getAllEvents(): List<PersonalEvent> = synchronized(lock) {
        if (!storageFile.exists()) return emptyList()
        return try {
            val json = storageFile.readText(Charsets.UTF_8)
            val type = object : TypeToken<List<PersonalEvent>>() {}.type
            gson.fromJson<List<PersonalEvent>>(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getEventById(id: String): PersonalEvent? =
        getAllEvents().firstOrNull { it.id == id }

    fun saveEvent(event: PersonalEvent): List<PersonalEvent> = synchronized(lock) {
        val current = getAllEvents().toMutableList()
        val idx = current.indexOfFirst { it.id == event.id }
        if (idx >= 0) {
            current[idx] = event
        } else {
            current.add(event)
        }
        persist(current)
        current
    }

    fun deleteEvent(eventId: String): List<PersonalEvent> = synchronized(lock) {
        val current = getAllEvents().filterNot { it.id == eventId }
        persist(current)
        current
    }

    fun getEventsForDate(bsDate: BsDate, adDate: AdDate): List<ResolvedDayEvent> {
        return getAllEvents().mapNotNull { ev ->
            EventRecurrenceEngine.resolveOnDate(ev, bsDate, adDate)
        }
    }

    fun getEventsInBsMonth(bsYear: Int, bsMonth: Int): Map<Int, List<ResolvedDayEvent>> {
        val all = getAllEvents()
        if (all.isEmpty()) return emptyMap()
        val daysInMonth = BsCalendarEngine.getDaysInBsMonth(bsYear, bsMonth)
        val result = mutableMapOf<Int, MutableList<ResolvedDayEvent>>()
        for (day in 1..daysInMonth) {
            val bs = BsDate(bsYear, bsMonth, day)
            val ad = BsCalendarEngine.bsToAd(bs)
            for (ev in all) {
                val resolved = EventRecurrenceEngine.resolveOnDate(ev, bs, ad)
                if (resolved != null) {
                    result.getOrPut(day) { mutableListOf() }.add(resolved)
                }
            }
        }
        return result
    }

    fun getUpcomingEvents(fromAdDate: AdDate, limit: Int = 50): List<Pair<PersonalEvent, AdDate>> {
        return getAllEvents()
            .mapNotNull { ev ->
                val nextAd = EventRecurrenceEngine.nextOccurrenceAdDate(ev, fromAdDate)
                if (nextAd != null) ev to nextAd else null
            }
            .sortedBy { BsCalendarEngine.adToEpochDay(it.second) }
            .take(limit)
    }

    private fun persist(events: List<PersonalEvent>) {
        val tmpFile = File(appContext.filesDir, "personal_events.json.tmp")
        tmpFile.writeText(gson.toJson(events), Charsets.UTF_8)
        if (!tmpFile.renameTo(storageFile)) {
            storageFile.writeText(gson.toJson(events), Charsets.UTF_8)
            tmpFile.delete()
        }
    }
}
