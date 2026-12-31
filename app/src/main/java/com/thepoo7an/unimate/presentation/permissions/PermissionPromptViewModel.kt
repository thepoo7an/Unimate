package com.thepoo7an.unimate.presentation.permissions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.BuildConfig
import com.thepoo7an.unimate.data.preferences.PermissionPromptStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** True when the explanation was never shown (0) or the app version changed since it was shown. */
fun needsPermissionPrompt(lastPromptedVersionCode: Int, currentVersionCode: Int): Boolean =
    lastPromptedVersionCode != currentVersionCode

/**
 * Decides whether the permission explanation must be shown. `needsPrompt` is null while loading.
 * It is true on first run and after every app update (a new version code).
 */
@HiltViewModel
class PermissionPromptViewModel @Inject constructor(
    private val store: PermissionPromptStore
) : ViewModel() {

    private val _needsPrompt = MutableStateFlow<Boolean?>(null)
    val needsPrompt: StateFlow<Boolean?> = _needsPrompt

    init {
        viewModelScope.launch {
            val last = store.lastPromptedVersionCode.first()
            _needsPrompt.value = needsPermissionPrompt(last, BuildConfig.VERSION_CODE)
        }
    }

    fun onContinue() {
        _needsPrompt.value = false
        viewModelScope.launch { store.markPrompted(BuildConfig.VERSION_CODE) }
    }
}
