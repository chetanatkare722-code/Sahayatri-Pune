package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.model.AppLanguage
import com.example.model.SignboardAnalysisResult
import com.example.ui.components.MetroLineBadge
import com.example.ui.components.ReadAloudButton
import com.example.ui.components.SkeletonLoadingCard
import com.example.ui.theme.MetroAqua
import com.example.ui.theme.MetroPurple
import com.example.ui.theme.StatusDelayedBg
import com.example.ui.theme.StatusDelayedFg
import com.example.viewmodel.AiUiState
import java.io.File

@Composable
fun ScannerTabScreen(
    language: AppLanguage,
    selectedBitmap: Bitmap?,
    question: String,
    onQuestionChange: (String) -> Unit,
    visionState: AiUiState<SignboardAnalysisResult>,
    isSpeaking: Boolean,
    onImageReady: (Bitmap) -> Unit,
    onAnalyzeAgain: () -> Unit,
    onReadAloud: (String) -> Unit,
    onStopSpeaking: () -> Unit
) {
    val context = LocalContext.current
    var cameraTempUri by remember { mutableStateOf<Uri?>(null) }
    var permissionMessage by remember { mutableStateOf<String?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && cameraTempUri != null) {
            val bmp = decodeBitmapFromUri(context, cameraTempUri!!)
            if (bmp != null) {
                permissionMessage = null
                onImageReady(bmp)
            } else {
                permissionMessage = "Could not read captured photo. Please try again."
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = decodeBitmapFromUri(context, uri)
            if (bmp != null) {
                permissionMessage = null
                onImageReady(bmp)
            } else {
                permissionMessage = "Could not load selected image."
            }
        }
    }

    fun launchCamera() {
        val cacheDir = File(context.cacheDir, "camera_images").apply { mkdirs() }
        val photoFile = File(cacheDir, "metro_sign_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
        cameraTempUri = uri
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionMessage = null
            launchCamera()
        } else {
            permissionMessage = when (language) {
                AppLanguage.MARATHI -> "कॅमेरा परवानगी नाकारली आहे. आपण गॅलरीमधून फोटो निवडू शकता."
                AppLanguage.HINDI -> "कैमरा की अनुमति नहीं मिली। आप गैलरी से फ़ोटो चुन सकते हैं।"
                AppLanguage.ENGLISH -> "Camera permission denied. You can still upload any photo from your gallery."
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MetroAqua.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = null,
                            tint = MetroAqua,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = when (language) {
                                AppLanguage.MARATHI -> "साइनबोर्ड, नकाशा व QR तिकीट वाचक"
                                AppLanguage.HINDI -> "साइनबोर्ड, मैप और QR टिकट रीडर"
                                AppLanguage.ENGLISH -> "Signboard, Map & QR Ticket Reader"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Gemini Vision explains exit boards, fare charts & QR tickets in ${language.shortLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Capture & Gallery Upload Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val hasCam = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCam) {
                                launchCamera()
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MetroAqua,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("camera_capture_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = "Take photo",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Camera", style = MaterialTheme.typography.labelLarge)
                    }

                    FilledTonalButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("gallery_upload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = "Upload photo",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Upload Photo", style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (!permissionMessage.isNullOrBlank()) {
                    Surface(
                        color = StatusDelayedBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = permissionMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusDelayedFg,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = question,
                    onValueChange = onQuestionChange,
                    label = { Text("Optional question (e.g., Which exit for Infosys bus?)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vision_question_input")
                )

                if (selectedBitmap != null) {
                    Image(
                        bitmap = selectedBitmap.asImageBitmap(),
                        contentDescription = "Captured or uploaded metro signboard or ticket",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(16.dp)
                            ),
                        contentScale = ContentScale.Crop
                    )
                    Button(
                        onClick = onAnalyzeAgain,
                        enabled = visionState !is AiUiState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = MetroPurple),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reanalyze_image_button")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analyze Image in ${language.shortLabel}")
                    }
                }
            }
        }

        when (visionState) {
            AiUiState.Idle -> {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when (language) {
                            AppLanguage.MARATHI -> "पुणे मेट्रो स्थानकावरील एक्झिट बोर्ड, भाडे तक्ता, रूट मॅप किंवा QR तिकिटाचा फोटो काढा — सहयात्री पुणे तुम्हाला सोप्या मराठीत अर्थ व पुढचा मार्ग सांगेल."
                            AppLanguage.HINDI -> "पुणे मेट्रो स्टेशन के एग्जिट बोर्ड, किराया चार्ट, रूट मैप या QR टिकट की फोटो लें — सहायत्री पुणे आसान हिंदी में मतलब और अगला रास्ता बताएगा।"
                            AppLanguage.ENGLISH -> "Snap or upload any Pune Metro exit signboard, route map, fare chart, or QR ticket to identify your gate, platform, and connecting feeder bus."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            AiUiState.Loading -> {
                SkeletonLoadingCard(
                    title = "Reading Signboard / Ticket...",
                    subtitle = "Gemini Vision is identifying station, platform, exit gates & feeder connections."
                )
            }
            is AiUiState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = visionState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
            is AiUiState.Success -> {
                SignboardResultCard(
                    result = visionState.data,
                    language = language,
                    isSpeaking = isSpeaking,
                    onReadAloud = onReadAloud,
                    onStopSpeaking = onStopSpeaking
                )
            }
        }
    }
}

@Composable
private fun SignboardResultCard(
    result: SignboardAnalysisResult,
    language: AppLanguage,
    isSpeaking: Boolean,
    onReadAloud: (String) -> Unit,
    onStopSpeaking: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vision_result_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MetroAqua.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = result.detectedType,
                        style = MaterialTheme.typography.labelMedium,
                        color = MetroAqua,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                MetroLineBadge(lineText = result.stationOrLine)
            }

            if (result.currentPlatformOrGate.isNotBlank()) {
                Text(
                    text = "Detected Position / Ticket: ${result.currentPlatformOrGate}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MetroPurple
                )
            }

            Text(
                text = result.simpleExplanation,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (result.nextActionGuidance.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Text(
                    text = "Next Steps",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                result.nextActionGuidance.forEachIndexed { idx, step ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(MetroAqua.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MetroAqua,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (result.connectingFeeders.isNotBlank()) {
                Surface(
                    color = MetroPurple.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DirectionsBus,
                            contentDescription = null,
                            tint = MetroPurple,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = result.connectingFeeders,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            val speechSummary = remember(result) {
                buildString {
                    append(result.stationOrLine)
                    append(". ")
                    append(result.simpleExplanation)
                    if (result.nextActionGuidance.isNotEmpty()) {
                        append(". ").append(result.nextActionGuidance.joinToString(". "))
                    }
                }
            }
            ReadAloudButton(
                isSpeaking = isSpeaking,
                language = language,
                onReadClick = { onReadAloud(speechSummary) },
                onStopClick = onStopSpeaking,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = false
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    } catch (_: Exception) {
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (_: Exception) {
            null
        }
    }
}
