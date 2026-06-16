package com.finsage.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.finsage.app.ui.navigation.NavGraph
import com.finsage.app.ui.theme.FinSageTheme
import com.finsage.app.viewmodel.AuthViewModel
import com.finsage.app.viewmodel.FinanceViewModel
import com.finsage.app.viewmodel.AiViewModel
import com.finsage.app.viewmodel.ViewModelFactory

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val app = application as FinSageApplication
        val factory = ViewModelFactory(app.authRepository, app.financeRepository)
        
        val authViewModel: AuthViewModel by viewModels { factory }
        val financeViewModel: FinanceViewModel by viewModels { factory }
        val aiViewModel: AiViewModel by viewModels { factory }

        setContent {
            FinSageTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    NavGraph(
                        navController = navController,
                        authViewModel = authViewModel,
                        financeViewModel = financeViewModel,
                        aiViewModel = aiViewModel
                    )
                }
            }
        }
    }
}
