package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.room.Room
import com.example.data.database.AppDatabase
import com.example.data.repository.AppRepository
import com.example.ui.components.BillMakerScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.BillViewModel
import com.example.ui.viewmodel.BillViewModelFactory

class MainActivity : ComponentActivity() {

    // Initialize Room Database, Repository, and ViewModel lazily
    private val database by lazy {
        Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "asan_bill_builder_db"
        )
        .fallbackToDestructiveMigration() // safe upgrade strategy for dev
        .build()
    }

    private val repository by lazy {
        AppRepository(database.productDao(), database.billDao())
    }

    private val viewModel: BillViewModel by viewModels {
        BillViewModelFactory(repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                BillMakerScreen(
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
