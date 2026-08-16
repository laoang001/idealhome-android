package com.idealhome.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.idealhome.app.data.PreferenceStore
import com.idealhome.app.ui.MainScreen
import com.idealhome.app.ui.theme.IdealHomeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val prefs = remember { PreferenceStore(context) }
            val dark by prefs.darkTheme.collectAsStateWithLifecycle(initialValue = false)
            IdealHomeTheme(darkTheme = dark) {
                MainScreen()
            }
        }
    }
}
