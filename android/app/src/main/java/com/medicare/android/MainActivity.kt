package com.medicare.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.medicare.android.core.designsystem.MedicareTheme
import com.medicare.android.core.navigation.MedicareApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MedicareTheme { MedicareApp() } }
    }
}
