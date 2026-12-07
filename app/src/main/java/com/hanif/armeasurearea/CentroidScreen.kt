package com.hanif.armeasurearea

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.google.ar.core.Config
import com.google.ar.core.HitResult
import com.google.ar.core.TrackingState
import com.hanif.armeasurearea.utils.Point3
import com.hanif.armeasurearea.utils.vertexCentroid
import com.hanif.armeasurearea.utils.createMarkerPointNode
import io.github.sceneview.ar.ARScene
import io.github.sceneview.ar.ARSceneView
import io.github.sceneview.ar.arcore.createAnchorOrNull
import io.github.sceneview.ar.arcore.isValid
import io.github.sceneview.ar.node.AnchorNode
import io.github.sceneview.ar.rememberARCameraNode
import io.github.sceneview.math.Position
import io.github.sceneview.node.CylinderNode
import io.github.sceneview.rememberCollisionSystem
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberView

private class Aim {
    var hit: HitResult? = null
}

@Composable
fun CentroidScreen(activity: MainActivity) {
    val engine = rememberEngine()
    val materialLoader = rememberMaterialLoader(engine)
    val modelLoader = rememberModelLoader(engine)
    val view = rememberView(engine)
    val collisionSystem = rememberCollisionSystem(view)
    val cameraNode = rememberARCameraNode(engine)
    val points = remember { mutableStateListOf<AnchorNode>() }
    val aim = remember { Aim() }
    var scene by remember { mutableStateOf<ARSceneView?>(null) }
    var canAdd by remember { mutableStateOf(false) }
    var allTracked by remember { mutableStateOf(false) }

    val pointer = remember(engine, materialLoader) {
        CylinderNode(engine = engine, radius = 0.009f, height = 0.004f,
            materialInstance = materialLoader.createColorInstance(Color.Red)).apply {
            isVisible = false
            isTouchable = false
        }
    }
    val center = remember(engine, materialLoader) {
        CylinderNode(engine = engine, radius = 0.025f, height = 0.025f,
            materialInstance = materialLoader.createColorInstance(Color.Green)).apply {
            isVisible = false
            isTouchable = false
        }
    }

    fun removeLast() {
        points.removeLastOrNull()?.let {
            it.anchor.detach()
            it.isVisible = false
        }
        center.isVisible = false
    }

    DisposableEffect(Unit) {
        onDispose { points.forEach { it.anchor.detach() } }
    }

    Box(Modifier.fillMaxSize()) {
        ARScene(
            activity = activity,
            modifier = Modifier.fillMaxSize(),
            childNodes = listOf(pointer, center) + points,
            engine = engine,
            view = view,
            modelLoader = modelLoader,
            collisionSystem = collisionSystem,
            cameraNode = cameraNode,
            planeRenderer = false,
            onViewCreated = { scene = this },
            onSessionPaused = {
                aim.hit = null
                canAdd = false
                pointer.isVisible = false
                center.isVisible = false
            },
            sessionConfiguration = { session, config ->
                config.updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
                config.planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
                config.depthMode = if (session.isDepthModeSupported(Config.DepthMode.AUTOMATIC))
                    Config.DepthMode.AUTOMATIC else Config.DepthMode.DISABLED
            },
            onSessionUpdated = { _, frame ->
                val tracking = frame.camera.trackingState == TrackingState.TRACKING
                aim.hit = if (tracking) scene?.let { ar ->
                    frame.hitTest(ar.width / 2f, ar.height / 2f).firstOrNull {
                        it.isValid(depthPoint = true, point = true)
                    }
                } else null
                canAdd = aim.hit != null
                pointer.isVisible = canAdd
                aim.hit?.hitPose?.let { pointer.position = Position(it.tx(), it.ty(), it.tz()) }

                allTracked = tracking && points.isNotEmpty() &&
                    points.all { it.anchor.trackingState == TrackingState.TRACKING }
                val centroid = if (allTracked) vertexCentroid(points.map {
                    val pose = it.anchor.pose
                    Point3(pose.tx(), pose.ty(), pose.tz())
                }) else null
                center.isVisible = centroid != null && points.size >= 2
                centroid?.let { center.position = Position(it.x, it.y, it.z) }
            }
        )

        Card(Modifier.align(Alignment.TopCenter).padding(12.dp)) {
            Text(
                when {
                    points.size >= 2 && allTracked -> "${points.size} points • Green = 3D center"
                    points.isNotEmpty() && !allTracked -> "Tracking lost — move slowly"
                    canAdd -> "${points.size} points • Aim at a corner and add"
                    else -> "Move slowly until a surface is detected"
                },
                Modifier.padding(12.dp)
            )
        }
        Text("+", Modifier.align(Alignment.Center), color = Color.White,
            style = MaterialTheme.typography.headlineMedium)
        Row(
            Modifier.align(Alignment.BottomCenter).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(enabled = points.isNotEmpty(), onClick = { removeLast() }) {
                Text("Undo")
            }
            Button(enabled = canAdd, onClick = {
                aim.hit?.createAnchorOrNull()?.let { anchor ->
                    points.add(createMarkerPointNode(engine, materialLoader, anchor))
                }
            }) { Text("Add point") }
            OutlinedButton(enabled = points.isNotEmpty(), onClick = {
                while (points.isNotEmpty()) removeLast()
            }) { Text("Clear") }
        }
    }
}
