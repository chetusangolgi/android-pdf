package com.rickperuse.reader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.rickperuse.reader.ui.navigation.NavGraph
import com.rickperuse.reader.ui.theme.RickPeruseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RickPeruseTheme {
                NavGraph()
            }
        }
    }
}
