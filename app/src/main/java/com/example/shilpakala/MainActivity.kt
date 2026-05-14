package com.example.shilpakala

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.shilpakala.ui.theme.ShilpaKalaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PREFS_NAME = "shilpakala_prefs"
private const val PREF_BACKGROUND_ID = "background_id"
private const val PREF_ASPECT_RATIO_ID = "aspect_ratio_id"

private enum class BackgroundType { SOLID, GRADIENT }

private data class BackgroundOption(
    val id: String,
    val name: String,
    val type: BackgroundType,
    val colors: List<Int>
)

private data class AspectRatioOption(
    val id: String,
    val name: String,
    val width: Int,
    val height: Int
)

private fun backgroundOptions(): List<BackgroundOption> = listOf(
    BackgroundOption("off_white", "Solid Off-White", BackgroundType.SOLID, listOf(0xFFF6F1E9.toInt())),
    BackgroundOption("soft_gray", "Soft Gray Gradient", BackgroundType.GRADIENT, listOf(0xFFF5F5F5.toInt(), 0xFFE0E0E0.toInt())),
    BackgroundOption("warm_beige", "Warm Beige Gradient", BackgroundType.GRADIENT, listOf(0xFFF7E9D7.toInt(), 0xFFEAD7C0.toInt())),
    BackgroundOption("dark_studio", "Dark Studio", BackgroundType.SOLID, listOf(0xFF2B2B2B.toInt()))
)

private fun aspectRatioOptions(): List<AspectRatioOption> = listOf(
    AspectRatioOption("original", "Original", 0, 0),
    AspectRatioOption("1_1", "1:1 (Square)", 1, 1),
    AspectRatioOption("4_5", "4:5 (Portrait)", 4, 5),
    AspectRatioOption("9_16", "9:16 (Full Portrait)", 9, 16)
)

private fun getBackgroundById(id: String): BackgroundOption =
    backgroundOptions().firstOrNull { it.id == id } ?: backgroundOptions().first()

private fun getAspectRatioById(id: String): AspectRatioOption =
    aspectRatioOptions().firstOrNull { it.id == id } ?: aspectRatioOptions().first()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShilpaKalaTheme {
                var currentScreen by remember { mutableStateOf("splash") }

                LaunchedEffect(Unit) {
                    delay(1500)
                    currentScreen = "home"
                }

                if (currentScreen == "splash") {
                    SplashScreen(modifier = Modifier.fillMaxSize())
                } else {
                    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                        MainScreen(
                            modifier = Modifier.padding(innerPadding),
                            currentScreen = currentScreen,
                            onScreenChange = { currentScreen = it }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    currentScreen: String,
    onScreenChange: (String) -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }

    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    val defaultBackgroundId = backgroundOptions().first().id
    val defaultRatioId = aspectRatioOptions().first().id

    var selectedBackgroundId by remember {
        mutableStateOf(prefs.getString(PREF_BACKGROUND_ID, defaultBackgroundId) ?: defaultBackgroundId)
    }
    var selectedAspectRatioId by remember {
        mutableStateOf(prefs.getString(PREF_ASPECT_RATIO_ID, defaultRatioId) ?: defaultRatioId)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { hasCameraPermission = it }
    )

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    if (!hasCameraPermission) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                Text("Grant Camera Permission")
            }
        }
        return
    }

    when (currentScreen) {
        "home" -> HomeScreen(
            modifier = modifier,
            onOpenCamera = { onScreenChange("camera") },
            onOpenGallery = { onScreenChange("gallery") },
            onOpenSettings = { onScreenChange("settings") }
        )
        "camera" -> CameraPreviewScreen(
            modifier = modifier,
            onOpenGallery = { onScreenChange("gallery") },
            onOpenSettings = { onScreenChange("settings") },
            selectedBackgroundId = selectedBackgroundId,
            selectedAspectRatioId = selectedAspectRatioId
        )
        "gallery" -> GalleryScreen(modifier = modifier, onBack = { onScreenChange("home") })
        else -> SettingsScreen(
            modifier = modifier,
            selectedBackgroundId = selectedBackgroundId,
            onSelect = { newId ->
                selectedBackgroundId = newId
                prefs.edit().putString(PREF_BACKGROUND_ID, newId).apply()
            },
            selectedAspectRatioId = selectedAspectRatioId,
            onSelectRatio = { newId ->
                selectedAspectRatioId = newId
                prefs.edit().putString(PREF_ASPECT_RATIO_ID, newId).apply()
            },
            onBack = { onScreenChange("home") }
        )
    }
}

@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize().background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.shilpa_logo),
            contentDescription = "ShilpaKala Logo",
            modifier = Modifier.width(1000.dp).height(10000.dp)
        )
    }
}

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onOpenCamera: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit
) {

    val backgroundGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF020617),
            Color(0xFF0F172A),
            Color(0xFF1E293B)
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundGradient)
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .verticalScroll(rememberScrollState())
        ) {

            Spacer(modifier = Modifier.height(30.dp))

            // Logo + Branding
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {

                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center
                ) {

                    Image(
                        painter = painterResource(id = R.drawable.shilpa_logo1),
                        contentDescription = "Logo",
                        modifier = Modifier.size(150.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "ShilpaKala",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Craft • Capture • Create",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(35.dp))

            // Hero Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF7C3AED),
                                Color(0xFF2563EB)
                            )
                        )
                    )
                    .padding(20.dp)
            ) {

                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize()
                ) {

                    Text(
                        text = "Professional Craft Photography",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    )

                    Text(
                        text = "Turn your handmade creations into digital portfolios.",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Buttons
            Button(
                onClick = onOpenCamera,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF22C55E)
                )
            ) {
                Text("Open Camera", fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onOpenGallery,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF3B82F6)
                )
            ) {
                Text("My Portfolio", fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF64748B)
                )
            ) {
                Text("Settings", fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(35.dp))

            // Stats Cards
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                StudioCard(
                    modifier = Modifier.weight(1f),
                    value = "24",
                    label = "Captured"
                )

                StudioCard(
                    modifier = Modifier.weight(1f),
                    value = "18",
                    label = "Portfolio"
                )

                StudioCard(
                    modifier = Modifier.weight(1f),
                    value = "9",
                    label = "Shared"
                )
            }
        }
    }
}


@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    value: String,
    label: String
) {

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = value,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = label,
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 12.sp
        )
    }
}

@Composable
fun CameraPreviewScreen(
    modifier: Modifier = Modifier,
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit,
    selectedBackgroundId: String,
    selectedAspectRatioId: String
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    val coroutineScope = rememberCoroutineScope()

    var lastImageUri by remember { mutableStateOf<Uri?>(null) }
    var showPreviewScreen by remember { mutableStateOf(false) }
    val imageCapture = remember { ImageCapture.Builder().build() }

    var artisanName by remember { mutableStateOf("") }
    var craftName by remember { mutableStateOf("") }
    var woodType by remember { mutableStateOf("") }
    var craftPrice by remember { mutableStateOf("") }
    var imageUpdateTrigger by remember { mutableStateOf(0) }

    var flashEnabled by remember { mutableStateOf(false) }
    var cameraControl by remember { mutableStateOf<androidx.camera.core.Camera?>(null) }
    var cameraSelector by remember { mutableStateOf(CameraSelector.DEFAULT_BACK_CAMERA) }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            lastImageUri = uri
            imageUpdateTrigger++
            showPreviewScreen = true
        }
    }

    val previewView = remember { PreviewView(context) }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { previewView }
        )

        LaunchedEffect(cameraSelector) {
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            try {
                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    imageCapture
                )
                cameraControl = camera
                cameraControl?.cameraControl?.enableTorch(flashEnabled)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.8f))
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                flashEnabled = !flashEnabled
                cameraControl?.cameraControl?.enableTorch(flashEnabled)
            }) {
                Icon(
                    imageVector = if (flashEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    contentDescription = "Flash",
                    tint = Color.White
                )
            }

            IconButton(onClick = {
                cameraSelector =
                    if (cameraSelector == CameraSelector.DEFAULT_BACK_CAMERA)
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    else
                        CameraSelector.DEFAULT_BACK_CAMERA
            }) {
                Icon(Icons.Default.Cameraswitch, contentDescription = "Switch Camera", tint = Color.White)
            }

            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.85f))
                .padding(vertical = 20.dp, horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { pickImageLauncher.launch("image/*") }) {
                Icon(Icons.Default.Photo, contentDescription = "Phone Gallery", tint = Color.White)
            }

            Button(
                onClick = {
                    takePhoto(context, imageCapture, selectedAspectRatioId) { savedUri ->
                        lastImageUri = savedUri
                        artisanName = ""
                        craftName = ""
                        woodType = ""
                        craftPrice = ""
                        imageUpdateTrigger++
                        showPreviewScreen = true
                    }
                },
                modifier = Modifier.size(72.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White)
            ) {}

            IconButton(onClick = onOpenGallery) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = "Captured Gallery", tint = Color.White)
            }
        }

        if (showPreviewScreen && lastImageUri != null) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(lastImageUri)
                        .memoryCacheKey(lastImageUri.toString() + imageUpdateTrigger)
                        .diskCacheKey(lastImageUri.toString() + imageUpdateTrigger).build(),
                    contentDescription = "Full Screen Preview",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 48.dp, start = 16.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { showPreviewScreen = false }, modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                    IconButton(onClick = { shareImage(context, lastImageUri!!) }, modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = "Share", tint = Color.White)
                    }
                }

                Column(
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 100.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Handmade in Karnataka", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, fontStyle = FontStyle.Italic)
                }

                Column(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.6f)
                        .background(Color.Black.copy(alpha = 0.9f), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("Catalog Details", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = artisanName, onValueChange = { artisanName = it }, label = { Text("Artisan Name") }, modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = craftName, onValueChange = { craftName = it }, label = { Text("Craft Name (e.g., Gombe)") }, modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = woodType, onValueChange = { woodType = it }, label = { Text("Wood Type (e.g., Rosewood)") }, modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = craftPrice, onValueChange = { craftPrice = it }, label = { Text("Price (e.g., ₹1500)") }, modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    val bgName = getBackgroundById(selectedBackgroundId).name
                    Text("Background: $bgName", color = Color.LightGray, fontSize = 12.sp)

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            coroutineScope.launch {
                                addWatermarkToImage(
                                    context,
                                    lastImageUri!!,
                                    artisanName,
                                    craftName,
                                    woodType,
                                    craftPrice,
                                    selectedBackgroundId
                                )
                                imageUpdateTrigger++
                                Toast.makeText(context, "Luxury Photo Saved!", Toast.LENGTH_SHORT).show()
                                showPreviewScreen = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                    ) {
                        Text("Create Professional Photo", fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    selectedBackgroundId: String,
    onSelect: (String) -> Unit,
    selectedAspectRatioId: String,
    onSelectRatio: (String) -> Unit,
    onBack: () -> Unit
) {
    val options = remember { backgroundOptions() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Professional Background", fontWeight = FontWeight.Bold)
            options.forEach { option ->
                val previewBrush = if (option.type == BackgroundType.SOLID) {
                    SolidColor(Color(option.colors.first()))
                } else {
                    Brush.linearGradient(option.colors.map { Color(it) })
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(12.dp))
                        .clickable { onSelect(option.id) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp, 42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(previewBrush)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(option.name, modifier = Modifier.weight(1f))
                    RadioButton(selected = selectedBackgroundId == option.id, onClick = { onSelect(option.id) })
                }
            }

            Text("Capture Aspect Ratio", fontWeight = FontWeight.Bold)

            aspectRatioOptions().forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(12.dp))
                        .clickable { onSelectRatio(option.id) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(option.name, modifier = Modifier.weight(1f))
                    RadioButton(
                        selected = selectedAspectRatioId == option.id,
                        onClick = { onSelectRatio(option.id) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(modifier: Modifier = Modifier, onBack: () -> Unit) {
    val context = LocalContext.current
    var imageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedUris by remember { mutableStateOf(setOf<Uri>()) }
    val sessionKey = remember { System.currentTimeMillis().toString() }

    LaunchedEffect(Unit) {
        val uris = mutableListOf<Uri>()
        val projection = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.RELATIVE_PATH)
        val selection = "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
        val selectionArgs = arrayOf("%ShilpaKala%")
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, projection, selection, selectionArgs, sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            while (cursor.moveToNext()) {
                uris.add(ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cursor.getLong(idColumn)))
            }
        }
        imageUris = uris
    }

    fun shareSelected() {
        if (selectedUris.isEmpty()) return
        val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/jpeg"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(selectedUris))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Images"))
    }

    fun deleteSelected() {
        selectedUris.forEach { uri ->
            context.contentResolver.delete(uri, null, null)
        }
        imageUris = imageUris.filter { it !in selectedUris }
        selectedUris = emptySet()
        selectionMode = false
    }

    if (selectedImageUri != null) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(selectedImageUri)
                    .memoryCacheKey(selectedImageUri.toString() + sessionKey)
                    .diskCacheKey(selectedImageUri.toString() + sessionKey).build(),
                contentDescription = "Full Screen",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
            Row(modifier = Modifier.fillMaxWidth().padding(top = 48.dp, start = 16.dp, end = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = { selectedImageUri = null }, modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
                IconButton(onClick = { shareImage(context, selectedImageUri!!) }, modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = "Share", tint = Color.White)
                }
            }
        }
    } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("My Portfolio") },
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } },
                    actions = {
                        if (selectionMode) {
                            IconButton(onClick = { shareSelected() }) {
                                Icon(Icons.Default.Share, contentDescription = "Share Selected")
                            }
                            IconButton(onClick = { deleteSelected() }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Selected")
                            }
                        } else {
                            Text("Select", modifier = Modifier.padding(horizontal = 16.dp).clickable { selectionMode = true })
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
                )
            }
        ) { padding ->
            if (imageUris.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text("No crafts photographed yet.")
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(4.dp)
                ) {
                    items(imageUris) { uri ->
                        val isSelected = selectedUris.contains(uri)
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .padding(4.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (selectionMode) {
                                        selectedUris = if (isSelected) selectedUris - uri else selectedUris + uri
                                    } else {
                                        selectedImageUri = uri
                                    }
                                }
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(uri)
                                    .memoryCacheKey(uri.toString() + sessionKey)
                                    .diskCacheKey(uri.toString() + sessionKey).build(),
                                contentDescription = "Craft",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            if (isSelected) {
                                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)))
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun takePhoto(
    context: Context,
    imageCapture: ImageCapture,
    aspectRatioId: String,
    onPhotoSaved: (Uri?) -> Unit
) {
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, "ShilpaKala_${System.currentTimeMillis()}.jpg")
        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ShilpaKala")
    }
    val outputOptions = ImageCapture.OutputFileOptions.Builder(
        context.contentResolver,
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        contentValues
    ).build()

    imageCapture.takePicture(
        outputOptions,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onError(exc: ImageCaptureException) {
                Toast.makeText(context, "Photo failed", Toast.LENGTH_SHORT).show()
            }

            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                val savedUri = output.savedUri
                if (savedUri == null) {
                    onPhotoSaved(null)
                    return
                }

                val ratio = getAspectRatioById(aspectRatioId)
                if (ratio.id == "original") {
                    onPhotoSaved(savedUri)
                    return
                }

                kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                    cropImageToAspect(context, savedUri, ratio.width, ratio.height)
                    withContext(Dispatchers.Main) {
                        onPhotoSaved(savedUri)
                    }
                }
            }
        }
    )
}

private fun cropImageToAspect(context: Context, uri: Uri, w: Int, h: Int) {
    val targetRatio = w.toFloat() / h.toFloat()
    val sourceBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, _, _ -> decoder.isMutableRequired = true }
    } else {
        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
    }

    val srcWidth = sourceBitmap.width
    val srcHeight = sourceBitmap.height
    val srcRatio = srcWidth.toFloat() / srcHeight.toFloat()

    val (newWidth, newHeight) = if (srcRatio > targetRatio) {
        val width = (srcHeight * targetRatio).toInt()
        width to srcHeight
    } else {
        val height = (srcWidth / targetRatio).toInt()
        srcWidth to height
    }

    val startX = (srcWidth - newWidth) / 2
    val startY = (srcHeight - newHeight) / 2
    val cropped = Bitmap.createBitmap(sourceBitmap, startX, startY, newWidth, newHeight)

    context.contentResolver.openOutputStream(uri)?.use { out ->
        cropped.compress(Bitmap.CompressFormat.JPEG, 100, out)
    }
}

private fun shareImage(context: Context, uri: Uri) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Professional Photo"))
}

private suspend fun addWatermarkToImage(
    context: Context,
    uri: Uri,
    artisanName: String,
    craftName: String,
    woodType: String,
    price: String,
    backgroundId: String
) {
    withContext(Dispatchers.IO) {
        try {
            val sourceBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, _, _ -> decoder.isMutableRequired = true }
            } else {
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }

            val cropWidth = (sourceBitmap.width * 0.7f).toInt()
            val cropHeight = (sourceBitmap.height * 0.5f).toInt()
            val startX = (sourceBitmap.width - cropWidth) / 2
            val startY = (sourceBitmap.height - cropHeight) / 2

            val croppedBitmap = Bitmap.createBitmap(sourceBitmap, startX, startY, cropWidth, cropHeight)
            val outputBitmap = Bitmap.createBitmap(cropWidth, cropHeight, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(outputBitmap)

            val background = getBackgroundById(backgroundId)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            if (background.type == BackgroundType.SOLID) {
                bgPaint.color = background.colors.first()
            } else {
                bgPaint.shader = LinearGradient(
                    0f, 0f, cropWidth.toFloat(), cropHeight.toFloat(),
                    background.colors.toIntArray(), null, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, cropWidth.toFloat(), cropHeight.toFloat(), bgPaint)

            val sidePadding = (cropWidth * 0.06f).toInt()
            val topPadding = (cropHeight * 0.12f).toInt()
            val bottomBandHeight = (cropHeight * 0.22f).toInt()

            val imageTop = topPadding
            val imageBottom = cropHeight - bottomBandHeight
            val destRect = Rect(
                sidePadding,
                imageTop,
                cropWidth - sidePadding,
                imageBottom
            )
            canvas.drawBitmap(croppedBitmap, null, destRect, null)

            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = outputBitmap.width * 0.05f
                setShadowLayer(6f, 0f, 0f, android.graphics.Color.BLACK)
                typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            }
            val brandText = "Handmade in Karnataka"
            val brandWidth = brandPaint.measureText(brandText)
            canvas.drawText(
                brandText,
                (outputBitmap.width - brandWidth) / 2f,
                topPadding * 0.75f,
                brandPaint
            )

            val detailsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = outputBitmap.width * 0.045f
                setShadowLayer(6f, 0f, 0f, android.graphics.Color.BLACK)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }

            var detailY = imageBottom + (bottomBandHeight * 0.35f)

            if (craftName.isNotEmpty()) {
                canvas.drawText(craftName, sidePadding.toFloat(), detailY, detailsPaint)
                detailY += detailsPaint.textSize + 8f
            }

            detailsPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

            if (artisanName.isNotEmpty()) {
                canvas.drawText("Artisan: $artisanName", sidePadding.toFloat(), detailY, detailsPaint)
                detailY += detailsPaint.textSize + 8f
            }

            if (woodType.isNotEmpty()) {
                canvas.drawText("Wood: $woodType", sidePadding.toFloat(), detailY, detailsPaint)
                detailY += detailsPaint.textSize + 8f
            }

            if (price.isNotEmpty()) {
                detailsPaint.color = android.graphics.Color.parseColor("#FFD700")
                detailsPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                detailsPaint.textSize = outputBitmap.width * 0.055f
                canvas.drawText(price, sidePadding.toFloat(), detailY, detailsPaint)
            }

            context.contentResolver.openOutputStream(uri)?.use { out ->
                outputBitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
            }
        } catch (e: Exception) { e.printStackTrace() }
    }
}