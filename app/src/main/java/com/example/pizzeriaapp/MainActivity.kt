package com.example.pizzeriaapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.pizzeriaapp.ui.PizzeriaApp
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import androidx.activity.SystemBarStyle

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                android.graphics.Color.TRANSPARENT
            )
        )

        setContent {

            PizzeriaAppTheme {

                PizzeriaApp()
            }
        }
    }
}
