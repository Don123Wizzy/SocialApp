package com.example.socialapp.feature_socialApp

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.socialapp.feature_socialApp.feature_settings.domain.use_case.GetThemeModeUseCase
import com.example.socialapp.feature_socialApp.feature_settings.presentation.ThemeApplier
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class MyApplicationHilt : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory // hiltWorkerFactory acts as a bridge between hilt and workManager
                                                  // A workManager create and build workers

    @Inject lateinit var getThemeModeUseCase: GetThemeModeUseCase

    override fun onCreate() {
        super.onCreate()   // Hilt fills the @Inject field here, so it must come first
        ThemeApplier.apply(getThemeModeUseCase())   // apply the saved theme before any screen opens
    }

    // we customize the workManager here
    //get() provides the customized configuration whenever workManagerConfiguration is accessed.
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()


}