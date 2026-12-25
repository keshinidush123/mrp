package com.example

import android.app.Application
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AppDatabase
import com.example.data.repository.PdfRepository
import com.example.ui.navigation.PdfApp
import com.example.ui.theme.PdfReaderTheme
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    private lateinit var mainViewModel: MainViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = AppDatabase.getInstance(applicationContext)
        val repository = PdfRepository(applicationContext, db.pdfDao())
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel(applicationContext as Application, repository) as T
            }
        }
        mainViewModel = ViewModelProvider(this, factory)[MainViewModel::class.java]

        // Import incoming PDF if opened from another app
        handleIncomingPdfIntent(intent)

        setContent {
            val darkMode by mainViewModel.darkMode.collectAsStateWithLifecycle()
            PdfReaderTheme(darkTheme = darkMode) {
                PdfApp(viewModel = mainViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingPdfIntent(intent)
    }

    private fun handleIncomingPdfIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                mainViewModel.importFiles(listOf(uri))
            }
        }
    }
}
