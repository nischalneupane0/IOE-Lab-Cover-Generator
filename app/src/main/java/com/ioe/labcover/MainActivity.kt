package com.ioe.labcover

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.ioe.labcover.render.CoverRenderer
import com.ioe.labcover.ui.CoverGeneratorScreen
import com.ioe.labcover.ui.theme.LabCoverTheme
import com.ioe.labcover.util.SavedCoversRepository
import com.ioe.labcover.viewmodel.CoverViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: CoverViewModel by viewModels()
    private val coverRenderer by lazy { CoverRenderer() }
    private var emblemBitmap: Bitmap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Decode TU emblem off the main thread so the first frame renders immediately
        val uiPrefs = getSharedPreferences(UI_PREFS, MODE_PRIVATE)

        setContent {
            // Light mode by default; user choice is persisted
            var darkMode by remember { mutableStateOf(uiPrefs.getBoolean(KEY_DARK_MODE, false)) }
            var emblem by remember { mutableStateOf(emblemBitmap) }

            LaunchedEffect(Unit) {
                if (emblem == null) {
                    val decoded = withContext(Dispatchers.IO) {
                        BitmapFactory.decodeResource(resources, R.drawable.tu_emblem)
                    }
                    emblemBitmap = decoded
                    emblem = decoded
                }
                // Warm the My Covers list & top thumbnails in the background
                withContext(Dispatchers.IO) {
                    SavedCoversRepository.preload(applicationContext)
                }
            }

            LaunchedEffect(darkMode) {
                val barStyle = if (darkMode) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            LabCoverTheme(darkTheme = darkMode) {
                val renderer = remember { coverRenderer }
                CoverGeneratorScreen(
                    viewModel = viewModel,
                    renderer = renderer,
                    emblem = emblem,
                    isDarkMode = darkMode,
                    onToggleDarkMode = {
                        darkMode = !darkMode
                        uiPrefs.edit().putBoolean(KEY_DARK_MODE, darkMode).apply()
                    },
                    onExitApp = {
                        // Exit straight to the home screen instead of revealing whatever app was underneath
                        viewModel.flushPreferences()
                        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                            addCategory(Intent.CATEGORY_HOME)
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        startActivity(homeIntent)
                        finish()
                    }
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        // Flush synchronously so edits survive immediately swiping the app from Recents
        viewModel.flushPreferences()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            emblemBitmap?.recycle()
            emblemBitmap = null
        }
    }

    private companion object {
        const val UI_PREFS = "ui_prefs"
        const val KEY_DARK_MODE = "dark_mode"
    }
}
