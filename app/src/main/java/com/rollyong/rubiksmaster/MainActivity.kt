package com.rollyong.rubiksmaster

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import com.rollyong.rubiksmaster.camera.CameraColorSampler
import com.rollyong.rubiksmaster.camera.CameraPreview
import com.rollyong.rubiksmaster.core.CubeFace
import com.rollyong.rubiksmaster.core.CubeSolver
import com.rollyong.rubiksmaster.core.CubeState
import com.rollyong.rubiksmaster.core.MoveStep
import com.rollyong.rubiksmaster.core.StickerColor
import com.rollyong.rubiksmaster.core.makeMoveSteps
import kotlinx.coroutines.launch
import java.io.File

private val AppBlack = Color(0xFF080A0D)
private val Panel = Color(0xFF14191F)
private val PanelAlt = Color(0xFF1B222B)
private val Accent = Color(0xFF62E6C5)
private val Muted = Color(0xFF9CA8B5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RubiksCubeMasterApp() }
    }
}

private enum class AppPage { HOME, EDITOR, CAMERA, SOLUTION, LEARN }

@Composable
private fun RubiksCubeMasterApp() {
    var page by remember { mutableStateOf(AppPage.HOME) }
    var cube by remember { mutableStateOf(CubeState.solved()) }
    var steps by remember { mutableStateOf<List<MoveStep>>(emptyList()) }
    var solutionError by remember { mutableStateOf<String?>(null) }
    var solving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Accent,
        onPrimary = AppBlack,
        background = AppBlack,
        surface = Panel,
        onSurface = Color(0xFFF4F7FA),
        secondary = Accent
    )) {
        Surface(modifier = Modifier.fillMaxSize(), color = AppBlack) {
            when (page) {
                AppPage.HOME -> HomeScreen(
                    onManual = { page = AppPage.EDITOR },
                    onCamera = { page = AppPage.CAMERA },
                    onLearn = { page = AppPage.LEARN }
                )
                AppPage.EDITOR -> EditorScreen(
                    cube = cube,
                    onBack = { page = AppPage.HOME },
                    onChange = { cube = it; solutionError = null },
                    onScan = { page = AppPage.CAMERA },
                    onSolve = {
                        solutionError = null
                        solving = true
                        scope.launch {
                            try {
                                val moves = CubeSolver.solve(cube)
                                steps = makeMoveSteps(moves)
                                page = AppPage.SOLUTION
                            } catch (exception: Exception) {
                                solutionError = exception.message ?: "Unable to solve this cube."
                            } finally {
                                solving = false
                            }
                        }
                    },
                    solving = solving,
                    error = solutionError
                )
                AppPage.CAMERA -> CameraScanScreen(
                    onBack = { page = AppPage.EDITOR },
                    onFaceCaptured = { face, colors ->
                        cube = cube.withScannedFace(face, colors)
                        solutionError = null
                    },
                    onDone = { page = AppPage.EDITOR }
                )
                AppPage.SOLUTION -> SolutionScreen(
                    steps = steps,
                    onBack = { page = AppPage.EDITOR },
                    onHome = { page = AppPage.HOME }
                )
                AppPage.LEARN -> LearnScreen(onBack = { page = AppPage.HOME })
            }
        }
    }
}

@Composable
private fun AppHeader(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                Text("‹", color = Accent, fontSize = 34.sp, modifier = Modifier.clickable(onClick = onBack).padding(end = 12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                if (subtitle != null) Text(subtitle, fontSize = 12.sp, color = Muted)
            }
            Text("3×3", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
private fun HomeScreen(onManual: () -> Unit, onCamera: () -> Unit, onLearn: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        AppHeader("RUBIK'S CUBE MASTER", "Scan it. Enter it. Solve it. Understand it.")
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(26.dp)) {
                    Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CubeLogo()
                        Spacer(Modifier.height(16.dp))
                        Text("Your cube, solved step by step.", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        Text("Get a real move sequence, then follow clear instructions one turn at a time.", color = Muted, textAlign = TextAlign.Center, fontSize = 13.sp)
                        Spacer(Modifier.height(18.dp))
                        Button(onClick = onManual, modifier = Modifier.fillMaxWidth().height(54.dp), colors = ButtonDefaults.buttonColors(containerColor = Accent), shape = RoundedCornerShape(16.dp)) {
                            Text("ENTER CUBE COLORS", color = AppBlack, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(9.dp))
                        OutlinedButton(onClick = onCamera, modifier = Modifier.fillMaxWidth().height(52.dp), border = BorderStroke(1.dp, Accent.copy(alpha = 0.7f)), shape = RoundedCornerShape(16.dp)) {
                            Text("SCAN WITH CAMERA", color = Accent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeatureCard("01", "Enter", "Tap the 54 stickers", Modifier.weight(1f))
                    FeatureCard("02", "Solve", "On-device solver", Modifier.weight(1f))
                    FeatureCard("03", "Learn", "One move at a time", Modifier.weight(1f))
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = PanelAlt), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().clickable(onClick = onLearn)) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("✦", color = Accent, fontSize = 28.sp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Learn the beginner method", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("Understand the cross, layers, and last layer.", color = Muted, fontSize = 12.sp)
                        }
                        Text("→", color = Accent, fontSize = 22.sp)
                    }
                }
            }
            item {
                Text("Works offline after setup", color = Muted, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun CubeLogo() {
    val colors = listOf(
        StickerColor.WHITE, StickerColor.RED, StickerColor.GREEN,
        StickerColor.BLUE, StickerColor.YELLOW, StickerColor.ORANGE,
        StickerColor.GREEN, StickerColor.WHITE, StickerColor.RED
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        for (r in 0..2) Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (c in 0..2) Box(Modifier.size(31.dp).clip(RoundedCornerShape(7.dp)).background(colors[r * 3 + c].asComposeColor()))
        }
    }
}

@Composable
private fun FeatureCard(number: String, title: String, detail: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = PanelAlt), shape = RoundedCornerShape(17.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(number, color = Accent, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(Modifier.height(3.dp))
            Text(detail, color = Muted, fontSize = 10.sp)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorScreen(
    cube: CubeState,
    onBack: () -> Unit,
    onChange: (CubeState) -> Unit,
    onScan: () -> Unit,
    onSolve: () -> Unit,
    solving: Boolean,
    error: String?
) {
    var selectedFace by remember { mutableStateOf(CubeFace.U) }
    var selectedColor by remember { mutableStateOf(StickerColor.WHITE) }
    Column(Modifier.fillMaxSize()) {
        AppHeader("Enter cube colors", "Follow the face order: U · R · F · D · L · B", onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("SELECT FACE", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    CubeFace.entries.forEach { face ->
                        val active = face == selectedFace
                        Surface(
                            color = if (active) Accent else PanelAlt,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.clickable { selectedFace = face }.padding(0.dp)
                        ) {
                            Text(face.name, color = if (active) AppBlack else Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                        }
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${selectedFace.title.uppercase()} FACE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Tap a sticker to paint it with the selected color.", color = Muted, fontSize = 11.sp)
                        Spacer(Modifier.height(14.dp))
                        for (row in 0..2) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (col in 0..2) {
                                    val index = row * 3 + col
                                    val sticker = cube.sticker(selectedFace, index)
                                    Box(
                                        Modifier.weight(1f).width(82.dp).aspectRatio(1f)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(sticker.asComposeColor())
                                            .clickable(enabled = index != 4) { onChange(cube.withSticker(selectedFace, index, selectedColor)) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (index == 4) Text("CENTER", color = Color.Black.copy(alpha = 0.72f), fontSize = 8.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                            if (row < 2) Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }
            item {
                Text("CHOOSE COLOR", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StickerColor.entries.forEach { color ->
                        val chosen = selectedColor == color
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { selectedColor = color }) {
                            Box(Modifier.size(39.dp).clip(CircleShape).background(color.asComposeColor()), contentAlignment = Alignment.Center) {
                                if (chosen) Text("✓", color = Color.Black, fontWeight = FontWeight.Black)
                            }
                            Text(color.label, color = if (chosen) Accent else Muted, fontSize = 9.sp)
                        }
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = PanelAlt), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text("Color count", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Every color must appear exactly 9 times. The center stickers are fixed.", color = Muted, fontSize = 11.sp)
                        Spacer(Modifier.height(8.dp))
                        StickerColor.entries.chunked(3).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                row.forEach { color ->
                                    Text("${color.label.take(1)} ${cube.count(color)}/9", color = if (cube.count(color) == 9) Accent else Color(0xFFFFB86B), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
            if (error != null) item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF3A1E23)), shape = RoundedCornerShape(14.dp)) {
                    Text(error, color = Color(0xFFFFB4AB), fontSize = 12.sp, modifier = Modifier.padding(14.dp))
                }
            }
            item {
                OutlinedButton(onClick = onScan, modifier = Modifier.fillMaxWidth().height(48.dp), border = BorderStroke(1.dp, Accent.copy(alpha = 0.7f))) {
                    Text("OPEN CAMERA SCANNER", color = Accent)
                }
            }
        }
        Surface(color = AppBlack, shadowElevation = 12.dp) {
            Button(
                onClick = onSolve,
                enabled = !solving && cube.validationErrors().isEmpty(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp).height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, disabledContainerColor = Color(0xFF39434D)),
                shape = RoundedCornerShape(15.dp)
            ) {
                Text(if (solving) "SOLVING..." else "SOLVE MY CUBE", color = AppBlack, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun faceOrientationHint(face: CubeFace): String = when (face) {
    CubeFace.U -> "UP face: Back edge at the TOP of the guide."
    CubeFace.R -> "RIGHT face: Front edge at the LEFT of the guide."
    CubeFace.F -> "FRONT face: Up edge at the TOP of the guide."
    CubeFace.D -> "DOWN face: Front edge at the TOP of the guide."
    CubeFace.L -> "LEFT face: Front edge at the RIGHT of the guide."
    CubeFace.B -> "BACK face: Right edge at the LEFT of the guide."
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CameraScanScreen(
    onBack: () -> Unit,
    onFaceCaptured: (CubeFace, List<StickerColor>) -> Unit,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    var hasPermission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasPermission = it }
    var currentFace by remember { mutableStateOf(CubeFace.U) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("Line up the cube face inside the 3×3 guide.") }
    var capturedFaces by remember { mutableStateOf(emptySet<CubeFace>()) }
    var capturing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA) }

    Column(Modifier.fillMaxSize()) {
        AppHeader("Camera scanner", "Capture each face, then review the colors", onBack)
        Column(Modifier.weight(1f).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("FACE TO CAPTURE", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                CubeFace.entries.forEach { face ->
                    val active = currentFace == face
                    val done = face in capturedFaces
                    Surface(color = if (active) Accent else PanelAlt, shape = RoundedCornerShape(10.dp), modifier = Modifier.clickable(enabled = !capturing) { currentFace = face }) {
                        Text(if (done) "✓ ${face.name}" else face.name, color = if (active) AppBlack else if (done) Accent else Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text(faceOrientationHint(currentFace), color = Accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text("Fill the 3×3 guide with one face. Keep the indicated edge aligned to the top or left of the guide. Avoid glare and shadows. Camera colors are estimates—review and correct them in Manual Input before solving.", color = Muted, fontSize = 12.sp)
            if (!hasPermission) {
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Camera permission is needed to scan stickers.", color = Color.White)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) { Text("GRANT CAMERA") }
                    }
                }
            } else {
                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(20.dp))) {
                    CameraPreview(
                        modifier = Modifier.fillMaxSize(),
                        onCaptureReady = { imageCapture = it },
                        onError = { cameraError = it }
                    )
                    Canvas(Modifier.fillMaxSize()) {
                        val side = minOf(size.width, size.height) * 0.84f
                        val left = (size.width - side) / 2f
                        val top = (size.height - side) / 2f
                        drawRect(Color.White.copy(alpha = 0.88f), topLeft = androidx.compose.ui.geometry.Offset(left, top), size = androidx.compose.ui.geometry.Size(side, side), style = Stroke(3.dp.toPx()))
                        for (i in 1..2) {
                            val x = left + side * i / 3f
                            val y = top + side * i / 3f
                            drawLine(Color.White.copy(alpha = 0.85f), androidx.compose.ui.geometry.Offset(x, top), androidx.compose.ui.geometry.Offset(x, top + side), 2.dp.toPx())
                            drawLine(Color.White.copy(alpha = 0.85f), androidx.compose.ui.geometry.Offset(left, y), androidx.compose.ui.geometry.Offset(left + side, y), 2.dp.toPx())
                        }
                    }
                }
            }
            Text(cameraError ?: message, color = if (cameraError == null) Muted else Color(0xFFFFB4AB), fontSize = 11.sp)
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) {
            Button(
                onClick = {
                    val capture = imageCapture
                    if (capture == null || capturing) return@Button
                    capturing = true
                    cameraError = null
                    val faceBeingCaptured = currentFace
                    val file = File(context.cacheDir, "rubik_face_${faceBeingCaptured.name}_${System.currentTimeMillis()}.jpg")
                    val options = ImageCapture.OutputFileOptions.Builder(file).build()
                    capture.takePicture(options, ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                            try {
                                val colors = CameraColorSampler.readFace(file)
                                onFaceCaptured(faceBeingCaptured, colors)
                                val updatedFaces = capturedFaces + faceBeingCaptured
                                capturedFaces = updatedFaces
                                message = "${faceBeingCaptured.title} face captured. Review and correct any colors in Manual Input."
                                val next = CubeFace.entries.firstOrNull { it !in updatedFaces }
                                if (next != null) currentFace = next
                                else message = "All six faces captured. Tap DONE, then review every sticker before solving."
                            } catch (exception: Exception) {
                                cameraError = exception.message ?: "Could not read the captured face."
                            } finally {
                                capturing = false
                                file.delete()
                            }
                        }
                        override fun onError(exception: ImageCaptureException) {
                            cameraError = exception.message ?: "Photo capture failed."
                            capturing = false
                            file.delete()
                        }
                    })
                },
                enabled = hasPermission && imageCapture != null && !capturing,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent),
                shape = RoundedCornerShape(15.dp)
            ) {
                Text(if (capturing) "CAPTURING..." else "CAPTURE ${currentFace.name} FACE", color = AppBlack, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
                Text("DONE · ${capturedFaces.size}/6 FACES", color = Accent)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SolutionScreen(steps: List<MoveStep>, onBack: () -> Unit, onHome: () -> Unit) {
    var current by remember { mutableStateOf(0) }
    val clipboard = LocalClipboardManager.current
    Column(Modifier.fillMaxSize()) {
        AppHeader("Your solution", "Follow each move in order", onBack)
        if (steps.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("✓", color = Accent, fontSize = 54.sp)
                Text("Your cube is already solved.", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(18.dp))
                Button(onClick = onHome) { Text("BACK TO HOME") }
            }
        } else {
            Column(Modifier.weight(1f).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                        Text("MOVE ${current + 1} OF ${steps.size}", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Text(steps[current].notation, color = Color.White, fontSize = 54.sp, fontWeight = FontWeight.Black)
                        Text(steps[current].instruction, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Text(steps[current].detail, color = Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            repeat(steps.size.coerceAtMost(40)) { index ->
                                Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(if (index <= current) Accent else Color(0xFF35404B)))
                            }
                        }
                    }
                }
                Text("ALL MOVES", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    steps.forEachIndexed { index, step ->
                        Surface(
                            color = if (index == current) Accent else PanelAlt,
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.clickable { current = index }
                        ) {
                            Text(step.notation, color = if (index == current) AppBlack else Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                        }
                    }
                }
                OutlinedButton(onClick = { clipboard.setText(androidx.compose.ui.text.AnnotatedString(steps.joinToString(" ") { it.notation })) }, modifier = Modifier.fillMaxWidth()) {
                    Text("COPY MOVE SEQUENCE", color = Accent)
                }
            }
            Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { current = (current - 1).coerceAtLeast(0) }, enabled = current > 0, modifier = Modifier.weight(1f).height(50.dp)) { Text("PREVIOUS") }
                Button(onClick = { current = (current + 1).coerceAtMost(steps.lastIndex) }, enabled = current < steps.lastIndex, modifier = Modifier.weight(1f).height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                    Text(if (current == steps.lastIndex) "FINISHED" else "NEXT MOVE", color = AppBlack, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun LearnScreen(onBack: () -> Unit) {
    val lessons = listOf(
        "1 · White cross" to "Place the four white edge pieces around the white center. Match the side color of each edge to its center too.",
        "2 · White corners" to "Insert the four white corner pieces so the complete first layer matches all four side centers.",
        "3 · Middle layer" to "Move the four non-yellow edge pieces into their matching slots between the first and last layers.",
        "4 · Yellow cross" to "Orient the four yellow edge stickers on the top face. The side colors may not match yet.",
        "5 · Yellow face" to "Turn the last-layer corners so all yellow stickers face upward.",
        "6 · Position corners" to "Move the last-layer corners into the correct locations, even if they are still twisted.",
        "7 · Position edges" to "Cycle the final edges until all six faces are solved."
    )
    Column(Modifier.fillMaxSize()) {
        AppHeader("Learn to solve", "The beginner layer-by-layer method", onBack)
        LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Text("A solving method is easier to learn when each stage has one goal. Work through these stages in order, and check that the side colors line up before moving on.", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                }
            }
            items(lessons.size) { index ->
                Card(colors = CardDefaults.cardColors(containerColor = PanelAlt), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(lessons[index].first, color = Accent, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(5.dp))
                        Text(lessons[index].second, color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
