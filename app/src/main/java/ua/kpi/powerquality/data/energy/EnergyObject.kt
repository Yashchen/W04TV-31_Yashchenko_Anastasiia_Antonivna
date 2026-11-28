package ua.kpi.powerquality.data.energy

/** Типи об'єктів навчальної моделі електричної мережі. */
enum class EnergyObjectType(val title: String) {
    ALL("Усі типи"),
    SUBSTATION("Підстанція"),
    METERING_NODE("Вузол обліку"),
    POWER_LINE("Лінія живлення"),
    DISTRIBUTION_POINT("Розподільчий пункт"),
    TRANSFORMER("Трансформатор")
}

/** Фільтр за станом якості електроенергії. */
enum class EnergyObjectStatusFilter(val title: String) {
    ALL("Усі стани"),
    GOOD("У нормі"),
    WARNING("Потрібна увага"),
    CRITICAL("Відхилення")
}

/** Критерії сортування об'єктів. */
enum class EnergyObjectSort(val title: String) {
    NAME("За назвою"),
    POWER_DESC("Потужність: спочатку більша"),
    THD_DESC("THD: спочатку більший"),
    UPDATED_DESC("Спочатку оновлені")
}

/**
 * Демонстраційний енергетичний об'єкт варіанта 20.
 * Координати та показники в каталозі навчальні, вони не описують реальні підстанції.
 */
data class EnergyObject(
    val id: Long,
    val name: String,
    val type: EnergyObjectType,
    val description: String,
    val nominalVoltageKv: Double,
    val activePowerKw: Double,
    val thdPercent: Double,
    val qualityStatus: String,
    val latitude: Double,
    val longitude: Double,
    val updatedAt: Long
) {
    val statusTitle: String
        get() = when (qualityStatus) {
            "GOOD" -> "У нормі"
            "CRITICAL" -> "Відхилення"
            else -> "Потрібна увага"
        }
}

object EnergyObjectCatalog {
    /** Координати умовно згруповані навколо центральної частини Києва для демонстрації мапи. */
    private val referenceTime = System.currentTimeMillis()
    val demoObjects: List<EnergyObject> = listOf(
        EnergyObject(
            id = 1L,
            name = "Підстанція Центральна",
            type = EnergyObjectType.SUBSTATION,
            description = "Контроль напруги, частоти та гармонічних спотворень на головному вузлі мережі.",
            nominalVoltageKv = 10.0,
            activePowerKw = 96.2,
            thdPercent = 3.2,
            qualityStatus = "GOOD",
            latitude = 50.4501,
            longitude = 30.5234,
            updatedAt = referenceTime - 6L * 60 * 60 * 1000
        ),
        EnergyObject(
            id = 2L,
            name = "Вузол обліку №2",
            type = EnergyObjectType.METERING_NODE,
            description = "Вузол вимірювання параметрів напруги та коефіцієнта потужності.",
            nominalVoltageKv = 0.4,
            activePowerKw = 54.4,
            thdPercent = 6.1,
            qualityStatus = "WARNING",
            latitude = 50.4545,
            longitude = 30.5125,
            updatedAt = referenceTime - 5L * 60 * 60 * 1000
        ),
        EnergyObject(
            id = 3L,
            name = "Розподільчий пункт №3",
            type = EnergyObjectType.DISTRIBUTION_POINT,
            description = "Демонстраційний пункт розподілу з критичним рівнем THD.",
            nominalVoltageKv = 10.0,
            activePowerKw = 122.4,
            thdPercent = 9.2,
            qualityStatus = "CRITICAL",
            latitude = 50.4420,
            longitude = 30.5350,
            updatedAt = referenceTime - 4L * 60 * 60 * 1000
        ),
        EnergyObject(
            id = 4L,
            name = "Лінія живлення №4",
            type = EnergyObjectType.POWER_LINE,
            description = "Контроль якості електроенергії на відгалуженні низької напруги.",
            nominalVoltageKv = 0.4,
            activePowerKw = 43.6,
            thdPercent = 4.1,
            qualityStatus = "GOOD",
            latitude = 50.4610,
            longitude = 30.5260,
            updatedAt = referenceTime - 3L * 60 * 60 * 1000
        ),
        EnergyObject(
            id = 5L,
            name = "Вузол обліку №5",
            type = EnergyObjectType.METERING_NODE,
            description = "Вимірювальна точка з підвищеним рівнем гармонічних спотворень.",
            nominalVoltageKv = 0.4,
            activePowerKw = 28.2,
            thdPercent = 5.6,
            qualityStatus = "WARNING",
            latitude = 50.4450,
            longitude = 30.5060,
            updatedAt = referenceTime - 2L * 60 * 60 * 1000
        ),
        EnergyObject(
            id = 6L,
            name = "Трансформаторний вузол №6",
            type = EnergyObjectType.TRANSFORMER,
            description = "Контроль трансформаторного вузла та стабільності параметрів мережі.",
            nominalVoltageKv = 10.0,
            activePowerKw = 78.8,
            thdPercent = 2.8,
            qualityStatus = "GOOD",
            latitude = 50.4565,
            longitude = 30.5400,
            updatedAt = referenceTime - 60L * 60 * 1000
        ),
        EnergyObject(
            id = 7L,
            name = "Підстанція Південна",
            type = EnergyObjectType.SUBSTATION,
            description = "Демонстраційний об'єкт із відхиленням напруги та потребою перевірки.",
            nominalVoltageKv = 10.0,
            activePowerKw = 110.5,
            thdPercent = 7.4,
            qualityStatus = "WARNING",
            latitude = 50.4365,
            longitude = 30.5175,
            updatedAt = referenceTime
        )
    )
}
