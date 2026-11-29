package com.thepoo7an.unimate

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.presentation.navigation.AppShellViewModel
import com.thepoo7an.unimate.presentation.navigation.UniMateNavHost
import com.thepoo7an.unimate.presentation.theme.UniMateTheme
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val appShellViewModel: AppShellViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val shellState by appShellViewModel.uiState.collectAsStateWithLifecycle()
            val baseContext = LocalContext.current
            val baseConfiguration = LocalConfiguration.current
            val (localizedConfig, localizedContext) = remember(
                baseContext,
                baseConfiguration,
                shellState.language
            ) {
                createLocalizedResourcesContext(baseContext, baseConfiguration, shellState.language)
            }
            val layoutDirection = if (shellState.language == AppLanguage.PERSIAN) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfig,
                LocalLayoutDirection provides layoutDirection
            ) {
                UniMateTheme(themeMode = shellState.themeMode) {
                    UniMateNavHost(
                        shellState = shellState,
                        onSelectLanguage = appShellViewModel::setLanguage,
                        onSelectCalendarType = appShellViewModel::setCalendarType,
                        onSelectThemeMode = appShellViewModel::setThemeMode
                    )
                }
            }
        }
    }

    /**
     * Wraps the Activity context instead of replacing LocalContext with a raw ConfigurationContext,
     * so Hilt's hiltViewModel() and Activity-based intents still resolve the host ComponentActivity.
     */
    private fun createLocalizedResourcesContext(
        baseContext: Context,
        baseConfiguration: Configuration,
        language: AppLanguage
    ): Pair<Configuration, Context> {
        val locale = Locale.forLanguageTag(language.tag)
        val config = Configuration(baseConfiguration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        val configContext = baseContext.createConfigurationContext(config)
        val wrappedContext = object : ContextWrapper(baseContext) {
            override fun getResources(): Resources = configContext.resources
        }
        return config to wrappedContext
    }
}
