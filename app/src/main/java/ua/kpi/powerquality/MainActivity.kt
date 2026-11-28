package ua.kpi.powerquality

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import ua.kpi.powerquality.data.local.PowerQualityDatabase
import ua.kpi.powerquality.data.local.TokenStorage
import ua.kpi.powerquality.data.network.NetworkConnectivityChecker
import ua.kpi.powerquality.data.remote.RemoteDataSource
import ua.kpi.powerquality.data.remote.RetrofitClient
import ua.kpi.powerquality.data.repository.PowerQualityRepository
import ua.kpi.powerquality.ui.PowerQualityApp
import ua.kpi.powerquality.ui.theme.PowerQualityTheme
import ua.kpi.powerquality.viewmodel.PowerQualityViewModel
import ua.kpi.powerquality.viewmodel.PowerQualityViewModelFactory

class MainActivity : ComponentActivity() {
    private val database by lazy { PowerQualityDatabase.getInstance(applicationContext) }
    private val tokenStorage by lazy { TokenStorage(applicationContext) }
    private val remoteDataSource by lazy {
        RemoteDataSource(RetrofitClient.createApi(tokenStorage))
    }
    private val repository by lazy {
        PowerQualityRepository(
            dao = database.powerQualityDao(),
            remoteDataSource = remoteDataSource,
            tokenStorage = tokenStorage,
            connectivityChecker = NetworkConnectivityChecker(applicationContext)
        )
    }
    private val powerQualityViewModel: PowerQualityViewModel by viewModels {
        PowerQualityViewModelFactory(repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PowerQualityTheme {
                PowerQualityApp(viewModel = powerQualityViewModel)
            }
        }
    }
}
