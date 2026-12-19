package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ai.AiFoodAnalyzer
import com.example.ai.MealPhotoManager
import com.example.data.MealEntry
import com.example.data.MealExtra
import com.example.data.MealExtrasInput
import com.example.data.MealType
import com.example.data.WaterReminderConfig
import com.example.data.WeekDayUtils
import com.example.data.WeeklyMealPlanItem
import com.example.ui.components.TactileButton
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CoralEnergy
import com.example.ui.theme.CoralEnergyDeep
import com.example.ui.theme.CoralEnergySoft
import com.example.ui.theme.ElectricGreen
import com.example.ui.theme.ElectricGreenDeep
import com.example.ui.theme.ElectricGreenSoft
import com.example.ui.theme.EnergyOrange
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.OceanBlueDeep
import com.example.ui.theme.OceanBlueSoft
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeightLogSheet(
    currentWeightKg: Double,
    targetWeightKg: Double,
    dateLabel: String,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var weightText by remember { mutableStateOf(String.format(Locale.US, "%.1f", currentWeightKg)) }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Güncel Kilo Girişi",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$dateLabel • Hedef kilon: ${String.format(Locale.US, "%.1f", targetWeightKg)} kg",
                style = MaterialTheme.typography.bodyMedium,
                color = OceanBlue
            )

            OutlinedTextField(
                value = weightText,
                onValueChange = {
                    weightText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(5)
                },
                label = { Text("Bugünkü Kilon (kg)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weight_sheet_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(-0.5, -0.1, 0.1, 0.5).forEach { delta ->
                    OutlinedButton(
                        onClick = {
                            val current = weightText.replace(',', '.').toDoubleOrNull() ?: currentWeightKg
                            val next = (current + delta).coerceIn(20.0, 350.0)
                            weightText = String.format(Locale.US, "%.1f", next)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (delta > 0) "+$delta" else "$delta")
                    }
                }
            }

            if (!errorText.isNullOrBlank()) {
                Text(errorText.orEmpty(), color = AlertCrimson, style = MaterialTheme.typography.bodySmall)
            }

            TactileButton(
                text = "Kiloyu Kaydet (+25 XP)",
                onClick = {
                    val value = weightText.replace(',', '.').toDoubleOrNull()
                    if (value == null || value !in 20.0..350.0) {
                        errorText = "Lütfen 20 ile 350 kg arası geçerli bir değer gir."
                    } else {
                        onSave(value)
                        onDismiss()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weight_sheet_save_button")
            )
            Spacer(Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MealEditorSheet(
    editingMeal: MealEntry?,
    existingExtra: MealExtra?,
    prefillPlanItem: WeeklyMealPlanItem?,
    savedGeminiApiKey: String,
    autoLaunchPhotoPicker: Boolean,
    dateLabel: String,
    onSaveGeminiApiKey: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (MealType, String, Int, MealExtrasInput) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember {
        mutableStateOf(
            editingMeal?.resolvedMealType()
                ?: prefillPlanItem?.mealType
                ?: MealType.BREAKFAST
        )
    }
    var contents by remember {
        mutableStateOf(
            editingMeal?.contents
                ?: prefillPlanItem?.title
                ?: ""
        )
    }
    var portionText by remember { mutableStateOf(existingExtra?.portionText.orEmpty()) }
    var caloriesText by remember {
        mutableStateOf(
            editingMeal?.calories?.toString()
                ?: prefillPlanItem?.estimatedCalories?.takeIf { it > 0 }?.toString()
                ?: ""
        )
    }
    var proteinText by remember { mutableStateOf(existingExtra?.proteinG?.takeIf { it > 0 }?.toString().orEmpty()) }
    var carbsText by remember { mutableStateOf(existingExtra?.carbsG?.takeIf { it > 0 }?.toString().orEmpty()) }
    var fatText by remember { mutableStateOf(existingExtra?.fatG?.takeIf { it > 0 }?.toString().orEmpty()) }
    var loggedTimeText by remember {
        mutableStateOf(existingExtra?.loggedTimeText?.ifBlank { WeekDayUtils.currentTimeText() } ?: WeekDayUtils.currentTimeText())
    }
    var photoPath by remember { mutableStateOf(existingExtra?.photoPath) }
    var isAnalyzing by remember { mutableStateOf(false) }
    var aiNote by remember { mutableStateOf<String?>(null) }
    var showApiKeyBox by remember { mutableStateOf(false) }
    var apiKeyDraft by remember(savedGeminiApiKey) { mutableStateOf(savedGeminiApiKey) }
    var errorText by remember { mutableStateOf<String?>(null) }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val runAiAnalysis: (String, String) -> Unit = { path, keyToUse ->
        val resolvedKey = AiFoodAnalyzer.resolveApiKey(keyToUse)
        if (resolvedKey.isEmpty()) {
            showApiKeyBox = true
            aiNote = "AI analizini açmak için ücretsiz Gemini API anahtarını gir (aistudio.google.com/apikey)."
        } else {
            showApiKeyBox = false
            isAnalyzing = true
            errorText = null
            aiNote = "AI fotoğrafı analiz ediyor…"
            scope.launch {
                val result = AiFoodAnalyzer.analyzeFoodPhoto(path, resolvedKey)
                isAnalyzing = false
                if (result.isSuccess) {
                    val data = result.getOrThrow()
                    contents = data.mealName
                    portionText = data.portion
                    caloriesText = data.calories.toString()
                    proteinText = data.proteinG.toString()
                    carbsText = data.carbsG.toString()
                    fatText = data.fatG.toString()
                    aiNote = "AI Tahmini (${data.confidence}): ${data.notes.ifBlank { "Alanları istersen elle düzenleyebilirsin." }}"
                } else {
                    aiNote = null
                    errorText = "AI analizi yapılamadı: ${result.exceptionOrNull()?.message ?: "Bağlantını ve API anahtarını kontrol et."}"
                }
            }
        }
    }

    val savePickedUri: (Uri) -> Unit = { uri ->
        scope.launch {
            val saved = MealPhotoManager.saveCompressedMealPhoto(context, uri)
            if (saved != null) {
                photoPath = saved
                aiNote = "Fotoğraf eklendi! 'AI ile Analiz Et' butonuna basarak kalori ve makroları doldurabilirsin."
                val key = AiFoodAnalyzer.resolveApiKey(apiKeyDraft)
                if (key.isNotEmpty()) {
                    runAiAnalysis(saved, key)
                }
            } else {
                errorText = "Fotoğraf kaydedilemedi, tekrar dene."
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) savePickedUri(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            savePickedUri(uri)
        }
    }

    val launchCamera: () -> Unit = {
        runCatching {
            val (uri, _) = MealPhotoManager.createTempCameraUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }.onFailure {
            errorText = "Kamera açılamadı: ${it.localizedMessage ?: "Bilinmeyen hata"}"
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera() else errorText = "Fotoğraf çekmek için kamera izni gerekiyor."
    }

    val onCameraClick: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) launchCamera() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    val onGalleryClick: () -> Unit = {
        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    LaunchedEffect(autoLaunchPhotoPicker) {
        if (autoLaunchPhotoPicker && photoPath == null) {
            onGalleryClick()
        }
    }

    val previewBitmap = remember(photoPath) { MealPhotoManager.loadThumbnailBitmap(photoPath, 600) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = when {
                    editingMeal != null -> "Öğünü Düzenle"
                    prefillPlanItem != null -> "Planlanan Öğünü Tamamla"
                    else -> "Öğün & AI Kalori Ekle"
                },
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$dateLabel • Saat $loggedTimeText",
                style = MaterialTheme.typography.bodyMedium,
                color = OceanBlue
            )

            // Cal AI-style Photo Capture / Gallery Picker Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CoralEnergySoft.copy(alpha = 0.65f),
                border = BorderStroke(1.2.dp, CoralEnergy.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (previewBitmap != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = "Yemek fotoğrafı",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            IconButton(
                                onClick = {
                                    photoPath = null
                                    aiNote = null
                                },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(32.dp)
                                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(50))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Fotoğrafı kaldır",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCameraClick,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CoralEnergy),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = CoralEnergy, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Fotoğraf Çek", color = CoralEnergyDeep, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onGalleryClick,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, OceanBlue),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = OceanBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Galeriden Seç", color = OceanBlueDeep, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    if (!photoPath.isNullOrBlank()) {
                        Button(
                            onClick = { runAiAnalysis(photoPath!!, apiKeyDraft) },
                            enabled = !isAnalyzing,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .background(
                                    Brush.horizontalGradient(listOf(CoralEnergy, EnergyOrange)),
                                    RoundedCornerShape(14.dp)
                                )
                        ) {
                            if (isAnalyzing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("AI Analiz Ediyor…", color = Color.White, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("AI ile Analiz Et (Kalori & Makro)", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (showApiKeyBox) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = apiKeyDraft,
                                onValueChange = { apiKeyDraft = it.trim() },
                                label = { Text("Gemini API Anahtarı") },
                                placeholder = { Text("AIza...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onSaveGeminiApiKey(apiKeyDraft)
                                    if (apiKeyDraft.isNotBlank() && !photoPath.isNullOrBlank()) {
                                        runAiAnalysis(photoPath!!, apiKeyDraft)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OceanBlue),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Anahtarı Kaydet & Analiz Et", color = Color.White)
                            }
                        }
                    }

                    if (!aiNote.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ElectricGreenSoft
                        ) {
                            Text(
                                text = aiNote.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricGreenDeep,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MealType.entries.forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(type.labelTr) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OceanBlueSoft,
                            selectedLabelColor = OceanBlueDeep
                        )
                    )
                }
            }

            OutlinedTextField(
                value = contents,
                onValueChange = { contents = it.take(300) },
                label = { Text("Yemek adı / içeriği") },
                placeholder = { Text("Örn: Izgara tavuk, bulgur pilavı, salata") },
                minLines = 1,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meal_contents_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = portionText,
                    onValueChange = { portionText = it.take(80) },
                    label = { Text("Porsiyon") },
                    placeholder = { Text("1 tabak") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = { caloriesText = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text("Kalori (kcal)") },
                    placeholder = { Text("450") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("meal_calories_input")
                )
            }

            // Macro inputs (Protein, Carbs, Fat)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = proteinText,
                    onValueChange = { proteinText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Protein (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = carbsText,
                    onValueChange = { carbsText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Karb (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = fatText,
                    onValueChange = { fatText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Yağ (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(150, 300, 450, 650).forEach { preset ->
                    OutlinedButton(
                        onClick = { caloriesText = preset.toString() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("$preset")
                    }
                }
            }

            if (!errorText.isNullOrBlank()) {
                Text(errorText.orEmpty(), color = AlertCrimson, style = MaterialTheme.typography.bodySmall)
            }

            TactileButton(
                text = if (editingMeal == null) "Öğünü Kaydet (+25 XP)" else "Değişiklikleri Kaydet",
                containerColor = CoralEnergy,
                shadowColor = CoralEnergyDeep,
                onClick = {
                    val cal = caloriesText.toIntOrNull()
                    when {
                        contents.trim().isEmpty() -> errorText = "Lütfen yemeğin adını veya içeriğini yaz."
                        cal == null || cal !in 0..10000 -> errorText = "Lütfen 0 ile 10000 arası geçerli bir kalori gir."
                        else -> {
                            onSave(
                                selectedType,
                                contents.trim(),
                                cal,
                                MealExtrasInput(
                                    photoPath = photoPath,
                                    portionText = portionText.trim(),
                                    proteinG = proteinText.toIntOrNull() ?: 0,
                                    carbsG = carbsText.toIntOrNull() ?: 0,
                                    fatG = fatText.toIntOrNull() ?: 0,
                                    loggedTimeText = loggedTimeText,
                                    linkedPlanSlotId = prefillPlanItem?.id ?: existingExtra?.fromPlanSlotId
                                )
                            )
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meal_save_button")
            )
            Spacer(Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkoutLogSheet(
    currentlyCompleted: Boolean,
    currentType: String,
    currentMinutes: Int,
    dateLabel: String,
    onDismiss: () -> Unit,
    onSave: (completed: Boolean, type: String, minutes: Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val workoutPresets = listOf("Yürüyüş", "Koşu", "Fitness", "Yoga", "Yüzme", "Bisiklet", "Pilates")
    var selectedType by remember { mutableStateOf(currentType.ifBlank { "Yürüyüş" }) }
    var selectedMinutes by remember { mutableIntStateOf(if (currentMinutes > 0) currentMinutes else 30) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Günlük Spor Durumu",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$dateLabel • Hareketini seç ve günlük serini güçlendir!",
                style = MaterialTheme.typography.bodyMedium,
                color = OceanBlue
            )

            Text("Spor Türü", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                workoutPresets.forEach { preset ->
                    FilterChip(
                        selected = selectedType == preset,
                        onClick = { selectedType = preset },
                        label = { Text(preset) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CoralEnergySoft,
                            selectedLabelColor = CoralEnergyDeep
                        )
                    )
                }
            }

            Text("Süre (Dakika)", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(15, 30, 45, 60, 90).forEach { mins ->
                    FilterChip(
                        selected = selectedMinutes == mins,
                        onClick = { selectedMinutes = mins },
                        label = { Text("${mins}dk") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricGreenSoft,
                            selectedLabelColor = ElectricGreenDeep
                        )
                    )
                }
            }

            TactileButton(
                text = if (currentlyCompleted) "Sporu Güncelle" else stringResource(R.string.action_workout_done) + " (+30 XP)",
                containerColor = if (currentlyCompleted) ElectricGreen else CoralEnergy,
                shadowColor = if (currentlyCompleted) ElectricGreenDeep else CoralEnergyDeep,
                contentColor = Color.White,
                leadingIcon = {
                    Icon(
                        imageVector = if (currentlyCompleted) Icons.Filled.CheckCircle else Icons.Filled.FitnessCenter,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = {
                    onSave(true, selectedType, selectedMinutes)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("workout_complete_button")
            )

            if (currentlyCompleted) {
                OutlinedButton(
                    onClick = {
                        onSave(false, "", 0)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Spor İşaretini Kaldır", color = AlertCrimson)
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StepsControlSheet(
    totalSteps: Int,
    sensorSteps: Int,
    stepGoal: Int,
    hasHardwareSensor: Boolean,
    hasPermission: Boolean,
    sensorActive: Boolean,
    onRequestPermission: () -> Unit,
    onAdjustDelta: (Int) -> Unit,
    onSetExactSteps: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var exactStepsText by remember(totalSteps) { mutableStateOf(totalSteps.toString()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "Adımsayar & Manuel Düzenleme",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Hedef: $stepGoal adım • Sensör: $sensorSteps",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OceanBlue
                )
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (sensorActive) ElectricGreenSoft else CoralEnergySoft,
                border = BorderStroke(1.dp, if (sensorActive) ElectricGreenDeep else CoralEnergy)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Sensors,
                        contentDescription = null,
                        tint = if (sensorActive) ElectricGreenDeep else CoralEnergy,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                sensorActive -> "Cihaz adım sensörü aktif"
                                !hasHardwareSensor -> "Bu cihazda adım sensörü bulunamadı"
                                else -> "Otomatik adım sayma için izin gerekiyor"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Sensör adımlarına istediğin zaman manuel ekleme yapabilirsin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (hasHardwareSensor && !hasPermission) {
                TactileButton(
                    text = stringResource(R.string.action_enable_sensor),
                    containerColor = ElectricGreen,
                    shadowColor = ElectricGreenDeep,
                    contentColor = Color.White,
                    onClick = onRequestPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("enable_step_sensor_button")
                )
            }

            Text("Hızlı Manuel Ekle / Çıkar", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onAdjustDelta(-500) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("steps_minus_500"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("500")
                }
                OutlinedButton(
                    onClick = { onAdjustDelta(500) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("steps_plus_500"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("500")
                }
                OutlinedButton(
                    onClick = { onAdjustDelta(1000) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("steps_plus_1000"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("1000")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = exactStepsText,
                    onValueChange = { exactStepsText = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("Toplam Adım Sayısı") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("exact_steps_input")
                )
                TactileButton(
                    text = "Uygula",
                    onClick = {
                        val parsed = exactStepsText.toIntOrNull()
                        if (parsed != null) {
                            onSetExactSteps(parsed)
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .weight(0.65f)
                        .testTag("apply_exact_steps_button")
                )
            }

            Spacer(Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WaterReminderSheet(
    config: WaterReminderConfig,
    onDismiss: () -> Unit,
    onSave: (WaterReminderConfig) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dailyGoalText by remember(config) { mutableStateOf(config.dailyGoalMl.toString()) }
    var glassSizeText by remember(config) { mutableStateOf(config.glassSizeMl.toString()) }
    var intervalMinutes by remember(config) { mutableIntStateOf(config.intervalMinutes) }
    var startHourText by remember(config) { mutableStateOf(config.startHour.toString()) }
    var endHourText by remember(config) { mutableStateOf(config.endHour.toString()) }
    var enabled by remember(config) { mutableStateOf(config.enabled) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = OceanBlue)
                Text("Su Hedefi & Hatırlatıcı", style = MaterialTheme.typography.headlineMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Su İçme Bildirimleri", style = MaterialTheme.typography.titleMedium)
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = dailyGoalText,
                    onValueChange = { dailyGoalText = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text("Günlük Hedef (ml)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = glassSizeText,
                    onValueChange = { glassSizeText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("1 Bardak (ml)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Hatırlatma Aralığı", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(60 to "1 saat", 90 to "1.5 saat", 120 to "2 saat", 180 to "3 saat").forEach { (mins, label) ->
                    FilterChip(
                        selected = intervalMinutes == mins,
                        onClick = { intervalMinutes = mins },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OceanBlueSoft,
                            selectedLabelColor = OceanBlueDeep
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = startHourText,
                    onValueChange = { startHourText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Başlangıç Saati") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = endHourText,
                    onValueChange = { endHourText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Bitiş Saati") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            TactileButton(
                text = "Su Ayarlarını Kaydet",
                containerColor = OceanBlue,
                shadowColor = OceanBlueDeep,
                onClick = {
                    val startH = (startHourText.toIntOrNull() ?: 9).coerceIn(5, 21)
                    val endH = (endHourText.toIntOrNull() ?: 22).coerceIn(startH + 1, 23)
                    onSave(
                        WaterReminderConfig(
                            dailyGoalMl = (dailyGoalText.toIntOrNull() ?: 2500).coerceIn(500, 10000),
                            glassSizeMl = (glassSizeText.toIntOrNull() ?: 250).coerceIn(100, 1000),
                            enabled = enabled,
                            intervalMinutes = intervalMinutes,
                            startHour = startH,
                            endHour = endH
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
