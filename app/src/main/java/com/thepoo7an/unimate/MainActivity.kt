package com.thepoo7an.unimate

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.presentation.importer.SharedImportIntentParser
import com.thepoo7an.unimate.presentation.importer.SharedImportPayload
import com.thepoo7an.unimate.presentation.navigation.AppShellViewModel
import com.thepoo7an.unimate.presentation.navigation.UniMateNavHost
import com.thepoo7an.unimate.presentation.onboarding.FullOnboardingScreen
import com.thepoo7an.unimate.presentation.onboarding.FullOnboardingViewModel
import com.thepoo7an.unimate.presentation.onboarding.OnboardingGateState
import com.thepoo7an.unimate.presentation.theme.UniMateTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Locale

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val appShellViewModel: AppShellViewModel by viewModels()
    private val onboardingViewModel: FullOnboardingViewModel by viewModels()
    private var pendingSharePayload by mutableStateOf<SharedImportPayload?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            handleIncomingShareIntent(intent)
        }
        splashScreen.setKeepOnScreenCondition {
            !appShellViewModel.isReady.value ||
                onboardingViewModel.uiState.value.gateState == OnboardingGateState.LOADING
        }
        splashScreen.setOnExitAnimationListener { splashViewProvider ->
            splashViewProvider.view.animate()
                .alpha(0f)
                .setDuration(220L)
                .withEndAction { splashViewProvider.remove() }
                .start()
        }
        enableEdgeToEdge()
        setContent {
            val shellState by appShellViewModel.uiState.collectAsStateWithLifecycle()
            val updateState by appShellViewModel.updateState.collectAsStateWithLifecycle()
            val newsUnreadCount by appShellViewModel.newsUnreadCount.collectAsStateWithLifecycle()
            val onboardingState by onboardingViewModel.uiState.collectAsStateWithLifecycle()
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
                    if (onboardingState.gateState == OnboardingGateState.REQUIRED) {
                        FullOnboardingScreen(
                            state = onboardingState,
                            language = shellState.language,
                            maxGrade = shellState.gradingRules.maxGrade,
                            onFullNameChanged = onboardingViewModel::onFullNameChanged,
                            onUniversityChanged = onboardingViewModel::onUniversityChanged,
                            onDegreeLevelSelected = onboardingViewModel::onDegreeLevelSelected,
                            onMajorQueryChanged = onboardingViewModel::onMajorQueryChanged,
                            onSelectCatalogMajor = onboardingViewModel::selectCatalogMajor,
                            onSelectCustomMajor = onboardingViewModel::selectCustomMajorMode,
                            onCustomMajorNameChanged = onboardingViewModel::onCustomMajorNameChanged,
                            onGoToStep1 = onboardingViewModel::goToStep1,
                            onBackToStep0 = onboardingViewModel::backToStep0,
                            onBackToStep1 = onboardingViewModel::backToStep1,
                            onSelectTerm = onboardingViewModel::selectTerm,
                            onToggleCurrentCourse = onboardingViewModel::toggleCurrentCourse,
                            onTogglePriorCoursePassed = onboardingViewModel::togglePriorCoursePassed,
                            onMarkAllPriorPassed = onboardingViewModel::markAllPriorTermsPassed,
                            onManualUnitsChanged = onboardingViewModel::onManualUnitsChanged,
                            onManualPassedUnitsChanged = onboardingViewModel::onManualPassedUnitsChanged,
                            onPriorGpaChanged = onboardingViewModel::onPriorGpaChanged,
                            onFinalTermChanged = onboardingViewModel::onFinalTermChanged,
                            onRunAnalysis = onboardingViewModel::runAnalysis,
                            onFinish = onboardingViewModel::finishAndEnterApp,
                            onScanRegistrationPhotos = onboardingViewModel::scanRegistrationPhotos,
                            onClearScannedRegistration = onboardingViewModel::clearScannedRegistration
                        )
                    } else if (onboardingState.gateState == OnboardingGateState.COMPLETED) {
                        UniMateNavHost(
                            shellState = shellState,
                            onSelectLanguage = appShellViewModel::setLanguage,
                            onSelectCalendarType = appShellViewModel::setCalendarType,
                            onSelectThemeMode = appShellViewModel::setThemeMode,
                            updateState = updateState,
                            newsUnreadCount = newsUnreadCount,
                            pendingShare = pendingSharePayload,
                            onShareConsumed = { pendingSharePayload = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(incoming: Intent?) {
        if (!SharedImportIntentParser.hasShareAction(incoming)) return
        lifecycleScope.launch {
            val extracted = SharedImportIntentParser.extract(this@MainActivity, incoming)
            if (extracted != null) {
                pendingSharePayload = extracted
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
