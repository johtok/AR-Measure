package com.hanif.armeasurearea

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hanif.armeasurearea.ui.theme.ARMeasureAreaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ARMeasureAreaTheme {
                var centerMode by remember { mutableStateOf(true) }
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Column(Modifier.fillMaxSize().padding(innerPadding)) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = centerMode, onClick = { centerMode = true },
                                label = { Text("3D center") })
                            FilterChip(selected = !centerMode, onClick = { centerMode = false },
                                label = { Text("Distance / area") })
                        }
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            if (centerMode) CentroidScreen(this@MainActivity)
                            else DistanceScreen(PaddingValues(0.dp), this@MainActivity)
                        }
                    }
                }
            }
        }
    }
}
