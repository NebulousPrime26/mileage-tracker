package com.nebulousprime26.mileage_tracker.feature.stats

import com.nebulousprime26.mileage_tracker.data.database.Trip
import com.sun.management.ThreadMXBean
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import java.lang.management.ManagementFactory
import kotlin.test.assertEquals

internal fun statsFixture(size: Int) = List(size) { i ->
    val start = 1_600_000_000_000L + i * 7_200_000L
    Trip(
        id = i + 1L, startDate = start, endDate = start + 900_000L,
        startPostalCode = "1234", endPostalCode = "5678", licensePlate = "AB",
        startMileage = i * 5.0, endMileage = i * 5.0 + 5.0,
        isPrivate = i % 2 == 0, notes = "", isDraft = i % 9 == 0,
    )
}

class StatsBenchmarkTest {
    @Test
    @EnabledIfEnvironmentVariable(named = "MILEAGE_STATS_BENCHMARK", matches = "1")
    fun `report median calculation time and allocated bytes`() {
        val bean = ManagementFactory.getPlatformMXBean(ThreadMXBean::class.java)
        check(bean.isThreadAllocatedMemorySupported) { "Benchmark requires JVM thread allocation metrics" }
        bean.isThreadAllocatedMemoryEnabled = true
        for (size in listOf(100, 10_000)) {
            val trips = statsFixture(size)
            fun calculate(): Double {
                val yearKm = StatsCalculator.yearlyStats(trips).sumOf { it.totalMileage }
                val monthKm = StatsCalculator.monthlyStats(trips).sumOf { it.totalMileage }
                return yearKm + monthKm
            }
            repeat(5) { assertEquals(size * 10.0, calculate()) }
            val times = LongArray(9)
            val allocations = LongArray(9)
            for (i in times.indices) {
                val before = bean.currentThreadAllocatedBytes
                val start = System.nanoTime()
                val distance = calculate()
                times[i] = System.nanoTime() - start
                allocations[i] = bean.currentThreadAllocatedBytes - before
                assertEquals(size * 10.0, distance)
            }
            println("Stats: trips=$size medianNs=${times.sorted()[4]} medianBytes=${allocations.sorted()[4]}")
        }
    }
}
