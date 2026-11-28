package ua.kpi.powerquality.data.energy

import org.junit.Assert.assertEquals
import org.junit.Test

class EnergyObjectFilteringTest {
    @Test
    fun searchByNameReturnsMatchingObjects() {
        val result = EnergyObjectFiltering.apply(
            objects = EnergyObjectCatalog.demoObjects,
            query = "центральна",
            typeFilter = EnergyObjectType.ALL,
            statusFilter = EnergyObjectStatusFilter.ALL,
            sort = EnergyObjectSort.NAME
        )
        assertEquals(listOf("Підстанція Центральна"), result.map { it.name })
    }

    @Test
    fun combinedTypeAndStatusFiltersAreAppliedTogether() {
        val result = EnergyObjectFiltering.apply(
            objects = EnergyObjectCatalog.demoObjects,
            query = "",
            typeFilter = EnergyObjectType.METERING_NODE,
            statusFilter = EnergyObjectStatusFilter.WARNING,
            sort = EnergyObjectSort.NAME
        )
        assertEquals(listOf("Вузол обліку №2", "Вузол обліку №5"), result.map { it.name })
    }

    @Test
    fun powerSortPlacesHighestPowerFirst() {
        val result = EnergyObjectFiltering.apply(
            objects = EnergyObjectCatalog.demoObjects,
            query = "",
            typeFilter = EnergyObjectType.ALL,
            statusFilter = EnergyObjectStatusFilter.ALL,
            sort = EnergyObjectSort.POWER_DESC
        )
        assertEquals(122.4, result.first().activePowerKw, 0.0001)
    }
}
