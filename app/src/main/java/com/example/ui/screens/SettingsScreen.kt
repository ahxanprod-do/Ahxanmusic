package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EqPreset
import com.example.data.model.UserProfile
import com.example.data.model.UserSettings
import com.example.data.repository.StorageStats
import com.example.ui.components.ArtworkImage
import com.example.ui.components.EqualizerCurveGraph
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.AhxanBlue
import com.example.ui.theme.AhxanCyan
import com.example.ui.theme.AhxanRed
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.SunsetGoldAccent
import com.example.ui.theme.ThemeAccent
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    profile: UserProfile?,
    userEmail: String,
    settings: UserSettings,
    storageStats: StorageStats,
    uploadProgress: Float?,
    isCloudinaryConfigured: Boolean,
    onBack: () -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onApplyEqPreset: (EqPreset) -> Unit,
    onUpdateEqBand: (Int, Float) -> Unit,
    onResetEq: () -> Unit,
    onUploadProfilePhoto: (Uri) -> Unit,
    onClearHistory: () -> Unit,
    onClearCache: () -> Unit,
    onSignOut: () -> Unit,
    contentBottomPadding: Dp
) {
    BackHandler(onBack = onBack)

    var searchFilter by remember { mutableStateOf("") }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showPresetMenu by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) onUploadProfilePhoto(uri) }
    )

    val q = searchFilter.trim().lowercase(Locale.ROOT)
    fun matches(vararg terms: String): Boolean =
        q.isEmpty() || terms.any { it.lowercase(Locale.ROOT).contains(q) }

    val accent = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header matching Screenshot_20261224-141209 / 141213
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Search settings bar
        item {
            LiquidGlassSurface(shape = CircleShape, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchFilter,
                    onValueChange = { searchFilter = it },
                    placeholder = { Text("Search settings...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("settings_search_input")
                )
            }
        }

        // Account & Cloudinary Avatar card
        if (matches("account", "google", "profile", "photo", "avatar", "cloudinary", "sign out")) {
            item {
                SettingsSectionHeader("ACCOUNT")
                SettingsCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clickable {
                                    avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                        ) {
                            ArtworkImage(
                                url = profile?.photoUrl.orEmpty(),
                                contentDescription = "Profile photo",
                                modifier = Modifier.fillMaxSize(),
                                shape = CircleShape
                            )
                            Surface(
                                shape = CircleShape,
                                color = accent,
                                modifier = Modifier.size(22.dp).align(Alignment.BottomEnd)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.CameraAlt, contentDescription = "Change avatar", tint = Color(0xFF04101A), modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName?.ifBlank { "Listener" } ?: "Listener",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = userEmail.ifBlank { profile?.email.orEmpty() },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(
                                    Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = if (isCloudinaryConfigured) EmeraldAccent else SunsetGoldAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isCloudinaryConfigured) "Cloudinary Free Tier connected" else "Add Cloudinary keys in Secrets to upload avatars",
                                    fontSize = 11.sp,
                                    color = if (isCloudinaryConfigured) EmeraldAccent else SunsetGoldAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (uploadProgress != null) {
                        LinearProgressIndicator(
                            progress = { uploadProgress.coerceIn(0f, 1f) },
                            color = accent,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showSignOutDialog = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("settings_sign_out_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = AhxanRed, modifier = Modifier.size(20.dp))
                            Text("Sign out", style = MaterialTheme.typography.titleSmall, color = AhxanRed, fontWeight = FontWeight.SemiBold)
                        }
                        Text("Google Account", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // INTERFACE Section
        if (matches("interface", "theme", "dark", "light", "now playing", "app icon", "lyrics style", "animated", "pulse", "romanization", "liquid glass", "scroll", "font", "color")) {
            item {
                SettingsSectionHeader("INTERFACE")
                SettingsCard {
                    SettingsChoiceRow(
                        title = "Theme",
                        currentValue = settings.themeMode.lowercase().replaceFirstChar { it.uppercase() },
                        options = listOf("DARK", "LIGHT", "SYSTEM"),
                        labelFor = { it.lowercase().replaceFirstChar { c -> c.uppercase() } },
                        onSelected = { mode -> onUpdateSettings { it.copy(themeMode = mode) } }
                    )
                    SettingsDivider()
                    SettingsChoiceRow(
                        title = "Now Playing style",
                        currentValue = settings.nowPlayingStyle,
                        options = listOf("Apple Music Liquid", "Classic Minimal", "Artwork Focus"),
                        onSelected = { v -> onUpdateSettings { it.copy(nowPlayingStyle = v) } }
                    )
                    SettingsDivider()
                    SettingsChoiceRow(
                        title = "App icon",
                        currentValue = settings.appIconChoice,
                        options = listOf("Liquid Glass", "Obsidian Minimal", "Neon Cyan"),
                        onSelected = { v -> onUpdateSettings { it.copy(appIconChoice = v) } }
                    )
                    SettingsDivider()
                    SettingsChoiceRow(
                        title = "Lyrics style",
                        currentValue = settings.lyricsStyle,
                        options = listOf("Apple Music", "Centered Focus", "Compact"),
                        onSelected = { v -> onUpdateSettings { it.copy(lyricsStyle = v) } }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        title = "Animated lyrics background",
                        subtitle = "Dynamic blurred album art behind synced lyrics",
                        checked = settings.animatedLyricsBg,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(animatedLyricsBg = v) } }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        title = "Pulse to the beat",
                        subtitle = "Subtle breathing glow synced to playback",
                        checked = settings.pulseToBeat,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(pulseToBeat = v) } }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        title = "Lyrics romanization",
                        subtitle = "Transliterate Hindi & Punjabi scripts to Latin",
                        checked = settings.romanizationEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(romanizationEnabled = v) } }
                    )
                    SettingsDivider()
                    // Theme accent color swatches
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Text("Theme color", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ThemeAccent.entries.forEach { preset ->
                                val selected = settings.themeAccent.equals(preset.name, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(preset.primary)
                                        .border(
                                            width = if (selected) 2.5.dp else 0.dp,
                                            color = if (selected) Color.White else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { onUpdateSettings { it.copy(themeAccent = preset.name) } },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = preset.label, tint = Color(0xFF06101B), modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                    SettingsDivider()
                    SettingsToggleRow(
                        title = "Enable Liquid Glass",
                        subtitle = "Translucent frosted surfaces & specular borders",
                        checked = settings.liquidGlassEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(liquidGlassEnabled = v) } },
                        testTag = "toggle_liquid_glass"
                    )
                    SettingsDivider()
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Liquid Glass appearance", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(
                                "${(settings.liquidGlassTint * 100).roundToInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = accent
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Clear", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Slider(
                                value = settings.liquidGlassTint.toFloat().coerceIn(0f, 1f),
                                onValueChange = { v -> onUpdateSettings { it.copy(liquidGlassTint = v.toDouble()) } },
                                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                            )
                            Text("Tinted", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    SettingsDivider()
                    SettingsToggleRow(
                        title = "Scroll long text",
                        subtitle = "Smooth marquee scrolling on long song titles",
                        checked = settings.scrollLongText,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(scrollLongText = v) } }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        title = "System font",
                        subtitle = "Switch between bundled Poppins and Android default",
                        checked = settings.useSystemFont,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(useSystemFont = v) } }
                    )
                }
            }
        }

        // CONTENT Section matching attached Screenshot_20261224-141209
        if (matches("content", "youtube", "language", "country", "audio", "quality", "download", "video", "smart")) {
            item {
                SettingsSectionHeader("CONTENT")
                SettingsCard {
                    SettingsInfoRow(
                        title = "YouTube Account",
                        subtitle = "Optional YouTube Data API v3 catalog search via Secrets"
                    )
                    SettingsDivider()
                    SettingsChoiceRow(
                        title = "Language",
                        currentValue = settings.language,
                        options = listOf("English", "Hindi", "Punjabi", "Urdu", "Spanish"),
                        onSelected = { v -> onUpdateSettings { it.copy(language = v) } }
                    )
                    SettingsDivider()
                    SettingsChoiceRow(
                        title = "Content Country",
                        currentValue = settings.contentCountry,
                        options = listOf("IN", "PK", "US", "GB", "CA", "AE", "AU"),
                        onSelected = { v -> onUpdateSettings { it.copy(contentCountry = v) } }
                    )
                    SettingsDivider()
                    SettingsChoiceRow(
                        title = "Preferred audio language",
                        currentValue = settings.preferredAudioLang,
                        options = listOf("Original audio", "Hindi", "Punjabi", "English"),
                        onSelected = { v -> onUpdateSettings { it.copy(preferredAudioLang = v) } }
                    )
                    SettingsDivider()
                    SettingsChoiceRow(
                        title = "Quality",
                        currentValue = settings.audioQuality,
                        options = listOf("High AAC - 256 kbps", "Standard AAC - 128 kbps", "Data Saver - 64 kbps"),
                        onSelected = { v -> onUpdateSettings { it.copy(audioQuality = v) } }
                    )
                    SettingsDivider()
                    SettingsChoiceRow(
                        title = "Download quality",
                        currentValue = settings.downloadQuality,
                        options = listOf("High AAC - 256 kbps", "Standard AAC - 128 kbps", "Data Saver - 64 kbps"),
                        onSelected = { v -> onUpdateSettings { it.copy(downloadQuality = v) } }
                    )
                    SettingsDivider()
                    SettingsChoiceRow(
                        title = "Video Quality",
                        currentValue = settings.videoQuality,
                        options = listOf("1080p", "720p", "480p", "360p"),
                        onSelected = { v -> onUpdateSettings { it.copy(videoQuality = v) } }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        title = "Download songs you like",
                        subtitle = "Automatically download a song preview for offline playback when you add it to Favorites.",
                        checked = settings.downloadLikedSongs,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(downloadLikedSongs = v) } }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        title = "Smart downloads",
                        subtitle = "Cache recently played previews while on Wi-Fi",
                        checked = settings.smartDownloads,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(smartDownloads = v) } }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        title = "Play video for video track instead of audio only",
                        subtitle = "Such as Music Video, Lyrics Video, and live sessions",
                        checked = settings.playVideoMode,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(playVideoMode = v) } }
                    )
                }
            }
        }

        // AUDIO Section
        if (matches("audio", "normalize", "skip silence", "loudness", "volume")) {
            item {
                SettingsSectionHeader("AUDIO")
                SettingsCard {
                    SettingsToggleRow(
                        title = "Normalize volume",
                        subtitle = "Balance perceived loudness across tracks",
                        checked = settings.normalizeVolume,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(normalizeVolume = v) } }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        title = "Skip silence",
                        subtitle = "Automatically jump over quiet gaps during playback",
                        checked = settings.skipSilence,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(skipSilence = v) } }
                    )
                }
            }
        }

        // PLAYBACK & 10-BAND EQUALIZER matching attached Screenshot_20261224-141241
        if (matches("playback", "equalizer", "eq", "bass", "treble", "preamp", "delay", "reverb", "8d", "rotation", "crossfade", "save playback")) {
            item {
                SettingsSectionHeader("PLAYBACK")
                SettingsCard {
                    SettingsToggleRow(
                        title = "10-Band Equalizer",
                        subtitle = "Sculpt frequencies in real time with Android AudioEffect",
                        checked = settings.eqEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(eqEnabled = v) } },
                        testTag = "toggle_equalizer"
                    )
                    if (settings.eqEnabled) {
                        SettingsDivider()
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                            // Presets row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Presets", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(86.dp))
                                Box {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showPresetMenu = true }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            EqPreset.fromKey(settings.eqPreset).label,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Choose preset")
                                    }
                                    DropdownMenu(
                                        expanded = showPresetMenu,
                                        onDismissRequest = { showPresetMenu = false }
                                    ) {
                                        EqPreset.entries.forEach { preset ->
                                            DropdownMenuItem(
                                                text = { Text(preset.label) },
                                                onClick = {
                                                    showPresetMenu = false
                                                    onApplyEqPreset(preset)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            // Preamp slider
                            Text("Preamp", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Slider(
                                    value = settings.preampDb.toFloat().coerceIn(-12f, 12f),
                                    onValueChange = { v -> onUpdateSettings { it.copy(preampDb = v.toDouble()) } },
                                    valueRange = -12f..12f,
                                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "${settings.preampDb.roundToInt()} dB",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.width(44.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            EqualizerCurveGraph(
                                bandsDb = settings.eqBandsFloat(),
                                accentColor = accent,
                                onBandChanged = onUpdateEqBand
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                OutlinedButton(
                                    onClick = onResetEq,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.height(42.dp).testTag("eq_reset_button")
                                ) {
                                    Text("Reset", color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                    SettingsDivider()
                    SettingsToggleRow(
                        title = "Delay",
                        subtitle = "Echo the sound with a repeating delay",
                        checked = settings.delayEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(delayEnabled = v) } }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        title = "Reverb",
                        subtitle = "Place the music in a room, hall or plate",
                        checked = settings.reverbEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(reverbEnabled = v) } }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        title = "8D Audio",
                        subtitle = "Smoothly rotate stereo sound around your headphones",
                        checked = settings.audio8dEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(audio8dEnabled = v) } },
                        testTag = "toggle_8d_audio"
                    )
                    if (settings.audio8dEnabled) {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                val ltr = settings.rotationDirection == "LEFT_TO_RIGHT"
                                Surface(
                                    onClick = { onUpdateSettings { it.copy(rotationDirection = "LEFT_TO_RIGHT") } },
                                    shape = CircleShape,
                                    color = if (ltr) accent else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (ltr) accent else MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            "Left → Right",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (ltr) Color(0xFF04101A) else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { onUpdateSettings { it.copy(rotationDirection = "RIGHT_TO_LEFT") } },
                                    shape = CircleShape,
                                    color = if (!ltr) accent else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (!ltr) accent else MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            "Right → Left",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (!ltr) Color(0xFF04101A) else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Time per revolution", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${settings.rotationSpeedSec}s", style = MaterialTheme.typography.bodySmall, color = accent)
                            }
                            Slider(
                                value = settings.rotationSpeedSec.toFloat().coerceIn(3f, 30f),
                                onValueChange = { v -> onUpdateSettings { it.copy(rotationSpeedSec = v.roundToInt().toLong()) } },
                                valueRange = 3f..30f,
                                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                            )
                        }
                    }
                    SettingsDivider()
                    SettingsToggleRow(
                        title = "Save playback state",
                        subtitle = "Remember your queue & playback preferences",
                        checked = settings.savePlaybackState,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(savePlaybackState = v) } }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        title = "Kill service on exit",
                        subtitle = "Stop background playback when closing the app",
                        checked = settings.killServiceOnExit,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(killServiceOnExit = v) } }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        title = "Crossfade",
                        subtitle = "Smooth transition between songs",
                        checked = settings.crossfadeEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(crossfadeEnabled = v) } }
                    )
                }
            }
        }

        // LISTENING HISTORY matching attached Screenshot_20261224-141213
        if (matches("history", "listening", "clear", "erase", "log")) {
            item {
                SettingsSectionHeader("LISTENING HISTORY")
                SettingsCard {
                    SettingsToggleRow(
                        title = "Track listening history",
                        subtitle = "Save played songs to your synced account history",
                        checked = settings.trackHistoryEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(trackHistoryEnabled = v) } }
                    )
                    SettingsDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showClearHistoryDialog = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text("Clear listening history", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = AhxanRed)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Erase your synced listening statistics and recently played tracks",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // LYRICS matching attached Screenshot_20261224-141213
        if (matches("lyrics", "lrclib", "simpmusic", "offset", "translation")) {
            item {
                SettingsSectionHeader("LYRICS")
                SettingsCard {
                    SettingsChoiceRow(
                        title = "Main Lyrics Provider",
                        currentValue = settings.lyricsProvider,
                        options = listOf("LRCLIB", "SimpMusic Lyrics"),
                        onSelected = { v -> onUpdateSettings { it.copy(lyricsProvider = v) } }
                    )
                    SettingsDivider()
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Lyrics timing offset", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text("${settings.lyricsOffsetMs} ms", style = MaterialTheme.typography.bodySmall, color = accent)
                        }
                        Slider(
                            value = settings.lyricsOffsetMs.toFloat().coerceIn(-5000f, 5000f),
                            onValueChange = { v -> onUpdateSettings { it.copy(lyricsOffsetMs = (v / 100f).roundToInt() * 100L) } },
                            valueRange = -5000f..5000f,
                            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                        )
                    }
                    SettingsDivider()
                    SettingsChoiceRow(
                        title = "Translation Language",
                        currentValue = settings.translationLang,
                        options = listOf("en", "hi", "pa", "ur", "es"),
                        onSelected = { v -> onUpdateSettings { it.copy(translationLang = v) } }
                    )
                }
            }
        }

        // STORAGE Section
        if (matches("storage", "cache", "downloaded", "database", "space", "cloudinary")) {
            item {
                SettingsSectionHeader("STORAGE")
                SettingsCard {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StorageStatRow(color = AhxanCyan, label = "Downloaded Audio Previews", bytes = storageStats.downloadedBytes)
                        StorageStatRow(color = AhxanBlue, label = "Player & Lyrics Cache", bytes = storageStats.cacheBytes)
                        StorageStatRow(color = EmeraldAccent, label = "App Database", bytes = storageStats.dbBytes)
                        StorageStatRow(color = MaterialTheme.colorScheme.outline, label = "Device Free Space", bytes = storageStats.freeBytes)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "User avatars & playlist covers use Cloudinary Free Tier (unsigned upload preset, no credit card required). Firebase Storage is not used.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { showClearCacheDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface),
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("clear_cache_button")
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Clear Cache")
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(contentBottomPadding)) }
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("Clear listening history?") },
            text = { Text("This will remove all synced recently played items from your account.") },
            confirmButton = {
                TextButton(onClick = {
                    showClearHistoryDialog = false
                    onClearHistory()
                }) { Text("Clear", color = AhxanRed) }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            title = { Text("Clear cache?") },
            text = { Text("Cached lyrics and temporary audio buffers will be cleared. Your offline downloads remain safe.") },
            confirmButton = {
                TextButton(onClick = {
                    showClearCacheDialog = false
                    onClearCache()
                }) { Text("Clear", color = accent) }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Sign out of Ahxan Music?") },
            text = { Text("Your playlists, liked songs, and settings stay safely synced to your Google account.") },
            confirmButton = {
                TextButton(onClick = {
                    showSignOutDialog = false
                    onSignOut()
                }) { Text("Sign Out", color = AhxanRed) }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun SettingsInfoRow(title: String, subtitle: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
        Spacer(Modifier.height(2.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF04101A),
                checkedTrackColor = accent,
                uncheckedThumbColor = Color.LightGray,
                uncheckedTrackColor = Color.White.copy(alpha = 0.14f)
            )
        )
    }
}

@Composable
private fun SettingsChoiceRow(
    title: String,
    currentValue: String,
    options: List<String>,
    labelFor: (String) -> String = { it },
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Spacer(Modifier.height(2.dp))
            Text(currentValue, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(labelFor(option)) },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun StorageStatRow(color: Color, label: String, bytes: Long) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            formatBytes(bytes),
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatBytes(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.US, "%.1f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.1f MB", mb)
    }
}
