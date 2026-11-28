package ua.kpi.powerquality.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ua.kpi.powerquality.data.repository.PowerQualityRepository

class PowerQualityViewModelFactory(
    private val repository: PowerQualityRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PowerQualityViewModel::class.java)) {
            return PowerQualityViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
