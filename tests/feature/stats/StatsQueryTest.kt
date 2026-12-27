package com.nebulousprime26.mileage_tracker.feature.stats

import android.app.Application
import android.os.Looper
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nebulousprime26.mileage_tracker.data.database.MileageDatabase
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class StatsQueryTest {
    @Test
    fun `count trip queries needed to populate both summaries`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val sizes = if (System.getenv("MILEAGE_STATS_BENCHMARK") == "1") listOf(100, 10_000) else listOf(100)
        for (size in sizes) {
            val queries = AtomicInteger()
            val db = Room.inMemoryDatabaseBuilder(app, MileageDatabase::class.java)
                .allowMainThreadQueries()
                .setQueryCallback({ sql, _ ->
                    if (sql.startsWith("SELECT * FROM trips ORDER BY", ignoreCase = true)) queries.incrementAndGet()
                }, Executor { it.run() })
                .build()
            val vm = StatsViewModel(app, db.tripDao())
            try {
                db.tripDao().insertAll(statsFixture(size))
                val year = async { vm.yearlyStats.first { it.isNotEmpty() }.sumOf { it.totalMileage } }
                val month = async { vm.monthlyStats.first { it.isNotEmpty() }.sumOf { it.totalMileage } }
                withTimeout(30_000) {
                    while (!year.isCompleted || !month.isCompleted) {
                        shadowOf(Looper.getMainLooper()).idle()
                        delay(1)
                    }
                }
                assertEquals(size * 5.0, year.await(), 0.0)
                assertEquals(size * 5.0, month.await(), 0.0)
                println("Stats: trips=$size tripSelects=${queries.get()}")
                assertEquals(2, queries.get())
            } finally {
                vm.viewModelScope.cancel()
                db.close()
            }
        }
    }
}
