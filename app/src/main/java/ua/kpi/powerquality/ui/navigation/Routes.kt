package ua.kpi.powerquality.ui.navigation

/** Іменовані маршрути Navigation Compose. */
object Routes {
    const val WELCOME = "welcome"
    const val AUTH = "auth"
    const val REGISTER = "register"
    const val DASHBOARD = "dashboard"
    const val HISTORY = "history"
    const val ENERGY_OBJECTS = "energy-objects"
    const val ARG_MEASUREMENT_ID = "measurementId"
    const val MEASUREMENT_FORM = "measurement?measurementId={$ARG_MEASUREMENT_ID}"

    fun measurementForm(id: Long? = null): String = "measurement?measurementId=${id ?: 0L}"
}
