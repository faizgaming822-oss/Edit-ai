package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.BackendConfig
import com.example.model.AiModelSpec
import com.example.model.ModelAvailabilityStatus
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.HairlineGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PureGold
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmPewter
import com.example.viewmodel.BackendTestState
import com.example.viewmodel.EditorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelsScreen(
    viewModel: EditorViewModel,
    modelCatalog: List<AiModelSpec>,
    backendConfig: BackendConfig,
    backendTestState: BackendTestState,
    onBack: () -> Unit
) {
    var backendUrl by remember { mutableStateOf(backendConfig.customBackendUrl) }
    var openAiKey by remember { mutableStateOf(backendConfig.openAiApiKey) }
    var replicateKey by remember { mutableStateOf(backendConfig.replicateApiKey) }
    var runwayKey by remember { mutableStateOf(backendConfig.runwayApiKey) }
    var savedNotice by remember { mutableStateOf(false) }

    LaunchedEffect(backendConfig) {
        backendUrl = backendConfig.customBackendUrl
        openAiKey = backendConfig.openAiApiKey
        replicateKey = backendConfig.replicateApiKey
        runwayKey = backendConfig.runwayApiKey
    }

    Scaffold(
        containerColor = ObsidianVoid,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianVoid,
                    titleContentColor = IvoryText
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("models_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = IvoryText
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "AI Model Hub & Backend",
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryText
                        )
                        Text(
                            text = "TRANSPARENT LIVE STATUS • NO SIMULATED APIS",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureGold
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                item {
                    StudioCard(highlighted = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Key, contentDescription = null, tint = PureGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "SECURE BACKEND & OPTIONAL PAID API KEYS",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureGold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Gemini 4 Hydrogen & 3.5 Flash-Lite run automatically via Firebase AI Logic (no key required). Connect your own secure backend server or optional paid keys below to unlock Whisper, Veo 3, Runway, FLUX, or Real-ESRGAN.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmPewter
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        ConfigTextField(
                            value = backendUrl,
                            onValueChange = { backendUrl = it; savedNotice = false },
                            label = "Custom Secure Backend URL (e.g. https://api.yourdomain.com)",
                            isSecret = false
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.testCustomBackend(backendUrl) },
                                enabled = backendUrl.isNotBlank() && backendTestState !is BackendTestState.Testing,
                                border = BorderStroke(1.dp, HairlineGold)
                            ) {
                                if (backendTestState is BackendTestState.Testing) {
                                    CircularProgressIndicator(
                                        color = PureGold,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                } else {
                                    Icon(Icons.Filled.CloudDone, contentDescription = null, tint = PureGold, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text("Test /health", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                            }
                            if (backendTestState is BackendTestState.Result) {
                                Text(
                                    text = backendTestState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (backendTestState.success) EmeraldLive else CrimsonAlert
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        ConfigTextField(
                            value = openAiKey,
                            onValueChange = { openAiKey = it; savedNotice = false },
                            label = "OpenAI API Key (Optional • enables Whisper-1 STT)",
                            isSecret = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ConfigTextField(
                            value = replicateKey,
                            onValueChange = { replicateKey = it; savedNotice = false },
                            label = "Replicate API Key (Optional • FLUX, RMBG, Real-ESRGAN)",
                            isSecret = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ConfigTextField(
                            value = runwayKey,
                            onValueChange = { runwayKey = it; savedNotice = false },
                            label = "Runway Gen-4 API Key (Optional)",
                            isSecret = true
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        GoldPrimaryButton(
                            text = if (savedNotice) "Saved Securely to Device" else "Save Configuration",
                            icon = Icons.Filled.Save,
                            onClick = {
                                viewModel.saveBackendConfig(
                                    BackendConfig(
                                        customBackendUrl = backendUrl,
                                        openAiApiKey = openAiKey,
                                        replicateApiKey = replicateKey,
                                        runwayApiKey = runwayKey
                                    )
                                )
                                savedNotice = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_backend_config_button")
                        )
                    }
                }

                item {
                    Text(
                        text = "AI MODEL REGISTRY & AVAILABILITY",
                        style = MaterialTheme.typography.labelSmall,
                        color = PureGold
                    )
                }

                items(modelCatalog, key = { it.id }) { spec ->
                    val statusColor = when (spec.status) {
                        ModelAvailabilityStatus.CONNECTED_FIREBASE -> EmeraldLive
                        ModelAvailabilityStatus.ON_DEVICE_ENGINE -> ChampagneGold
                        ModelAvailabilityStatus.REQUIRES_BLAZE -> WarmAmber
                        ModelAvailabilityStatus.BACKEND_CONFIGURABLE -> PureGold
                        ModelAvailabilityStatus.NO_PUBLIC_API -> CrimsonAlert
                    }
                    StudioCard(highlighted = spec.activeInPipeline) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = spec.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = IvoryText,
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill(
                                label = spec.status.badge,
                                accentColor = statusColor
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${spec.category} • ${spec.provider}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureGold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = spec.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmPewter
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfigTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isSecret: Boolean
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.bodyMedium) },
        singleLine = true,
        visualTransformation = if (isSecret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PureGold,
            unfocusedBorderColor = HairlineGold,
            focusedLabelColor = ChampagneGold,
            unfocusedLabelColor = WarmPewter,
            focusedTextColor = IvoryText,
            unfocusedTextColor = IvoryText
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )
}
