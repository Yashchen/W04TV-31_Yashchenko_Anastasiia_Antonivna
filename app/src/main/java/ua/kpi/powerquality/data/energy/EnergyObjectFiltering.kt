package ua.kpi.powerquality.data.energy

/** Чиста функція фільтрації та сортування; її можна перевіряти незалежно від Compose UI. */
object EnergyObjectFiltering {
    fun apply(
        objects: List<EnergyObject>,
        query: String,
        typeFilter: EnergyObjectType,
        statusFilter: EnergyObjectStatusFilter,
        sort: EnergyObjectSort
    ): List<EnergyObject> {
        val normalizedQuery = query.trim().lowercase()
        val filtered = objects.filter { item ->
            val matchesQuery = normalizedQuery.isBlank() ||
                item.name.lowercase().contains(normalizedQuery) ||
                item.type.title.lowercase().contains(normalizedQuery) ||
                item.description.lowercase().contains(normalizedQuery)
            val matchesType = typeFilter == EnergyObjectType.ALL || item.type == typeFilter
            val matchesStatus = when (statusFilter) {
                EnergyObjectStatusFilter.ALL -> true
                EnergyObjectStatusFilter.GOOD -> item.qualityStatus == "GOOD"
                EnergyObjectStatusFilter.WARNING -> item.qualityStatus == "WARNING"
                EnergyObjectStatusFilter.CRITICAL -> item.qualityStatus == "CRITICAL"
            }
            matchesQuery && matchesType && matchesStatus
        }
        return when (sort) {
            EnergyObjectSort.NAME -> filtered.sortedBy { it.name.lowercase() }
            EnergyObjectSort.POWER_DESC -> filtered.sortedByDescending { it.activePowerKw }
            EnergyObjectSort.THD_DESC -> filtered.sortedByDescending { it.thdPercent }
            EnergyObjectSort.UPDATED_DESC -> filtered.sortedByDescending { it.updatedAt }
        }
    }
}
