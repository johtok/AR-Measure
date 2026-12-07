package com.hanif.armeasurearea

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private val cameraGranted = mutableStateOf(false)
    private lateinit var imu: ImuCapture
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        cameraGranted.value = it
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        imu = ImuCapture(this)
        cameraGranted.value = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        setContent {
            MeasureScreen(this, cameraGranted.value, imu) {
                permission.launch(Manifest.permission.CAMERA)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        cameraGranted.value = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        imu.start()
    }

    override fun onPause() {
        imu.stop()
        super.onPause()
    }
}
