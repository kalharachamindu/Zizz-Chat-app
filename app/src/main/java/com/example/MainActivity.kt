package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.repository.ChatRepository
import com.example.ui.navigation.ZizzNavHost
import com.example.ui.navigation.rememberWindowWidthClass
import com.example.ui.theme.ZizzTheme

class MainActivity : ComponentActivity() {

    private val repository by lazy { ChatRepository.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            ZizzTheme {
                val windowWidthClass = rememberWindowWidthClass()
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                ) {
                    ZizzNavHost(windowWidthClass = windowWidthClass)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val uid = repository.currentUserId
        if (uid != null) {
            repository.updateOnlineStatus(uid, true)
        }
    }

    override fun onStop() {
        super.onStop()
        val uid = repository.currentUserId
        if (uid != null) {
            repository.updateOnlineStatus(uid, false)
        }
    }
}
