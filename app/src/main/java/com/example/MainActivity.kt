package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppLanguage
import com.example.data.OutputFormat
import com.example.data.PortalPreset
import com.example.data.stringsFor
import com.example.engine.StorageHelper
import com.example.ui.EditorTarget
import com.example.ui.PortalSizeViewModel
import com.example.ui.PortalTab
import com.example.ui.components.CropperEditorOverlay
import com.example.ui.components.ImageSourceBottomSheet
import com.example.ui.components.PrivacyPromiseSheet
import com.example.ui.screens.CustomResizeScreen
import com.example.ui.screens.PdfToolScreen
import com.example.ui.screens.PresetsScreen
import com.example.ui.screens.SignatureCleanerScreen
import com.example.ui.theme.Amber400
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.PortalSizeTheme

private enum class PickerPurpose { PRESET, SIGNATURE, PDF_SINGLE_CAM, CUSTOM }

private data class NavTabMeta(
    val tab: PortalTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PortalSizeApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortalSizeApp(vm: PortalSizeViewModel = viewModel()) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val darkPref by vm.isDarkMode.collectAsStateWithLifecycle()
    val isDark = darkPref ?: systemDark

    val language by vm.language.collectAsStateWithLifecycle()
    val strings = remember(language) { stringsFor(language) }

    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val presetFilter by vm.presetFilter.collectAsStateWithLifecycle()
    val cropSession by vm.cropSession.collectAsStateWithLifecycle()
    val sigState by vm.signatureState.collectAsStateWithLifecycle()
    val pdfState by vm.pdfState.collectAsStateWithLifecycle()
    val customState by vm.customState.collectAsStateWithLifecycle()
    val recentExports by vm.recentExports.collectAsStateWithLifecycle()
    val toastEvent by vm.toastEvent.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var pendingPresetForSheet by remember { mutableStateOf<PortalPreset?>(null) }
    var showSourceSheet by remember { mutableStateOf(false) }
    var activePickerPurpose by remember { mutableStateOf(PickerPurpose.PRESET) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showLangMenu by remember { mutableStateOf(false) }
    var showPrivacySheet by remember { mutableStateOf(false) }

    LaunchedEffect(toastEvent) {
        val msg = toastEvent
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    // ---- Activity Result Launchers (Zero-permission Photo Picker + Camera Flow) ----
    val singleGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            when (activePickerPurpose) {
                PickerPurpose.PRESET -> {
                    val preset = pendingPresetForSheet
                    if (preset != null) {
                        vm.startCropSession(uri, EditorTarget.fromPreset(preset, language))
                    }
                    pendingPresetForSheet = null
                }
                PickerPurpose.SIGNATURE -> vm.loadSignatureImage(uri)
                PickerPurpose.CUSTOM -> vm.loadCustomImage(uri)
                PickerPurpose.PDF_SINGLE_CAM -> vm.addPdfPages(listOf(uri))
            }
        }
    }

    val multiGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20),
    ) { uris ->
        if (uris.isNotEmpty()) {
            vm.addPdfPages(uris)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            when (activePickerPurpose) {
                PickerPurpose.PRESET -> {
                    val preset = pendingPresetForSheet
                    if (preset != null) {
                        vm.startCropSession(uri, EditorTarget.fromPreset(preset, language))
                    }
                    pendingPresetForSheet = null
                }
                PickerPurpose.SIGNATURE -> vm.loadSignatureImage(uri)
                PickerPurpose.PDF_SINGLE_CAM -> vm.addPdfPages(listOf(uri))
                PickerPurpose.CUSTOM -> vm.loadCustomImage(uri)
            }
        }
        pendingCameraUri = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val uri = StorageHelper.createCameraCaptureUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            vm.showMessage(strings.cameraPermissionNeeded)
        }
    }

    fun launchCameraFor(purpose: PickerPurpose) {
        activePickerPurpose = purpose
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            val uri = StorageHelper.createCameraCaptureUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchGalleryFor(purpose: PickerPurpose) {
        activePickerPurpose = purpose
        singleGalleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    val navTabs = remember(strings) {
        listOf(
            NavTabMeta(
                PortalTab.PRESETS,
                strings.tabPresets,
                Icons.Rounded.Dashboard,
                Icons.Outlined.Dashboard,
                "nav_presets",
            ),
            NavTabMeta(
                PortalTab.SIGNATURE,
                strings.tabSignature,
                Icons.Rounded.Draw,
                Icons.Outlined.Draw,
                "nav_signature",
            ),
            NavTabMeta(
                PortalTab.PDF,
                strings.tabPdf,
                Icons.Rounded.PictureAsPdf,
                Icons.Outlined.PictureAsPdf,
                "nav_pdf",
            ),
            NavTabMeta(
                PortalTab.CUSTOM,
                strings.tabCustom,
                Icons.Rounded.Tune,
                Icons.Outlined.Tune,
                "nav_custom",
            ),
        )
    }

    PortalSizeTheme(
        darkTheme = isDark,
        useDevanagariFont = language != AppLanguage.ENGLISH,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(Navy800, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CropFree,
                                        contentDescription = null,
                                        tint = Amber400,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Text(
                                    text = strings.appTitle,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        actions = {
                            // Privacy / No-Cloud Shield
                            IconButton(
                                onClick = { showPrivacySheet = true },
                                modifier = Modifier.testTag("top_privacy_shield_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = strings.privacyBtnDesc,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                )
                            }

                            // Language Switcher (EN / मराठी / हिन्दी)
                            Box {
                                Surface(
                                    onClick = { showLangMenu = true },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .padding(end = 2.dp)
                                        .testTag("language_switcher_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Translate,
                                            contentDescription = strings.languageSelectTitle,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = language.badge,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = showLangMenu,
                                    onDismissRequest = { showLangMenu = false },
                                ) {
                                    AppLanguage.entries.forEach { opt ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "${opt.nativeName} (${opt.badge})",
                                                    fontWeight = if (opt == language) FontWeight.Bold else FontWeight.Normal,
                                                )
                                            },
                                            onClick = {
                                                vm.setLanguage(opt)
                                                showLangMenu = false
                                            },
                                            modifier = Modifier.testTag("lang_option_${opt.code}"),
                                        )
                                    }
                                }
                            }

                            // Theme toggle (Light / Dark)
                            IconButton(
                                onClick = { vm.toggleDarkMode(isDark) },
                                modifier = Modifier.testTag("theme_toggle_button"),
                            ) {
                                Icon(
                                    imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = strings.themeToggleDesc,
                                    tint = if (isDark) Amber400 else Navy900,
                                )
                            }
                        },
                    )
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                    ) {
                        navTabs.forEach { meta ->
                            val isSelected = selectedTab == meta.tab
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { vm.selectTab(meta.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) meta.selectedIcon else meta.unselectedIcon,
                                        contentDescription = meta.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = meta.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier.testTag(meta.testTag),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onSecondary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.secondary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                val filteredPresets = remember(searchQuery, presetFilter) { vm.filteredPresets() }

                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    label = "tab_content",
                ) { tab ->
                    when (tab) {
                        PortalTab.PRESETS -> PresetsScreen(
                            language = language,
                            strings = strings,
                            searchQuery = searchQuery,
                            activeFilter = presetFilter,
                            presets = filteredPresets,
                            onSearchChange = vm::updateSearch,
                            onFilterChange = vm::updatePresetFilter,
                            onPresetClick = { preset ->
                                pendingPresetForSheet = preset
                                showSourceSheet = true
                            },
                            onPrivacyClick = { showPrivacySheet = true },
                        )

                        PortalTab.SIGNATURE -> SignatureCleanerScreen(
                            language = language,
                            strings = strings,
                            state = sigState,
                            onPickGallery = { launchGalleryFor(PickerPurpose.SIGNATURE) },
                            onCaptureCamera = { launchCameraFor(PickerPurpose.SIGNATURE) },
                            onRotate = vm::rotateSignatureImage,
                            onThresholdChange = vm::updateSignatureThreshold,
                            onWhitenessChange = vm::updateSignatureWhiteness,
                            onInkToneChange = vm::updateSignatureInkTone,
                            onToggleOriginal = vm::toggleSignatureCompare,
                            onExportPreset = { preset ->
                                vm.exportCleanedSignature(
                                    title = "${preset.displayName(language)} (Sig)",
                                    widthPx = preset.widthPx,
                                    heightPx = preset.heightPx,
                                    minKb = preset.minKb,
                                    maxKb = preset.maxKb,
                                    targetKb = preset.targetKb,
                                    format = OutputFormat.JPG,
                                    successMsg = strings.sigExportSuccess,
                                    failMsg = strings.saveFailed,
                                )
                            },
                            onExportCustom = { w, h, kb ->
                                val minKb = (kb * 0.2).toInt().coerceAtLeast(1)
                                vm.exportCleanedSignature(
                                    title = "Signature ${w}×$h px",
                                    widthPx = w,
                                    heightPx = h,
                                    minKb = minKb,
                                    maxKb = kb,
                                    targetKb = (kb * 0.78).toInt().coerceIn(minKb, kb),
                                    format = OutputFormat.JPG,
                                    successMsg = strings.sigExportSuccess,
                                    failMsg = strings.saveFailed,
                                )
                            },
                            onCopyResult = { vm.copyCleanedSignature(strings.copiedImageToast, strings.copyFailedToast) },
                            onShareResult = { vm.shareCleanedSignature(strings.shareBtn) },
                            onShowCustomDialog = vm::setShowSigCustomDialog,
                            onClear = vm::clearSignature,
                        )

                        PortalTab.PDF -> PdfToolScreen(
                            strings = strings,
                            state = pdfState,
                            onAddImages = {
                                multiGalleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            onCapturePage = { launchCameraFor(PickerPurpose.PDF_SINGLE_CAM) },
                            onMovePage = vm::movePdfPage,
                            onRemovePage = vm::removePdfPage,
                            onSelectTargetKb = vm::setPdfTargetKb,
                            onBuildPdf = vm::buildPdf,
                            onSavePdf = { vm.savePdfResult(strings.savedToGallery, strings.saveFailed) },
                            onCopyPdf = { vm.copyPdfResult(strings.copiedPdfToast, strings.copyFailedToast) },
                            onSharePdf = { vm.sharePdfResult(strings.shareBtn) },
                        )

                        PortalTab.CUSTOM -> CustomResizeScreen(
                            strings = strings,
                            state = customState,
                            recentExports = recentExports,
                            onPickImage = { launchGalleryFor(PickerPurpose.CUSTOM) },
                            onUnitChange = vm::updateCustomUnit,
                            onWidthChange = vm::updateCustomWidth,
                            onHeightChange = vm::updateCustomHeight,
                            onMaxKbChange = vm::updateCustomMaxKb,
                            onFormatChange = vm::updateCustomFormat,
                            onToggleLockAspect = vm::toggleCustomLockAspect,
                            onResizeClick = { vm.launchCustomCropEditor(strings.invalidInputMsg) },
                            onCopyExport = { record ->
                                vm.copyExportRecord(
                                    record = record,
                                    successImageMsg = strings.copiedImageToast,
                                    successPdfMsg = strings.copiedPdfToast,
                                    missingMsg = strings.copyFailedToast,
                                )
                            },
                            onReShare = { record ->
                                vm.reShareExport(record, strings.shareBtn, strings.openFileMissing)
                            },
                            onDeleteExport = vm::deleteExportRecord,
                            onClearAllExports = vm::clearAllExports,
                        )
                    }
                }
            }

            // Image Source Bottom Sheet when a portal preset is tapped
            val presetSheet = pendingPresetForSheet
            if (showSourceSheet && presetSheet != null) {
                ImageSourceBottomSheet(
                    strings = strings,
                    title = presetSheet.displayName(language),
                    subtitle = "${presetSheet.dimensionLabel()} • ${presetSheet.sizeSpecLabel(language)} • ${presetSheet.format.label}",
                    onPickGallery = {
                        showSourceSheet = false
                        launchGalleryFor(PickerPurpose.PRESET)
                    },
                    onPickCamera = {
                        showSourceSheet = false
                        launchCameraFor(PickerPurpose.PRESET)
                    },
                    onDismiss = {
                        showSourceSheet = false
                        pendingPresetForSheet = null
                    },
                )
            }

            if (showPrivacySheet) {
                PrivacyPromiseSheet(
                    strings = strings,
                    onDismiss = { showPrivacySheet = false },
                )
            }

            // Full-Screen Cropper & Before/After Auto-Compress Overlay
            AnimatedVisibility(
                visible = cropSession != null,
                enter = slideInVertically(initialOffsetY = { it / 4 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 4 }) + fadeOut(),
            ) {
                cropSession?.let { session ->
                    CropperEditorOverlay(
                        strings = strings,
                        state = session,
                        onRotateLeft = { vm.rotateCropImage(-90) },
                        onRotateRight = { vm.rotateCropImage(90) },
                        onAutoResize = { zoom, panX, panY ->
                            vm.compressCropSelection(zoom, panX, panY)
                        },
                        onAdjustAgain = vm::clearCropResultToAdjustAgain,
                        onSave = { vm.saveCropResult(strings.savedToGallery, strings.saveFailed) },
                        onCopy = {
                            vm.copyCropResult(
                                successMsg = strings.copiedImageToast,
                                failMsg = strings.copyFailedToast,
                            )
                        },
                        onShare = { vm.shareCropResult(strings.shareBtn) },
                        onDismiss = vm::dismissCropSession,
                    )
                }
            }
        }
    }
}
