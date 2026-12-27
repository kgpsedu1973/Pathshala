package com.kgps.result.ui.screens

import android.accounts.AccountManager
import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import java.io.File
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kgps.result.BENGALI_APP_FONT_LIST
import com.kgps.result.photo.PassportPhotoPrefsStore
import com.kgps.result.photo.PassportPhotoSize
import com.kgps.result.BENGALI_PDF_FONT_LIST
import com.kgps.result.CsvHeaderStyle
import com.kgps.result.CustomClassDef
import com.kgps.result.CustomFieldDef
import com.kgps.result.DEFAULT_FISCAL_YEAR_START_MONTH
import com.kgps.result.DPE_LOGO_LIST
import com.kgps.result.ENGLISH_APP_FONT_LIST
import com.kgps.result.ENGLISH_PDF_FONT_LIST
import com.kgps.result.AcademicYearEngine
import com.kgps.result.MonthlyReturnLocalStore
import com.kgps.result.MultiYearWorkspaceState
import com.kgps.result.PdfGen
import com.kgps.result.RETURN_MONTH_NAMES_BN
import com.kgps.result.Repo
import com.kgps.result.Settings
import com.kgps.result.SettingsFocusRequest
import com.kgps.result.SignatureHubStore
import com.kgps.result.Student
import com.kgps.result.StudentIdConfig
import com.kgps.result.StudentIdGenerator
import com.kgps.result.StudentIdPrefsStore
import com.kgps.result.StudentProfileHelper
import com.kgps.result.activeClassIds
import com.kgps.result.activeSchoolClasses
import com.kgps.result.fiscalYearRangeLabelBn
import com.kgps.result.prePrimaryClassIdFor
import com.kgps.result.sortClassIds
import com.kgps.result.trueCustomClasses
import com.kgps.result.ui.components.CompactOptionDropdown
import com.kgps.result.ai.DiscoveredGeminiModel
import com.kgps.result.ai.GeminiQuotaTracker
import com.kgps.result.ai.ModelRateUsageSnapshot
import com.kgps.result.backup.AutoBackupStatus
import com.kgps.result.backup.BackupFileRetentionMode
import com.kgps.result.backup.BackupScheduleConfig
import com.kgps.result.backup.BackupSystemKind
import com.kgps.result.backup.CsvBackupFormat
import com.kgps.result.backup.DriveBackupFile
import com.kgps.result.backup.LocalBackupEntry
import com.kgps.result.backup.PhotoArchiveItem
import com.kgps.result.backup.PhotoDriveIndex
import com.kgps.result.backup.TopSyncBadgeState
import com.kgps.result.backup.XlsxExporter
import com.kgps.result.backup.XlsxImporter
import com.kgps.result.backup.resolveTopSyncBadgeInfo
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.DataResetCategory
import com.kgps.result.DataResetRequest
import com.kgps.result.cloud.JoinRequestItem
import com.kgps.result.cloud.MemberRole
import com.kgps.result.cloud.SchoolMemberProfile
import com.kgps.result.cloud.SchoolWorkspace
import com.kgps.result.cloud.SheetTemplateCache
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.ui.components.AddCustomClassDialog
import com.kgps.result.ui.components.BiometricDeleteConfirmDialog
import com.kgps.result.ui.components.DataResetDialog
import com.kgps.result.ui.components.PhotoArchiveDialog
import com.kgps.result.ui.components.TeacherPermissionsEditorDialog
import com.kgps.result.ui.components.TwoTierArchiveYearConfirmDialog
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appComposeFontFamily
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors
import com.kgps.result.ui.theme.buildMixedScriptAnnotatedString
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
private fun ChromeSubpageCard(
    modifier: Modifier = Modifier,
    verticalSpacing: androidx.compose.ui.unit.Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(26.dp),
        tonalElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            content = content
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    students: List<Student>,
    settings: Settings,
    currentUserId: String,
    activeSchool: SchoolWorkspace?,
    permissions: TeacherPermissions,
    joinRequests: List<JoinRequestItem>,
    backupStatus: AutoBackupStatus,
    driveFiles: List<DriveBackupFile>,
    driveFilesLoading: Boolean,
    geminiApiKey: String,
    geminiOrderedModels: List<String> = emptyList(),
    geminiAvailableModels: List<DiscoveredGeminiModel>,
    geminiCustomModels: List<String>,
    geminiNewModelIds: Set<String>,
    geminiRefreshingModels: Boolean,
    geminiModelsError: String?,
    geminiTesting: Boolean,
    geminiTestStatus: String?,
    geminiTestSuccess: Boolean?,
    appFontId: String = "system",
    appEnglishFontId: String = "system",
    appThemeMode: com.kgps.result.ui.theme.AppThemeMode = com.kgps.result.ui.theme.AppThemeMode.SYSTEM,
    onSelectAppFont: (String) -> Unit = {},
    onSelectAppEnglishFont: (String) -> Unit = {},
    onSelectAppThemeMode: (com.kgps.result.ui.theme.AppThemeMode) -> Unit = {},
    onUpdateSettings: (Settings) -> Unit,
    onUpdateResultRules: (com.kgps.result.ResultEvaluationRules) -> Unit = { next ->
        onUpdateSettings(settings.copy(resultRules = next))
    },
    multiYearState: MultiYearWorkspaceState = MultiYearWorkspaceState(),
    isViewingArchivedYear: Boolean = false,
    isYearEditLocked: Boolean = false,
    onSelectAcademicYear: (String) -> Unit = {},
    onSwitchOrCreateActiveYear: (String, Boolean) -> Unit = { _, _ -> },
    onOpenPromotionWizard: () -> Unit = {},
    onRequestUnlockYear: () -> Unit = {},
    onRelockYear: () -> Unit = {},
    onAddCustomField: (String) -> Boolean,
    onRemoveCustomField: (String) -> Unit,
    onRecoverOrphanToMother: (String) -> Unit = {},
    onRestoreOrphanCustomField: (String, String) -> Unit = { _, _ -> },
    onCleanupDuplicateBuiltInFields: () -> Unit = {},
    onAddCustomClass: (String, String, Int) -> Boolean = { _, _, _ -> false },
    onRemoveCustomClass: (Int) -> Unit = {},
    onOpenCsvImport: (String) -> Unit,
    onOpenBasicImport: () -> Unit = {},
    onRestoreBackupJson: (String) -> Unit,
    onBuildBackupJson: (() -> String)? = null,
    onExportAllPdf: () -> Unit,
    onEmailAllPdf: () -> Unit = {},
    onResetSampleData: () -> Unit,
    onClearAllStudents: () -> Unit,
    onExecuteDataReset: (DataResetRequest) -> Unit,
    onRegenerateJoinCode: () -> Unit,
    onApproveJoinRequest: (JoinRequestItem, TeacherPermissions) -> Unit,
    onRejectJoinRequest: (String) -> Unit,
    onUpdateMemberPermissions: (String, TeacherPermissions) -> Unit,
    onUpdateMemberRole: (String, MemberRole) -> Unit,
    onRemoveMember: (String) -> Unit,
    onLeaveSchool: () -> Unit,
    onToggleLocalAutoBackup: (Boolean) -> Unit,
    onSetLocalBackupFolder: (Uri?) -> Unit,
    onToggleDriveSync: (Boolean) -> Unit = {},
    onSelectDriveSyncIdleDelaySec: (Int) -> Unit = {},
    onSyncDriveNow: () -> Unit = {},
    onRestoreAllFromDrive: () -> Unit = {},
    legacyMigrationHidden: Boolean = false,
    onOpenLegacyDriveMigration: () -> Unit = {},
    onSetLegacyMigrationHidden: (Boolean) -> Unit = {},
    photoArchiveOpen: Boolean = false,
    photoArchiveLoading: Boolean = false,
    photoArchiveError: String? = null,
    photoArchiveIndex: PhotoDriveIndex? = null,
    onTogglePhotoSync: (Boolean) -> Unit = {},
    onSyncPhotosNow: () -> Unit = {},
    onImportPhotosFromDrive: () -> Unit = {},
    onOpenPhotoArchive: () -> Unit = {},
    rawImportDriveStatus: com.kgps.result.backup.RawImportDriveStatus = com.kgps.result.backup.RawImportDriveStatus(),
    onSelectRawImportRetentionDays: (Int) -> Unit = {},
    onSyncRawImportBackup: () -> Unit = {},
    onRefreshPhotoArchive: () -> Unit = {},
    onClosePhotoArchive: () -> Unit = {},
    onLoadPhotoArchiveThumbnail: suspend (PhotoArchiveItem) -> android.graphics.Bitmap? = { null },
    onLoadPhotoArchiveBytes: suspend (PhotoArchiveItem) -> ByteArray? = { null },
    onSaveArchivedPhotoToDevice: (PhotoArchiveItem, Boolean) -> Unit = { _, _ -> },
    onDeletePhotoFromDrive: (PhotoArchiveItem) -> Unit = {},
    onToggleDriveAutoBackup: (Boolean) -> Unit,
    onToggleSecondaryDriveBackup: (Boolean) -> Unit = {},
    onSelectSecondaryDriveAccount: (String) -> Unit = {},
    onBackupSecondaryDriveNow: () -> Unit = {},
    onToggleCsvAutoBackup: (Boolean) -> Unit,
    onSetCsvBackupFolder: (Uri?) -> Unit,
    onSelectCsvHeaderStyle: (CsvHeaderStyle) -> Unit,
    onSelectCsvBackupFormat: (CsvBackupFormat) -> Unit,
    onUpdateBackupSchedule: (BackupSystemKind, BackupScheduleConfig) -> Unit,
    onUpdateBackupRetentionMode: (BackupSystemKind, BackupFileRetentionMode) -> Unit = { _, _ -> },
    onBackupNowAll: () -> Unit,
    onBackupLocalNow: () -> Unit,
    onBackupDriveNow: () -> Unit,
    onBackupCsvNow: (CsvBackupFormat?) -> Unit,
    onRestoreLocalSnapshot: (String) -> Unit,
    onLoadDriveBackups: () -> Unit,
    onRestoreFromDriveFile: (String) -> Unit,
    onSaveGeminiConfig: (String) -> Unit,
    onTestGeminiConnection: (String) -> Unit,
    onRefreshGeminiModels: (String) -> Unit,
    onToggleOrderedGeminiModel: (String) -> Unit = {},
    onSetOrderedGeminiModelSlot: (Int, String?) -> Unit = { _, _ -> },
    onMoveOrderedGeminiModel: (Int, Int) -> Unit = { _, _ -> },
    onAddCustomGeminiModel: (String) -> Unit = {},
    onRemoveCustomGeminiModel: (String) -> Unit,
    onClearGeminiApiKey: () -> Unit,
    geminiUsageByModel: Map<String, ModelRateUsageSnapshot> = emptyMap(),
    onSetGeminiModelRpmLimit: (String, Int?) -> Unit = { _, _ -> },
    geminiScanDelaySec: Int = GeminiQuotaTracker.DEFAULT_SCAN_DELAY_SEC,
    onSetGeminiScanDelaySec: (Int) -> Unit = {},
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit,
    signatureVersion: Int = 0,
    focusRequest: SettingsFocusRequest? = null,
    onConsumeFocusRequest: () -> Unit = {},
    onSignatureChanged: () -> Unit = {},
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    remember(ctx) { PassportPhotoPrefsStore.load(ctx) }
    val activePassportSize by PassportPhotoPrefsStore.sizeFlow.collectAsStateWithLifecycle()
    val teacherChatFabEnabled by Repo.showTeacherChatFabFlow.collectAsStateWithLifecycle()
    LaunchedEffect(ctx) {
        Repo.loadShowTeacherChatFab(ctx)
    }
    remember(ctx) { StudentIdPrefsStore.load(ctx) }
    val activeStudentIdConfig by StudentIdPrefsStore.configFlow.collectAsStateWithLifecycle()
    val studentIdPreview = remember(activeStudentIdConfig, settings.year, settings.customClasses) {
        StudentIdGenerator.preview(
            config = activeStudentIdConfig,
            yearRaw = settings.year.ifBlank { "২০২৬" },
            cls = 5,
            roll = 3,
            prePrimaryClassId = prePrimaryClassIdFor(settings.customClasses)
        )
    }
    val clipboard = LocalClipboardManager.current
    val showCollaborationUi = activeSchool != null && activeSchool.joinCode != "LOCAL"
    val isAdmin = activeSchool?.isAdmin(currentUserId) ?: true
    val isOwner = activeSchool?.ownerUid == currentUserId

    var s by remember(settings) { mutableStateOf(settings) }
    var pageStack by remember { mutableStateOf(listOf(SettingsChromePage.ROOT)) }
    val currentPage = pageStack.last()
    val parentPage = if (pageStack.size > 1) pageStack[pageStack.lastIndex - 1] else null
    val scrollPositions = remember { mutableStateMapOf<SettingsChromePage, Int>() }
    val activeScrollStates = remember { mutableMapOf<SettingsChromePage, ScrollState>() }
    var showPageInfoDialog by remember { mutableStateOf(false) }
    var selectedMemberUid by remember { mutableStateOf<String?>(null) }
    var dangerOptionsRevealed by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var settingsSearchQuery by remember { mutableStateOf("") }
    var fontFilterQuery by remember { mutableStateOf("") }
    var highlightedSigClassId by remember { mutableStateOf<Int?>(null) }

    val saveCurrentPageScroll: () -> Unit = {
        activeScrollStates[currentPage]?.let { st ->
            scrollPositions[currentPage] = st.value
        }
    }
    val pushChromePage: (SettingsChromePage) -> Unit = { target ->
        if (pageStack.lastOrNull() != target) {
            saveCurrentPageScroll()
            scrollPositions.remove(target)
            pageStack = pageStack + target
        }
    }
    val popChromePage: () -> Unit = {
        when {
            searchOpen -> {
                searchOpen = false
                settingsSearchQuery = ""
            }
            pageStack.size > 1 -> {
                val popped = pageStack.last()
                scrollPositions.remove(popped)
                activeScrollStates.remove(popped)
                pageStack = pageStack.dropLast(1)
            }
            else -> onBack()
        }
    }
    val jumpToSettingsTarget: (Int, String, Int?) -> Unit = { tab, rawGroupKey, focusClassId ->
        searchOpen = false
        settingsSearchQuery = ""
        val nextStack = chromePageStackForFocus(tab, rawGroupKey)
        scrollPositions.remove(nextStack.last())
        pageStack = nextStack
        highlightedSigClassId = focusClassId
    }
    val jumpToChromeStack: (List<SettingsChromePage>) -> Unit = { stack ->
        searchOpen = false
        settingsSearchQuery = ""
        val nextStack = if (stack.isEmpty()) listOf(SettingsChromePage.ROOT) else stack
        scrollPositions.remove(nextStack.last())
        pageStack = nextStack
    }
    BackHandler {
        popChromePage()
    }
    var newFieldLabel by remember { mutableStateOf("") }
    var apiKeyInput by remember(geminiApiKey) { mutableStateOf(geminiApiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var modelSearchQuery by remember { mutableStateOf("") }
    var showAllLiveModels by remember { mutableStateOf(false) }

    var showDataResetWizard by remember { mutableStateOf(false) }
    var dataResetInitialCategory by remember { mutableStateOf<DataResetCategory?>(null) }
    var askRegenerateCode by remember { mutableStateOf(false) }
    var askLeaveSchool by remember { mutableStateOf(false) }
    var askSignOut by remember { mutableStateOf(false) }
    var pendingRemoveField by remember { mutableStateOf<CustomFieldDef?>(null) }
    var showAddCustomClassDialog by remember { mutableStateOf(false) }
    var pendingRemoveCustomClass by remember { mutableStateOf<CustomClassDef?>(null) }
    var pendingRemoveMember by remember { mutableStateOf<SchoolMemberProfile?>(null) }
    var pendingApproveRequest by remember { mutableStateOf<JoinRequestItem?>(null) }
    var pendingEditMember by remember { mutableStateOf<SchoolMemberProfile?>(null) }

    var showLocalSnapshotsDialog by remember { mutableStateOf(false) }
    var showCsvSnapshotsDialog by remember { mutableStateOf(false) }
    var showInstantExportDialog by remember { mutableStateOf(false) }
    var showDriveBackupsDialog by remember { mutableStateOf(false) }
    var confirmLocalRestore by remember { mutableStateOf<LocalBackupEntry?>(null) }
    var confirmDriveRestore by remember { mutableStateOf<DriveBackupFile?>(null) }
    var pendingManualJsonRestore by remember { mutableStateOf<String?>(null) }

    var pendingCsvExportCls by remember { mutableStateOf<Int?>(null) }
    var pendingCsvTemplateCls by remember { mutableStateOf(1) }
    var fiscalStartMonth by remember { mutableIntStateOf(MonthlyReturnLocalStore.loadFiscalYearStartMonth(ctx)) }
    var showAgeBaseDatePicker by remember { mutableStateOf(false) }
    var showSwitchYearSetupDialog by remember { mutableStateOf(false) }
    var pendingArchiveSwitchRequest by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val secondaryDriveAccountLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val email = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)?.trim().orEmpty()
            if (email.isNotBlank()) {
                onSelectSecondaryDriveAccount(email)
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            try {
                val availableIds = activeClassIds(settings)
                val allowed = permissions.effectiveClasses(availableIds).ifEmpty { availableIds }
                val target = pendingCsvExportCls
                val listToExport = if (target == null) students.filter { it.cls in allowed } else students
                ctx.contentResolver.openOutputStream(uri)?.use {
                    it.write(
                        Repo.toCsv(
                            list = listToExport,
                            customFields = settings.customFields,
                            style = backupStatus.csvHeaderStyle,
                            targetCls = target,
                            settings = settings
                        ).toByteArray(Charsets.UTF_8)
                    )
                }
                val msg = if (target == null) {
                    "১টি CSV ফাইলে সকল শ্রেণির ডাটা সংরক্ষিত হয়েছে"
                } else {
                    "${classNameBn(target, settings)} শ্রেণির CSV ফাইল সংরক্ষিত হয়েছে"
                }
                onShowMessage(msg)
            } catch (e: Exception) {
                onShowMessage("CSV তৈরি হয়নি: ${e.message ?: "ত্রুটি"}")
            }
        }
    }

    val csvTemplateLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            try {
                val hdr = Repo.toCsvTemplate(
                    customFields = settings.customFields,
                    style = backupStatus.csvHeaderStyle,
                    targetCls = pendingCsvTemplateCls
                )
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(hdr.toByteArray(Charsets.UTF_8)) }
                onShowMessage("${classNameBn(pendingCsvTemplateCls, settings)} শ্রেণির খালি CSV টেমপ্লেট তৈরি হয়েছে")
            } catch (e: Exception) {
                onShowMessage("টেমপ্লেট তৈরি হয়নি: ${e.message ?: "ত্রুটি"}")
            }
        }
    }

    val xlsxExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) {
            try {
                val availableIds = sortClassIds(activeClassIds(settings) + students.map { it.cls }.filter { it in 1..20 }, settings)
                val allowed = permissions.effectiveClasses(availableIds).ifEmpty { availableIds }
                val bytes = XlsxExporter.exportAllClassesWorkbook(
                    students = students.filter { it.cls in allowed },
                    customFields = settings.customFields,
                    style = backupStatus.csvHeaderStyle,
                    classes = allowed,
                    settings = settings,
                    monthlyReturns = MonthlyReturnLocalStore.loadAllSavedReports(ctx),
                    fiscalStartMonth = MonthlyReturnLocalStore.loadFiscalYearStartMonth(ctx),
                    attendanceMonths = com.kgps.result.AttendanceLocalStore.loadAllSavedMonths(ctx)
                )
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                onShowMessage("প্রতিটি শ্রেণি আলাদা ট্যাবে Excel (.xlsx) সংরক্ষিত হয়েছে")
            } catch (e: Exception) {
                onShowMessage("Excel ফাইল তৈরি হয়নি: ${e.message ?: "ত্রুটি"}")
            }
        }
    }

    val csvZipExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            try {
                val availableIds = sortClassIds(activeClassIds(settings) + students.map { it.cls }.filter { it in 1..20 }, settings)
                val allowed = permissions.effectiveClasses(availableIds).ifEmpty { availableIds }
                val bytes = Repo.toPerClassCsvZip(
                    list = students.filter { it.cls in allowed },
                    customFields = settings.customFields,
                    style = backupStatus.csvHeaderStyle,
                    classes = allowed,
                    settings = settings
                )
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                onShowMessage("প্রতিটি শ্রেণির আলাদা CSV (ZIP) সংরক্ষিত হয়েছে")
            } catch (e: Exception) {
                onShowMessage("ZIP ফাইল তৈরি হয়নি: ${e.message ?: "ত্রুটি"}")
            }
        }
    }

    val csvFilePickLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            XlsxImporter.readSpreadsheetAsText(ctx.contentResolver, uri)
                .onSuccess { txt -> onOpenCsvImport(txt) }
                .onFailure { e -> onShowMessage("ফাইল পড়া যায়নি: ${e.message ?: "ত্রুটি"}") }
        }
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            try {
                val fullJson = onBuildBackupJson?.invoke() ?: Repo.toFullJson(
                    ctx = ctx,
                    list = students,
                    st = settings,
                    reportPrefs = Repo.loadReportBackupPrefs(ctx),
                    sheetTemplates = SheetTemplateCache(ctx).getAll(),
                    includeBinaryAssets = true
                )
                ctx.contentResolver.openOutputStream(uri)?.use {
                    it.write(fullJson.toByteArray(Charsets.UTF_8))
                }
                onShowMessage("JSON ব্যাকআপ সংরক্ষিত হয়েছে")
            } catch (e: Exception) {
                onShowMessage("ব্যাকআপ তৈরি হয়নি: ${e.message ?: "ত্রুটি"}")
            }
        }
    }

    val jsonRestoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val txt = ctx.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?.removePrefix("\uFEFF") ?: ""
                if (txt.isNotBlank()) pendingManualJsonRestore = txt
            } catch (e: Exception) {
                onShowMessage("ফাইল পড়া যায়নি: ${e.message ?: "ত্রুটি"}")
            }
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            onSetLocalBackupFolder(uri)
        }
    }

    val csvFolderPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            onSetCsvBackupFolder(uri)
        }
    }

    val activeAppBnFontLabel = BENGALI_APP_FONT_LIST.find { it.id == appFontId }?.labelBn?.substringBefore(" (") ?: appFontId
    val activeAppEnFontLabel = ENGLISH_APP_FONT_LIST.find { it.id == appEnglishFontId }?.labelBn?.substringBefore(" (") ?: appEnglishFontId
    val activeAppFontLabel = "বাংলা: $activeAppBnFontLabel · ইংরেজি: $activeAppEnFontLabel"
    val activePdfBnFontLabel = BENGALI_PDF_FONT_LIST.find { it.id == s.pdfFont }?.labelBn?.substringBefore(" (") ?: s.pdfFont
    val activePdfEnFontLabel = ENGLISH_PDF_FONT_LIST.find { it.id == s.pdfEnglishFont }?.labelBn?.substringBefore(" (") ?: s.pdfEnglishFont
    val activeFontLabel = "বাংলা: $activePdfBnFontLabel · ইংরেজি: $activePdfEnFontLabel"
    val activeLogoLabel = DPE_LOGO_LIST.find { it.id == s.dpeLogo }?.labelBn?.substringBefore(" (") ?: s.dpeLogo

    LaunchedEffect(currentPage) {
        fontFilterQuery = ""
        showPageInfoDialog = false
        if (currentPage != SettingsChromePage.DANGER) {
            dangerOptionsRevealed = false
        }
    }

    LaunchedEffect(focusRequest) {
        val req = focusRequest ?: return@LaunchedEffect
        jumpToSettingsTarget(req.tabIndex, req.groupKey, req.focusClassId)
        onConsumeFocusRequest()
    }

    val allClassesList = remember(s.customClasses) { activeSchoolClasses(s) }
    val teacherProfileCount = remember(signatureVersion) { SignatureHubStore.loadTeacherProfiles(ctx).size }
    val hmSigReady = remember(signatureVersion) { SignatureHubStore.hasHeadmasterSignature(ctx) }
    val ctSigCount = remember(signatureVersion, allClassesList) {
        val activeIds = allClassesList.map { it.id }.toSet()
        SignatureHubStore.configuredClassSignatureIds(ctx).count { it in activeIds }
    }
    val customClassCount = trueCustomClasses(s.customClasses).size
    val customSuffix = if (customClassCount > 0) {
        " (+${bn(customClassCount.toString())} নতুন)"
    } else {
        ""
    }
    val syncHeaderBadge = remember(backupStatus) { resolveTopSyncBadgeInfo(backupStatus) }
    val thirdFmt = if (backupStatus.csvBackupFormat == CsvBackupFormat.CSV) "CSV" else "Excel"

    val syncBadgeBg = if (syncHeaderBadge.state == TopSyncBadgeState.PENDING || syncHeaderBadge.state == TopSyncBadgeState.NOT_SYNCED) {
        AmberBg
    } else if (syncHeaderBadge.state == TopSyncBadgeState.ERROR) {
        RoseBg
    } else if (syncHeaderBadge.state == TopSyncBadgeState.DISABLED) {
        SlateBg
    } else {
        TealSoft
    }
    val syncBadgeTextColor = when (syncHeaderBadge.state) {
        TopSyncBadgeState.ERROR -> RoseDanger
        TopSyncBadgeState.PENDING, TopSyncBadgeState.NOT_SYNCED -> AmberNotice
        TopSyncBadgeState.DISABLED -> SlateMuted
        else -> TealDark
    }

    val aiSubtitle = when {
        geminiApiKey.isBlank() -> "API Key যুক্ত করা হয়নি"
        geminiOrderedModels.isEmpty() -> "API Key সংরক্ষিত · মডেল নির্বাচন বাকি"
        else -> "${geminiOrderedModels.first()} · মোট ${bn(geminiOrderedModels.size.toString())}/৩টি"
    }
    val aiBadgeText = when {
        geminiApiKey.isBlank() -> "বাকি"
        geminiOrderedModels.isEmpty() -> "মডেল বাকি"
        else -> "প্রস্তুত (${bn(geminiOrderedModels.size.toString())})"
    }
    val aiBadgeColor = if (geminiApiKey.isNotBlank() && geminiOrderedModels.isNotEmpty()) EmeraldGrade else AmberNotice
    val aiBadgeBg = if (geminiApiKey.isNotBlank() && geminiOrderedModels.isNotEmpty()) TealSoft else AmberBg

    val signaturesSubtitle = buildString {
        if (teacherProfileCount > 0) {
            append("${bn(teacherProfileCount.toString())} জন শিক্ষক · ")
        }
        append("${bn(allClassesList.size.toString())}টি শ্রেণি$customSuffix · প্রধান: ${if (hmSigReady) "✓" else "খালি"} · স্বাক্ষর: ${bn(ctSigCount.toString())}/${bn(allClassesList.size.toString())}")
    }
    val customFieldsSubtitle = if (s.customFields.isEmpty()) "কোনো অতিরিক্ত ফিল্ড নেই" else "বর্তমান ${bn(s.customFields.size.toString())}টি অতিরিক্ত ফিল্ড"
    val backupSubtitle = "মডুলার: ${if (backupStatus.driveSyncEnabled) "চালু" else "বন্ধ"} · পূর্ণ: ${if (backupStatus.driveEnabled) "চালু" else "বন্ধ"} · $thirdFmt"

    val searchableSettings = listOf(
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.SCHOOL),
            titleBn = "বিদ্যালয় ও শিক্ষাবর্ষ",
            subtitleBn = "${s.school.ifBlank { "নাম সেট করুন" }} · ${bn(s.year)}",
            sectionLabelBn = "বিদ্যালয়",
            keywords = "school name year বিদ্যালয় নাম শিক্ষাবর্ষ",
            icon = Icons.Rounded.School,
            testTag = "settings_search_school"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.SCHOOL, SettingsChromePage.SCHOOL_IDENTITY),
            titleBn = "বিদ্যালয়ের পরিচিতি",
            subtitleBn = s.school.ifBlank { "বিদ্যালয়ের নাম ও ঠিকানা সেট করুন" },
            sectionLabelBn = "বিদ্যালয় ও শিক্ষাবর্ষ",
            keywords = "school name address identity বিদ্যালয়ের নাম ঠিকানা পরিচিতি",
            icon = Icons.Rounded.School,
            testTag = "settings_search_school_identity"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.SCHOOL, SettingsChromePage.SCHOOL_YEAR),
            titleBn = "শিক্ষাবর্ষ ও নতুন বছর",
            subtitleBn = "বর্তমান: ${bn(s.year)}",
            sectionLabelBn = "বিদ্যালয় ও শিক্ষাবর্ষ",
            keywords = "academic year session archive new year শিক্ষাবর্ষ নতুন বছর আর্কাইভ",
            icon = Icons.Rounded.History,
            testTag = "settings_search_school_year"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.SCHOOL, SettingsChromePage.SCHOOL_AGE_FISCAL),
            titleBn = "বয়স ও অর্থবছর",
            subtitleBn = "বেস তারিখ · অর্থবছর: ${fiscalYearRangeLabelBn(fiscalStartMonth)}",
            sectionLabelBn = "বিদ্যালয় ও শিক্ষাবর্ষ",
            keywords = "age base date fiscal year month বয়স বেস তারিখ অর্থবছর মাস",
            icon = Icons.Rounded.Cake,
            testTag = "settings_search_school_age_fiscal"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.COLLAB),
            titleBn = "আমন্ত্রণ কোড ও যোগদান অনুরোধ",
            subtitleBn = activeSchool?.let { "কোড: ${it.joinCode}" }.orEmpty(),
            sectionLabelBn = "বিদ্যালয়",
            keywords = "invite join code request team qr আমন্ত্রণ কোড যোগদান অনুরোধ শিক্ষক",
            icon = Icons.Rounded.QrCode2,
            badgeText = if (joinRequests.isNotEmpty() && isAdmin) "${bn(joinRequests.size.toString())} অনুরোধ" else null,
            badgeColor = AmberNotice,
            badgeContainerColor = AmberBg,
            testTag = "settings_search_collab",
            visible = showCollaborationUi && activeSchool != null
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.MEMBERS),
            titleBn = "সদস্য তালিকা ও অনুমতি",
            subtitleBn = activeSchool?.let { "${bn(it.members.size.toString())} জন শিক্ষক যুক্ত আছেন" }.orEmpty(),
            sectionLabelBn = "বিদ্যালয়",
            keywords = "members role permission admin teacher সদস্য শিক্ষক অনুমতি অ্যাডমিন",
            icon = Icons.Rounded.AdminPanelSettings,
            testTag = "settings_search_members",
            visible = showCollaborationUi && activeSchool != null
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.SIGNATURES),
            titleBn = "শ্রেণি, শিক্ষক ও স্বাক্ষর",
            subtitleBn = signaturesSubtitle,
            sectionLabelBn = "বিদ্যালয়",
            keywords = "class teacher signature headmaster custom class শ্রেণি শিক্ষক স্বাক্ষর সই",
            icon = Icons.Rounded.Badge,
            testTag = "settings_search_signatures"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.RULES),
            titleBn = "ফলাফল ও পাস-ফেল",
            subtitleBn = "গ্রেডিং, পাস নম্বর, অনুপস্থিত ও মেধাক্রম নীতিমালা",
            sectionLabelBn = "ফলাফল",
            keywords = "rules pass fail grade gpa ranking merit absent শর্তাবলী পাস ফেইল গ্রেড মেধাক্রম",
            icon = Icons.Rounded.Gavel,
            testTag = "settings_search_rules"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.RULES, SettingsChromePage.RULES_PRESETS),
            titleBn = "দ্রুত প্রিসেট",
            subtitleBn = "সরকারি ডিফল্ট, কঠোর, নমনীয় ও মিলিত গড়-পাস",
            sectionLabelBn = "ফলাফল ও পাস-ফেল",
            keywords = "preset quick rule default strict flexible দ্রুত প্রিসেট",
            icon = Icons.Rounded.AutoAwesome,
            testTag = "settings_search_rules_presets"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.RULES, SettingsChromePage.RULES_PASS),
            titleBn = "পাশ ও অনুপস্থিতি",
            subtitleBn = "বিষয়ভিত্তিক ${com.kgps.result.fmt(s.resultRules.regularPassPct)}% পাশ · বিশেষ ৩৩% · অনুপস্থিত নীতি",
            sectionLabelBn = "ফলাফল ও পাস-ফেল",
            keywords = "pass percentage fail indicator absent special needs পাশ নম্বর ফেল অনুপস্থিত অংশভিত্তিক বার্ষিক",
            icon = Icons.Rounded.Gavel,
            testTag = "settings_search_rules_pass"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.RULES, SettingsChromePage.RULES_CORE_SUBJECTS),
            titleBn = "মূল বিষয়ভিত্তিক ফলাফল",
            subtitleBn = if (s.resultRules.coreSubjectsOnlyEnabled) "শুধু মূল বিষয় চালু" else "সব বিষয় বিবেচ্য",
            sectionLabelBn = "ফলাফল ও পাস-ফেল",
            keywords = "core subjects custom evaluation marks মূল বিষয় কাস্টম নম্বর",
            icon = Icons.Rounded.Tune,
            testTag = "settings_search_rules_core"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.RULES, SettingsChromePage.RULES_MERIT),
            titleBn = "উত্তীর্ণ ও মেধাক্রম",
            subtitleBn = "পাসের শর্ত, মেধাক্রম মোড, টাই-ব্রেকার ও রোল বিন্যাস ক্রম",
            sectionLabelBn = "ফলাফল ও পাস-ফেল",
            keywords = "merit promotion rank joint tie breaker roll order উত্তীর্ণ মেধাক্রম যৌথ রোল বিন্যাস",
            icon = Icons.Rounded.Gavel,
            testTag = "settings_search_rules_merit"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.RULES, SettingsChromePage.RULES_ATTENDANCE_TERM),
            titleBn = "উপস্থিতি, প্রান্তিক গড় ও দশমিক",
            subtitleBn = "দশমিক: ${s.resultRules.markDecimalPrecision.shortLabelBn} · উপস্থিতি ${if (s.resultRules.attendanceRuleEnabled) "অন" else "অফ"}",
            sectionLabelBn = "ফলাফল ও পাস-ফেল",
            keywords = "attendance term average decimal উপস্থিতি প্রান্তিক গড় দশমিক",
            icon = Icons.Rounded.CalendarMonth,
            testTag = "settings_search_rules_attendance"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.RULES, SettingsChromePage.RULES_GUIDELINES),
            titleBn = "সরকারি মূল্যায়ন নির্দেশিকা",
            subtitleBn = "মূল্যায়ন ধারা ও শর্ত প্রয়োগ নিয়ন্ত্রণ",
            sectionLabelBn = "ফলাফল ও পাস-ফেল",
            keywords = "govt guideline policy instruction সরকারি নির্দেশিকা নীতিমালা",
            icon = Icons.Rounded.Gavel,
            testTag = "settings_search_rules_guidelines"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.THEME),
            titleBn = "অ্যাপ থিম",
            subtitleBn = "${appThemeMode.labelBn} · ${appThemeMode.descriptionBn}",
            sectionLabelBn = "প্রদর্শনী ও ফন্ট",
            keywords = "theme dark night light day system mode থিম নাইট ডে ডার্ক লাইট সিস্টেম",
            icon = if (com.kgps.result.ui.theme.AppThemeState.isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
            testTag = "settings_search_theme"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.FONTS_MENU),
            titleBn = "ফন্ট",
            subtitleBn = "অ্যাপ ও PDF ফন্ট ব্যবস্থাপনা",
            sectionLabelBn = "প্রদর্শনী ও ফন্ট",
            keywords = "font family ui pdf ফন্ট",
            icon = Icons.Rounded.FontDownload,
            testTag = "settings_search_fonts_menu"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT),
            titleBn = "শিক্ষক চ্যাট বাটন (FAB)",
            subtitleBn = if (teacherChatFabEnabled) "চালু · হোম ও ট্যাবে দেখানো হচ্ছে" else "বন্ধ · ভাসমান বাটন লুকানো",
            sectionLabelBn = "প্রদর্শনী ও ফন্ট",
            keywords = "teacher chat fab floating button ai চ্যাট শিক্ষক বাটন ভাসমান ফ্লোটিং",
            icon = Icons.Rounded.Forum,
            testTag = "settings_search_teacher_chat_fab"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.FONTS_MENU, SettingsChromePage.APP_FONTS_MENU, SettingsChromePage.APP_FONT_BN),
            titleBn = "অ্যাপ ফন্ট · বাংলা",
            subtitleBn = activeAppBnFontLabel,
            sectionLabelBn = "ফন্ট · অ্যাপ ফন্ট",
            keywords = "app font ui bangla text অ্যাপ ফন্ট বাংলা লেখা মেনু",
            icon = Icons.Rounded.TextFields,
            testTag = "settings_search_app_font_bn"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.FONTS_MENU, SettingsChromePage.APP_FONTS_MENU, SettingsChromePage.APP_FONT_EN),
            titleBn = "অ্যাপ ফন্ট · ইংরেজি",
            subtitleBn = activeAppEnFontLabel,
            sectionLabelBn = "ফন্ট · অ্যাপ ফন্ট",
            keywords = "app font ui english text number অ্যাপ ফন্ট ইংরেজি সংখ্যা",
            icon = Icons.Rounded.TextFields,
            testTag = "settings_search_app_font_en"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.FONTS_MENU, SettingsChromePage.PDF_FONTS_MENU, SettingsChromePage.PDF_FONT_BN),
            titleBn = "PDF ফন্ট · বাংলা",
            subtitleBn = activePdfBnFontLabel,
            sectionLabelBn = "ফন্ট · PDF ফন্ট",
            keywords = "pdf report font print bangla progress card blank sheet পিডিএফ বাংলা ফন্ট রিপোর্ট প্রিন্ট",
            icon = Icons.Rounded.FontDownload,
            testTag = "settings_search_pdf_font_bn"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.FONTS_MENU, SettingsChromePage.PDF_FONTS_MENU, SettingsChromePage.PDF_FONT_EN),
            titleBn = "PDF ফন্ট · ইংরেজি",
            subtitleBn = activePdfEnFontLabel,
            sectionLabelBn = "ফন্ট · PDF ফন্ট",
            keywords = "pdf report font print english progress card blank sheet পিডিএফ ইংরেজি ফন্ট রিপোর্ট প্রিন্ট",
            icon = Icons.Rounded.FontDownload,
            testTag = "settings_search_pdf_font_en"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.MARK_PRECISION),
            titleBn = "দশমিক ঘর",
            subtitleBn = "সক্রিয়: ${s.resultRules.markDecimalPrecision.labelBn}",
            sectionLabelBn = "রিপোর্ট, প্রিন্ট ও ফর্ম",
            keywords = "decimal precision round fraction mark দশমিক রাউন্ড নম্বর ভগ্নাংশ",
            icon = Icons.Rounded.Tune,
            testTag = "settings_search_mark_precision"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.PASSPORT_PHOTO_SIZE),
            titleBn = "পাসপোর্ট ছবির সাইজ",
            subtitleBn = "সক্রিয়: ${activePassportSize.labelBn}",
            sectionLabelBn = "রিপোর্ট, প্রিন্ট ও ফর্ম",
            keywords = "passport photo size 35x45 45x55 3545 4555 পাসপোর্ট ছবি সাইজ মাপ",
            icon = Icons.Rounded.Badge,
            testTag = "settings_search_passport_photo_size"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.STUDENT_ID_FORMAT),
            titleBn = "শিক্ষার্থী আইডি",
            subtitleBn = "উদাহরণ: $studentIdPreview (${activeStudentIdConfig.pattern})",
            sectionLabelBn = "রিপোর্ট, প্রিন্ট ও ফর্ম",
            keywords = "student id format pattern preset combination ২৬৫০৩ শিক্ষার্থী আইডি প্রিসেট কম্বিনেশন",
            icon = Icons.Rounded.Badge,
            testTag = "settings_search_student_id_format"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.LOGO),
            titleBn = "অধিদপ্তর লোগো",
            subtitleBn = "সক্রিয়: $activeLogoLabel",
            sectionLabelBn = "রিপোর্ট, প্রিন্ট ও ফর্ম",
            keywords = "dpe logo cover watermark লোগো প্রাথমিক শিক্ষা অধিদপ্তর কভার",
            icon = Icons.Rounded.Image,
            testTag = "settings_search_logo"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.CUSTOM_FIELDS),
            titleBn = "কাস্টম ফিল্ড",
            subtitleBn = customFieldsSubtitle,
            sectionLabelBn = "রিপোর্ট, প্রিন্ট ও ফর্ম",
            keywords = "custom field form database column কাস্টম ফিল্ড ফর্ম ডাটাবেস",
            icon = Icons.Rounded.Description,
            testTag = "settings_search_custom_fields"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.BACKUP),
            titleBn = "অটো ব্যাকআপ ও সিঙ্ক",
            subtitleBn = backupSubtitle,
            sectionLabelBn = "ডাটা ও ব্যাকআপ",
            keywords = "backup sync google drive local photo archive csv excel ব্যাকআপ সিঙ্ক ড্রাইভ লোকাল",
            icon = Icons.Rounded.Backup,
            badgeText = syncHeaderBadge.labelBn,
            badgeColor = syncBadgeTextColor,
            badgeContainerColor = syncBadgeBg,
            testTag = "settings_search_backup"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.BACKUP, SettingsChromePage.BACKUP_MODULAR),
            titleBn = "Drive মডুলার সিঙ্ক",
            subtitleBn = if (backupStatus.driveSyncEnabled) "চালু · বিরতি ${bn(backupStatus.driveSyncIdleDelaySec.toString())} সে." else "বন্ধ",
            sectionLabelBn = "অটো ব্যাকআপ ও সিঙ্ক",
            keywords = "drive modular sync idle delay সিঙ্ক মডুলার বিরতি",
            icon = Icons.Rounded.Refresh,
            testTag = "settings_search_backup_modular"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.BACKUP, SettingsChromePage.BACKUP_PHOTOS),
            titleBn = "শিক্ষার্থীর ছবি ব্যাকআপ",
            subtitleBn = if (backupStatus.photoSyncEnabled) "ছবি সিঙ্ক চালু" else "ছবি সিঙ্ক বন্ধ",
            sectionLabelBn = "অটো ব্যাকআপ ও সিঙ্ক",
            keywords = "photo backup archive drive ছবি ব্যাকআপ আর্কাইভ",
            icon = Icons.Rounded.Image,
            testTag = "settings_search_backup_photos"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.BACKUP, SettingsChromePage.BACKUP_DRIVE),
            titleBn = "পূর্ণ ব্যাকআপ (Drive)",
            subtitleBn = "প্রাইমারি ও সেকেন্ডারি ইমেইল ব্যাকআপ",
            sectionLabelBn = "অটো ব্যাকআপ ও সিঙ্ক",
            keywords = "full backup primary secondary gmail drive পূর্ণ ব্যাকআপ প্রাইমারি সেকেন্ডারি ইমেইল",
            icon = Icons.Rounded.Backup,
            testTag = "settings_search_backup_drive"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.BACKUP, SettingsChromePage.BACKUP_LOCAL),
            titleBn = "লোকাল (JSON)",
            subtitleBn = if (backupStatus.localEnabled) "চালু · ${backupStatus.localSchedule.mode.shortBn}" else "বন্ধ",
            sectionLabelBn = "অটো ব্যাকআপ ও সিঙ্ক",
            keywords = "local json backup schedule retention লোকাল ব্যাকআপ সময়সূচি",
            icon = Icons.Rounded.Archive,
            testTag = "settings_search_backup_local"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.BACKUP, SettingsChromePage.BACKUP_CSV),
            titleBn = "CSV/Excel অটো ব্যাকআপ",
            subtitleBn = "${backupStatus.csvBackupFormat.shortBn} · হেডার: ${backupStatus.csvHeaderStyle.labelBn}",
            sectionLabelBn = "অটো ব্যাকআপ ও সিঙ্ক",
            keywords = "csv excel auto backup format header schedule ফরম্যাট কলাম হেডার",
            icon = Icons.Rounded.Description,
            testTag = "settings_search_backup_csv"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.CSV_JSON),
            titleBn = "PDF, CSV ও JSON",
            subtitleBn = "মোট ${bn(students.size.toString())} জন শিক্ষার্থীর ফাইল",
            sectionLabelBn = "ডাটা ও ব্যাকআপ",
            keywords = "export import pdf csv json file backup restore ইমপোর্ট এক্সপোর্ট ফাইল",
            icon = Icons.Rounded.UploadFile,
            testTag = "settings_search_csv_json"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.CSV_JSON, SettingsChromePage.CSV_JSON_PDF),
            titleBn = "PDF রিপোর্ট",
            subtitleBn = "সব শিক্ষার্থীর প্রগতি প্রতিবেদন তৈরি ও ইমেইল",
            sectionLabelBn = "PDF, CSV ও JSON",
            keywords = "pdf report export email প্রগতি প্রতিবেদন পিডিএফ",
            icon = Icons.Rounded.Description,
            testTag = "settings_search_data_pdf"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.CSV_JSON, SettingsChromePage.CSV_JSON_CSV_EXPORT),
            titleBn = "CSV এক্সপোর্ট",
            subtitleBn = "একক শ্রেণি, সব শ্রেণি, Excel বা ZIP",
            sectionLabelBn = "PDF, CSV ও JSON",
            keywords = "csv excel zip export এক্সপোর্ট টেমপ্লেট",
            icon = Icons.Rounded.UploadFile,
            testTag = "settings_search_data_csv_export"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.CSV_JSON, SettingsChromePage.CSV_JSON_CSV_IMPORT),
            titleBn = "CSV ইমপোর্ট",
            subtitleBn = "স্মার্ট CSV, বেসিক ডেটা ও .xlsx ফাইল ইমপোর্ট",
            sectionLabelBn = "PDF, CSV ও JSON",
            keywords = "csv xlsx import বেসিক স্মার্ট ইমপোর্ট",
            icon = Icons.Rounded.UploadFile,
            testTag = "settings_search_data_csv_import"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.CSV_JSON, SettingsChromePage.CSV_JSON_JSON),
            titleBn = "JSON ব্যাকআপ ও রিস্টোর",
            subtitleBn = "পূর্ণাঙ্গ JSON ফাইল এক্সপোর্ট ও রিস্টোর",
            sectionLabelBn = "PDF, CSV ও JSON",
            keywords = "json backup restore export রিস্টোর ফাইল",
            icon = Icons.Rounded.Backup,
            testTag = "settings_search_data_json"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.DANGER),
            titleBn = "ডাটা রিসেট ও মুছে ফেলা",
            subtitleBn = "শ্রেণি, বিষয়, বেসিক তথ্য বা সম্পূর্ণ ডাটা রিসেট",
            sectionLabelBn = "ডাটা ও ব্যাকআপ",
            keywords = "reset delete clear wipe danger fingerprint রিসেট মুছে ফেলা ডিলিট",
            icon = Icons.Rounded.WarningAmber,
            iconTint = RoseDanger,
            titleColor = RoseDanger,
            testTag = "settings_search_danger",
            visible = isAdmin
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.AI_MODELS),
            titleBn = "Gemini AI",
            subtitleBn = aiSubtitle,
            sectionLabelBn = "AI ও অ্যাকাউন্ট",
            keywords = "gemini ai api key model scanner rpm delay এআই মডেল এপিআই স্ক্যানার",
            icon = Icons.Rounded.AutoAwesome,
            badgeText = aiBadgeText,
            badgeColor = aiBadgeColor,
            badgeContainerColor = aiBadgeBg,
            testTag = "settings_search_aiproxy"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.AI_MODELS, SettingsChromePage.AI_API_KEY),
            titleBn = "Gemini API Key",
            subtitleBn = if (geminiApiKey.isNotBlank()) "সংরক্ষিত আছে" else "যুক্ত করা হয়নি",
            sectionLabelBn = "Gemini AI",
            keywords = "api key gemini token এপিআই কী",
            icon = Icons.Rounded.Lock,
            testTag = "settings_search_ai_api_key"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.AI_MODELS, SettingsChromePage.AI_MODEL_PICKER),
            titleBn = "মডেল বাছাই",
            subtitleBn = "লাইভ তালিকা ও ৩টি মডেলের ক্রম",
            sectionLabelBn = "Gemini AI",
            keywords = "model picker fallback order live মডেল বাছাই",
            icon = Icons.Rounded.AutoAwesome,
            testTag = "settings_search_ai_model_picker"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.AI_MODELS, SettingsChromePage.AI_CUSTOM_MODEL),
            titleBn = "কাস্টম মডেল",
            subtitleBn = "${bn(geminiCustomModels.size.toString())}টি কাস্টম মডেল যুক্ত",
            sectionLabelBn = "Gemini AI",
            keywords = "custom model id manual কাস্টম মডেল",
            icon = Icons.Rounded.Tune,
            testTag = "settings_search_ai_custom_model"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.ACCOUNT),
            titleBn = "অ্যাকাউন্ট",
            subtitleBn = "সেশন ও নিরাপত্তা · অ্যাপ তথ্য",
            sectionLabelBn = "AI ও অ্যাকাউন্ট",
            keywords = "account sign out logout leave school version about অ্যাকাউন্ট সাইন আউট সংস্করণ ভার্সন",
            icon = Icons.Rounded.AccountCircle,
            testTag = "settings_search_account"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.ACCOUNT, SettingsChromePage.ACCOUNT_SESSION),
            titleBn = "সেশন ও নিরাপত্তা",
            subtitleBn = if (showCollaborationUi) "বিদ্যালয় ত্যাগ ও সাইন আউট" else "সাইন আউট",
            sectionLabelBn = "অ্যাকাউন্ট",
            keywords = "session sign out logout leave school সেশন নিরাপত্তা সাইন আউট",
            icon = Icons.AutoMirrored.Rounded.Logout,
            testTag = "settings_search_account_session"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.ACCOUNT, SettingsChromePage.ACCOUNT_ABOUT),
            titleBn = "অ্যাপ তথ্য",
            subtitleBn = "পাঠশালা · ভার্সন 1.0.0",
            sectionLabelBn = "অ্যাকাউন্ট",
            keywords = "about version app info পাঠশালা ভার্সন অ্যাপ তথ্য",
            icon = Icons.Rounded.School,
            testTag = "settings_search_account_about"
        )
    )

    ChromeSettingsThemedColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(chromeSettingsCanvasColor())
            .imePadding()
    ) {
        val currentPageHelp = remember(currentPage) { chromePageHelpInfoBn(currentPage) }
        ChromeSettingsTopBar(
            title = currentPage.titleBn,
            parentBreadcrumb = parentPage?.titleBn,
            canNavigateBack = pageStack.size > 1,
            searchOpen = searchOpen,
            searchQuery = settingsSearchQuery,
            onNavigateUp = popChromePage,
            onToggleSearch = { open ->
                searchOpen = open
                if (!open) settingsSearchQuery = ""
            },
            onSearchQueryChange = { settingsSearchQuery = it },
            onShowInfo = if (currentPageHelp != null) ({ showPageInfoDialog = true }) else null
        )
        if (showPageInfoDialog && currentPageHelp != null) {
            ChromePageInfoDialog(
                title = currentPageHelp.first,
                body = currentPageHelp.second,
                onDismiss = { showPageInfoDialog = false }
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (searchOpen && settingsSearchQuery.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 1040.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val matches = filterChromeSettingsItems(searchableSettings, settingsSearchQuery)
                        if (matches.isEmpty()) {
                            ChromeSubpageCard(verticalSpacing = 4.dp) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "“$settingsSearchQuery” এর সাথে কোনো সেটিংস মেলেনি",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = SlateText
                                    )
                                    Text(
                                        text = "অন্য শব্দ যেমন ফন্ট, থিম, ব্যাকআপ, লোগো বা শর্তাবলী লিখে খুঁজুন",
                                        fontSize = 12.sp,
                                        color = SlateMuted
                                    )
                                }
                            }
                        } else {
                            ChromeSectionTitle("খোঁজার ফলাফল (${bn(matches.size.toString())})")
                            ChromePreferenceGroup {
                                matches.forEachIndexed { idx, item ->
                                    if (idx > 0) ChromeRowDivider()
                                    ChromePreferenceRow(
                                        title = item.titleBn,
                                        subtitle = "${item.sectionLabelBn} · ${item.subtitleBn}",
                                        icon = item.icon,
                                        iconTint = item.iconTint,
                                        titleColor = item.titleColor,
                                        badgeText = item.badgeText,
                                        badgeColor = item.badgeColor,
                                        badgeContainerColor = item.badgeContainerColor,
                                        testTag = item.testTag,
                                        onClick = { jumpToChromeStack(item.pageStack) }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                AnimatedContent(
                    targetState = pageStack,
                    transitionSpec = {
                        val goingForward = targetState.size >= initialState.size
                        val dur = 240
                        if (goingForward) {
                            (slideInHorizontally(tween(dur, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(180)))
                                .togetherWith(
                                    slideOutHorizontally(tween(dur, easing = FastOutSlowInEasing)) { -it / 6 } + fadeOut(tween(140))
                                )
                        } else {
                            (slideInHorizontally(tween(dur, easing = FastOutSlowInEasing)) { -it / 6 } + fadeIn(tween(180)))
                                .togetherWith(
                                    slideOutHorizontally(tween(dur, easing = FastOutSlowInEasing)) { it / 4 } + fadeOut(tween(140))
                                )
                        }
                    },
                    contentKey = { stack -> stack.joinToString("/") { it.name } },
                    label = "chrome_settings_nav"
                ) { activeStack ->
                    val page = activeStack.last()
                    // Dedicated ScrollState per stack entry avoids sharing a single ScrollState
                    // between simultaneously composed exiting & entering AnimatedContent pages.
                    val pageScrollState = remember(activeStack) {
                        ScrollState(initial = scrollPositions[page] ?: 0)
                    }
                    DisposableEffect(activeStack) {
                        activeScrollStates[page] = pageScrollState
                        onDispose {
                            if (page in pageStack) {
                                scrollPositions[page] = pageScrollState.value
                            }
                            if (activeScrollStates[page] === pageScrollState) {
                                activeScrollStates.remove(page)
                            }
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(pageScrollState)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 1040.dp)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val activeAppBnFamily = remember(appFontId) { appComposeFontFamily(appFontId) }
                            val activeAppEnFamily = remember(appEnglishFontId) { appComposeFontFamily(appEnglishFontId) }
                            val activePdfBnFamily = remember(s.pdfFont) {
                                FontFamily(androidx.compose.ui.text.font.Typeface(PdfGen.resolveTypeface(ctx, s.pdfFont, false)))
                            }
                            val activePdfEnFamily = remember(s.pdfEnglishFont) {
                                FontFamily(androidx.compose.ui.text.font.Typeface(PdfGen.resolveTypeface(ctx, s.pdfEnglishFont, false)))
                            }

                            when (page) {
                                SettingsChromePage.ROOT -> {
                                    ChromeSchoolHeroCard(
                                        schoolName = s.school,
                                        subtitle = "শিক্ষাবর্ষ ${bn(s.year)} · মোট ${bn(students.size.toString())} জন শিক্ষার্থী" +
                                            if (geminiApiKey.isNotBlank() && geminiOrderedModels.isNotEmpty()) " · AI প্রস্তুত" else "",
                                        roleBadge = when {
                                            isOwner && showCollaborationUi -> "প্রতিষ্ঠাতা"
                                            showCollaborationUi && activeSchool != null -> activeSchool.roleOf(currentUserId).labelBn
                                            else -> bn(s.year)
                                        },
                                        onClick = { pushChromePage(SettingsChromePage.SCHOOL) }
                                    )

                                    if (!isAdmin) {
                                        Surface(
                                            color = AmberBg,
                                            border = BorderStroke(1.dp, AmberBorder),
                                            shape = RoundedCornerShape(18.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = "আপনি এই বিদ্যালয়ে \"শিক্ষক\" ভূমিকায় যুক্ত আছেন। আপনার ডেটা অ্যাক্সেস ও সেটিংস বিদ্যালয়ের অ্যাডমিন নির্ধারণ করেন।",
                                                    fontSize = 12.sp,
                                                    color = AmberNotice,
                                                    lineHeight = 17.sp
                                                )
                                                Text(
                                                    text = "বর্তমান অনুমতি: ${permissions.summaryBn()}",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SlateText
                                                )
                                            }
                                        }
                                    }

                                    ChromeSectionTitle("বিদ্যালয়")
                                    ChromePreferenceGroup {
                                        ChromePreferenceRow(
                                            title = "বিদ্যালয় ও শিক্ষাবর্ষ",
                                            subtitle = "${s.school.ifBlank { "বিদ্যালয়ের নাম ও ঠিকানা" }} · ${bn(s.year)}",
                                            icon = Icons.Rounded.School,
                                            badgeText = bn(s.year),
                                            testTag = "settings_group_school",
                                            onClick = { pushChromePage(SettingsChromePage.SCHOOL) }
                                        )
                                        if (showCollaborationUi && activeSchool != null) {
                                            ChromeRowDivider()
                                            ChromePreferenceRow(
                                                title = "আমন্ত্রণ কোড ও যোগদান অনুরোধ",
                                                subtitle = if (joinRequests.isNotEmpty() && isAdmin) {
                                                    "কোড: ${activeSchool.joinCode} · নতুন অনুরোধ অপেক্ষমাণ"
                                                } else {
                                                    "কোড: ${activeSchool.joinCode}"
                                                },
                                                icon = Icons.Rounded.QrCode2,
                                                badgeText = if (joinRequests.isNotEmpty() && isAdmin) "${bn(joinRequests.size.toString())} অনুরোধ" else "কোড",
                                                badgeColor = if (joinRequests.isNotEmpty() && isAdmin) AmberNotice else TealPrimary,
                                                badgeContainerColor = if (joinRequests.isNotEmpty() && isAdmin) AmberBg else TealSoft,
                                                testTag = "settings_group_collab",
                                                onClick = { pushChromePage(SettingsChromePage.COLLAB) }
                                            )
                                            ChromeRowDivider()
                                            ChromePreferenceRow(
                                                title = "সদস্য তালিকা ও অনুমতি",
                                                subtitle = "${bn(activeSchool.members.size.toString())} জন শিক্ষক যুক্ত আছেন",
                                                icon = Icons.Rounded.AdminPanelSettings,
                                                badgeText = if (isOwner) "প্রতিষ্ঠাতা" else activeSchool.roleOf(currentUserId).labelBn,
                                                testTag = "settings_group_members",
                                                onClick = { pushChromePage(SettingsChromePage.MEMBERS) }
                                            )
                                        }
                                        ChromeRowDivider()
                                        ChromePreferenceRow(
                                            title = "শ্রেণি, শিক্ষক ও স্বাক্ষর",
                                            subtitle = signaturesSubtitle,
                                            icon = Icons.Rounded.Badge,
                                            badgeText = if (teacherProfileCount > 0) "${bn(teacherProfileCount.toString())} শিক্ষক" else "${bn(allClassesList.size.toString())} শ্রেণি",
                                            testTag = "settings_group_signatures",
                                            onClick = { pushChromePage(SettingsChromePage.SIGNATURES) }
                                        )
                                    }

                                    ChromeSectionTitle("ফলাফল")
                                    ChromePreferenceGroup {
                                        ChromePreferenceRow(
                                            title = "ফলাফল ও পাস-ফেল",
                                            subtitle = "দ্রুত প্রিসেট · পাশ ${com.kgps.result.fmt(s.resultRules.regularPassPct)}% · মেধাক্রম ও নির্দেশিকা",
                                            icon = Icons.Rounded.Gavel,
                                            testTag = "settings_tab_rules",
                                            onClick = { pushChromePage(SettingsChromePage.RULES) }
                                        )
                                    }

                                    ChromeSectionTitle("প্রদর্শনী ও ফন্ট")
                                    ChromePreferenceGroup {
                                        ChromePreferenceRow(
                                            title = "অ্যাপ থিম",
                                            subtitle = "${appThemeMode.labelBn} · ${appThemeMode.descriptionBn}",
                                            icon = if (com.kgps.result.ui.theme.AppThemeState.isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                            badgeText = appThemeMode.labelBn,
                                            testTag = "settings_group_theme",
                                            onClick = { pushChromePage(SettingsChromePage.THEME) }
                                        )
                                        ChromeRowDivider()
                                        ChromePreferenceRow(
                                            title = "ফন্ট",
                                            subtitle = "অ্যাপ: $activeAppBnFontLabel · PDF: $activePdfBnFontLabel",
                                            icon = Icons.Rounded.FontDownload,
                                            badgeText = "৪টি ফন্ট",
                                            testTag = "settings_group_fonts_menu",
                                            onClick = { pushChromePage(SettingsChromePage.FONTS_MENU) }
                                        )
                                        ChromeRowDivider()
                                        ChromeSwitchRow(
                                            title = "শিক্ষক চ্যাট বাটন (FAB)",
                                            subtitle = if (teacherChatFabEnabled) "হোম ও ট্যাবে ভাসমান চ্যাট বাটন দেখাবে" else "ভাসমান চ্যাট বাটন লুকানো থাকবে",
                                            icon = Icons.Rounded.Forum,
                                            checked = teacherChatFabEnabled,
                                            testTag = "settings_teacher_chat_fab_switch",
                                            onCheckedChange = { enabled ->
                                                Repo.saveShowTeacherChatFab(ctx, enabled)
                                                onShowMessage(
                                                    if (enabled) "শিক্ষক চ্যাট বাটন চালু করা হয়েছে"
                                                    else "শিক্ষক চ্যাট বাটন বন্ধ করা হয়েছে"
                                                )
                                            }
                                        )
                                    }

                                    ChromeSectionTitle("রিপোর্ট, প্রিন্ট ও ফর্ম")
                                    ChromePreferenceGroup {
                                        ChromePreferenceRow(
                                            title = "দশমিক ঘর",
                                            subtitle = "সক্রিয়: ${s.resultRules.markDecimalPrecision.labelBn}",
                                            icon = Icons.Rounded.Tune,
                                            badgeText = s.resultRules.markDecimalPrecision.shortLabelBn,
                                            testTag = "settings_group_mark_precision",
                                            onClick = { pushChromePage(SettingsChromePage.MARK_PRECISION) }
                                        )
                                        ChromeRowDivider()
                                        ChromePreferenceRow(
                                            title = "পাসপোর্ট ছবির সাইজ",
                                            subtitle = "সক্রিয়: ${activePassportSize.labelBn} · ${activePassportSize.subtitleBn}",
                                            icon = Icons.Rounded.Badge,
                                            badgeText = activePassportSize.labelBn,
                                            testTag = "settings_group_passport_photo_size",
                                            onClick = { pushChromePage(SettingsChromePage.PASSPORT_PHOTO_SIZE) }
                                        )
                                        ChromeRowDivider()
                                        ChromePreferenceRow(
                                            title = "শিক্ষার্থী আইডি",
                                            subtitle = "উদাহরণ: $studentIdPreview · প্যাটার্ন: ${activeStudentIdConfig.pattern}",
                                            icon = Icons.Rounded.Badge,
                                            badgeText = studentIdPreview,
                                            testTag = "settings_group_student_id_format",
                                            onClick = { pushChromePage(SettingsChromePage.STUDENT_ID_FORMAT) }
                                        )
                                        ChromeRowDivider()
                                        ChromePreferenceRow(
                                            title = "অধিদপ্তর লোগো",
                                            subtitle = "সক্রিয়: $activeLogoLabel",
                                            icon = Icons.Rounded.Image,
                                            badgeText = "কভার",
                                            testTag = "settings_group_logo",
                                            onClick = { pushChromePage(SettingsChromePage.LOGO) }
                                        )
                                        ChromeRowDivider()
                                        ChromePreferenceRow(
                                            title = "কাস্টম ফিল্ড",
                                            subtitle = customFieldsSubtitle,
                                            icon = Icons.Rounded.Description,
                                            badgeText = "${bn(s.customFields.size.toString())}টি",
                                            testTag = "settings_group_custom_fields",
                                            onClick = { pushChromePage(SettingsChromePage.CUSTOM_FIELDS) }
                                        )
                                    }

                                    ChromeSectionTitle("ডাটা ও ব্যাকআপ")
                                    ChromePreferenceGroup {
                                        ChromePreferenceRow(
                                            title = "অটো ব্যাকআপ ও সিঙ্ক",
                                            subtitle = backupSubtitle,
                                            icon = Icons.Rounded.Backup,
                                            badgeText = syncHeaderBadge.labelBn,
                                            badgeColor = syncBadgeTextColor,
                                            badgeContainerColor = syncBadgeBg,
                                            testTag = "settings_group_backup",
                                            onClick = { pushChromePage(SettingsChromePage.BACKUP) }
                                        )
                                        ChromeRowDivider()
                                        ChromePreferenceRow(
                                            title = "PDF, CSV ও JSON",
                                            subtitle = "মোট ${bn(students.size.toString())} জন শিক্ষার্থীর ফাইল",
                                            icon = Icons.Rounded.UploadFile,
                                            badgeText = "ফাইল",
                                            testTag = "settings_group_csv_json",
                                            onClick = { pushChromePage(SettingsChromePage.CSV_JSON) }
                                        )
                                        if (isAdmin) {
                                            ChromeRowDivider()
                                            ChromePreferenceRow(
                                                title = "ডাটা রিসেট ও মুছে ফেলা",
                                                subtitle = "শ্রেণি, বিষয়, বেসিক তথ্য বা সম্পূর্ণ ডাটা রিসেট (ফিঙ্গারপ্রিন্ট সুরক্ষিত)",
                                                icon = Icons.Rounded.WarningAmber,
                                                iconTint = RoseDanger,
                                                titleColor = RoseDanger,
                                                badgeText = "সতর্কতা",
                                                badgeColor = RoseDanger,
                                                badgeContainerColor = RoseBg,
                                                testTag = "settings_group_danger",
                                                onClick = { pushChromePage(SettingsChromePage.DANGER) }
                                            )
                                        }
                                    }

                                    ChromeSectionTitle("AI ও অ্যাকাউন্ট")
                                    ChromePreferenceGroup {
                                        ChromePreferenceRow(
                                            title = "Gemini AI",
                                            subtitle = aiSubtitle,
                                            icon = Icons.Rounded.AutoAwesome,
                                            badgeText = aiBadgeText,
                                            badgeColor = aiBadgeColor,
                                            badgeContainerColor = aiBadgeBg,
                                            testTag = "settings_group_aiproxy",
                                            onClick = { pushChromePage(SettingsChromePage.AI_MODELS) }
                                        )
                                        ChromeRowDivider()
                                        ChromePreferenceRow(
                                            title = "অ্যাকাউন্ট",
                                            subtitle = if (showCollaborationUi) "সেশন ও নিরাপত্তা · বিদ্যালয় ত্যাগ · অ্যাপ তথ্য" else "সেশন ও নিরাপত্তা · অ্যাপ তথ্য",
                                            icon = Icons.Rounded.AccountCircle,
                                            badgeText = "১.০.০",
                                            testTag = "settings_group_account",
                                            onClick = { pushChromePage(SettingsChromePage.ACCOUNT) }
                                        )
                                    }
                                }

                                SettingsChromePage.SCHOOL -> {
                                    val effectiveAgeBaseDateMenu = remember(s) {
                                        StudentProfileHelper.resolveEffectiveAgeBaseDate(s)
                                    }
                                    ChromePreferenceGroup {
                                        ChromePreferenceRow(
                                            title = "বিদ্যালয়ের পরিচিতি",
                                            subtitle = "${s.school.ifBlank { "নাম সেট করুন" }}${if (s.schoolAddress.isNotBlank()) " · ${s.schoolAddress}" else ""}",
                                            icon = Icons.Rounded.School,
                                            testTag = "settings_school_menu_identity",
                                            onClick = { pushChromePage(SettingsChromePage.SCHOOL_IDENTITY) }
                                        )
                                        ChromeRowDivider()
                                        ChromePreferenceRow(
                                            title = "শিক্ষাবর্ষ ও নতুন বছর",
                                            subtitle = "সক্রিয়: ${bn(s.year)} · ${bn(multiYearState.sessions.size.coerceAtLeast(1).toString())}টি বছর সংরক্ষিত",
                                            icon = Icons.Rounded.History,
                                            badgeText = bn(s.year),
                                            testTag = "settings_school_menu_year",
                                            onClick = { pushChromePage(SettingsChromePage.SCHOOL_YEAR) }
                                        )
                                        ChromeRowDivider()
                                        ChromePreferenceRow(
                                            title = "বয়স ও অর্থবছর",
                                            subtitle = "বেস: ${effectiveAgeBaseDateMenu.toBnDdMmYyyy()} · অর্থবছর: ${fiscalYearRangeLabelBn(fiscalStartMonth)}",
                                            icon = Icons.Rounded.Cake,
                                            testTag = "settings_school_menu_age_fiscal",
                                            onClick = { pushChromePage(SettingsChromePage.SCHOOL_AGE_FISCAL) }
                                        )
                                    }
                                }

                                SettingsChromePage.SCHOOL_IDENTITY -> {
                                    ChromeSubpageCard(verticalSpacing = 10.dp) {
                                        ChromeTextField(
                                            value = s.school,
                                            onValueChange = { if (isAdmin) s = s.copy(school = it) },
                                            enabled = isAdmin,
                                            label = { Text("বিদ্যালয়ের নাম") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().testTag("settings_school_input")
                                        )
                                        ChromeTextField(
                                            value = s.schoolAddress,
                                            onValueChange = { if (isAdmin) s = s.copy(schoolAddress = it) },
                                            enabled = isAdmin,
                                            label = { Text("বিদ্যালয়ের ঠিকানা (ফ্রন্ট ও ব্যাক কভারে মুদ্রিত হবে)") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().testTag("settings_address_input")
                                        )
                                        if (isAdmin && (s.school != settings.school || s.schoolAddress != settings.schoolAddress)) {
                                            Button(
                                                onClick = {
                                                    onUpdateSettings(s)
                                                    onShowMessage("বিদ্যালয়ের তথ্য সংরক্ষিত হয়েছে")
                                                },
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_save_school_btn")
                                            ) {
                                                Text("বিদ্যালয়ের তথ্য সংরক্ষণ করুন")
                                            }
                                        }
                                    }
                                }

                                SettingsChromePage.SCHOOL_YEAR -> {
                                    ChromeSubpageCard {
                                        SettingsAcademicYearCard(
                                            viewedYear = s.year,
                                            multiYearState = multiYearState,
                                            isAdmin = isAdmin,
                                            isViewingArchivedYear = isViewingArchivedYear,
                                            isYearEditLocked = isYearEditLocked,
                                            onSelectAcademicYear = onSelectAcademicYear,
                                            onRequestUnlockYear = onRequestUnlockYear,
                                            onRelockYear = onRelockYear,
                                            onOpenSwitchYearSetup = { showSwitchYearSetupDialog = true },
                                            onOpenPromotionWizard = onOpenPromotionWizard
                                        )
                                    }
                                }

                                SettingsChromePage.SCHOOL_AGE_FISCAL -> {
                                    val effectiveAgeBaseDate = remember(s) {
                                        StudentProfileHelper.resolveEffectiveAgeBaseDate(s)
                                    }
                                    val isCustomAgeBaseDate = remember(s.resultRules.ageBaseDate) {
                                        StudentProfileHelper.parseDateTriple(s.resultRules.ageBaseDate) != null
                                    }
                                    val academicYearNum = remember(s.year) {
                                        StudentProfileHelper.resolveAcademicYearNumber(s)
                                    }
                                    val todayDate = remember { StudentProfileHelper.todayLocalDate() }
                                    val todaySelected = isCustomAgeBaseDate && effectiveAgeBaseDate == todayDate

                                    ChromeSectionTitle("বয়স গণনার বেস তারিখ")
                                    ChromeSubpageCard(
                                        verticalSpacing = 14.dp,
                                        modifier = Modifier.testTag("settings_age_base_date_card")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            Surface(
                                                color = TealSoft,
                                                shape = CircleShape,
                                                modifier = Modifier.size(46.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.Rounded.Cake,
                                                        contentDescription = null,
                                                        tint = TealDark,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = effectiveAgeBaseDate.toBnDdMmYyyy(),
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TealDark
                                                )
                                                Text(
                                                    text = if (isCustomAgeBaseDate) "নির্ধারিত কাস্টম তারিখ" else "স্বয়ংক্রিয় · ১ জানুয়ারি ${bn(academicYearNum.toString())}",
                                                    fontSize = 12.5.sp,
                                                    color = SlateMuted
                                                )
                                            }
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            FilledTonalButton(
                                                onClick = { showAgeBaseDatePicker = true },
                                                enabled = isAdmin,
                                                shape = RoundedCornerShape(50),
                                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("settings_pick_age_base_date_btn")
                                            ) {
                                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = TealDark, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("তারিখ বাছাই", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                            Surface(
                                                color = if (!isCustomAgeBaseDate) TealPrimary else MaterialTheme.colorScheme.surfaceVariant,
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable(enabled = isAdmin) {
                                                        val updatedRules = s.resultRules.copy(ageBaseDate = "")
                                                        s = s.copy(resultRules = updatedRules)
                                                        onUpdateResultRules(updatedRules)
                                                        val autoDate = StudentProfileHelper.resolveEffectiveAgeBaseDate(s)
                                                        onShowMessage("বেস তারিখ স্বয়ংক্রিয় (${autoDate.toBnDdMmYyyy()}) করা হয়েছে")
                                                    }
                                                    .testTag("settings_age_base_jan1_btn")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                                ) {
                                                    Text(
                                                        text = "১ জানু ${bn(academicYearNum.toString())}",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (!isCustomAgeBaseDate) MaterialTheme.colorScheme.onPrimary else SlateText
                                                    )
                                                }
                                            }
                                            Surface(
                                                color = if (todaySelected) TealPrimary else MaterialTheme.colorScheme.surfaceVariant,
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable(enabled = isAdmin) {
                                                        val pickedStr = todayDate.toAsciiDdMmYyyy()
                                                        val updatedRules = s.resultRules.copy(ageBaseDate = pickedStr)
                                                        s = s.copy(resultRules = updatedRules)
                                                        onUpdateResultRules(updatedRules)
                                                        onShowMessage("বেস তারিখ আজকের তারিখ (${todayDate.toBnDdMmYyyy()}) নির্ধারিত হয়েছে")
                                                    }
                                                    .testTag("settings_age_base_today_btn")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                                ) {
                                                    Text(
                                                        text = "আজ",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (todaySelected) MaterialTheme.colorScheme.onPrimary else SlateText
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    ChromeSectionTitle("মাসিক রিটার্নের সরকারি অর্থবছর")
                                    ChromePreferenceGroup {
                                        ChromeOptionDropdownRow(
                                            title = "অর্থবছরের শুরু মাস",
                                            valueText = "${RETURN_MONTH_NAMES_BN[(fiscalStartMonth - 1).coerceIn(0, 11)]} (${fiscalYearRangeLabelBn(fiscalStartMonth)})",
                                            subtitle = "নৈমিত্তিক ছুটি ও বার্ষিক রিটার্নের হিসাব",
                                            icon = Icons.Rounded.CalendarMonth,
                                            options = (1..12).toList(),
                                            isSelected = { fiscalStartMonth == it },
                                            optionLabel = { monthNum ->
                                                "${RETURN_MONTH_NAMES_BN[monthNum - 1]} (${fiscalYearRangeLabelBn(monthNum)})"
                                            },
                                            enabled = isAdmin,
                                            onSelect = { monthNum ->
                                                fiscalStartMonth = monthNum
                                                MonthlyReturnLocalStore.saveFiscalYearStartMonth(ctx, monthNum)
                                                onShowMessage("অর্থবছরের শুরু মাস: ${fiscalYearRangeLabelBn(monthNum)}")
                                            },
                                            testTag = "settings_fiscal_year_dropdown",
                                            optionTestTag = { monthNum -> "settings_fiscal_month_$monthNum" }
                                        )
                                        if (fiscalStartMonth != DEFAULT_FISCAL_YEAR_START_MONTH && isAdmin) {
                                            ChromeRowDivider()
                                            ChromePreferenceRow(
                                                title = "ডিফল্ট অর্থবছরে ফিরুন",
                                                subtitle = "জুলাই–জুন নির্ধারণ করুন",
                                                icon = Icons.Rounded.Refresh,
                                                testTag = "settings_fiscal_reset_july_btn",
                                                onClick = {
                                                    fiscalStartMonth = DEFAULT_FISCAL_YEAR_START_MONTH
                                                    MonthlyReturnLocalStore.saveFiscalYearStartMonth(ctx, DEFAULT_FISCAL_YEAR_START_MONTH)
                                                    onShowMessage("সরকারি বছর নির্ধারিত হয়েছে: ${fiscalYearRangeLabelBn(DEFAULT_FISCAL_YEAR_START_MONTH)}")
                                                }
                                            )
                                        }
                                    }
                                }

                                SettingsChromePage.COLLAB -> {
                                    if (activeSchool != null) {
                                        ChromeSectionTitle("আমন্ত্রণ কোড")
                                        Surface(
                                            color = TealContainer.copy(alpha = 0.5f),
                                            shape = RoundedCornerShape(28.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 20.dp, vertical = 20.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Text(
                                                    text = "নতুন শিক্ষককে যুক্ত করতে এই কোডটি দিন",
                                                    fontSize = 12.5.sp,
                                                    color = SlateMuted
                                                )
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                                    shape = RoundedCornerShape(18.dp)
                                                ) {
                                                    Text(
                                                        text = activeSchool.joinCode,
                                                        fontSize = 26.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = TealDark,
                                                        letterSpacing = 4.sp,
                                                        modifier = Modifier
                                                            .padding(horizontal = 24.dp, vertical = 12.dp)
                                                            .testTag("settings_join_code_text")
                                                    )
                                                }
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Button(
                                                        onClick = {
                                                            clipboard.setText(AnnotatedString(activeSchool.joinCode))
                                                            onShowMessage("স্কুল কোড কপি হয়েছে: ${activeSchool.joinCode}")
                                                        },
                                                        shape = RoundedCornerShape(50),
                                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("settings_copy_code_btn")
                                                    ) {
                                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(17.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("কোড কপি", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                                    }
                                                    if (isAdmin) {
                                                        FilledTonalButton(
                                                            onClick = { askRegenerateCode = true },
                                                            shape = RoundedCornerShape(50),
                                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                                            modifier = Modifier
                                                                .heightIn(min = 48.dp)
                                                                .testTag("settings_regen_code_btn")
                                                        ) {
                                                            Icon(Icons.Rounded.Refresh, contentDescription = "নতুন কোড তৈরি করুন", tint = TealDark, modifier = Modifier.size(18.dp))
                                                            Spacer(Modifier.width(6.dp))
                                                            Text("নতুন কোড", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        ChromePreferenceGroup {
                                            ChromePreferenceRow(
                                                title = "অ্যাডমিন অনুমোদন",
                                                subtitle = "সর্বদা চালু · অনুমোদন ছাড়া কেউ যুক্ত হতে পারবে না",
                                                icon = Icons.Rounded.Security,
                                                badgeText = "সক্রিয়",
                                                testTag = "settings_collab_approval_status",
                                                onClick = {}
                                            )
                                        }

                                        if (isAdmin && joinRequests.isNotEmpty()) {
                                            ChromeSectionTitle("অপেক্ষমান যোগদানের অনুরোধ (${bn(joinRequests.size.toString())})")
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                joinRequests.forEach { req ->
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.surface,
                                                        shape = RoundedCornerShape(24.dp),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(16.dp),
                                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                            ) {
                                                                Surface(
                                                                    color = AmberBg,
                                                                    shape = CircleShape,
                                                                    modifier = Modifier.size(42.dp)
                                                                ) {
                                                                    Box(contentAlignment = Alignment.Center) {
                                                                        Text(
                                                                            text = req.displayName.firstOrNull()?.toString() ?: "শ",
                                                                            fontSize = 17.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = AmberNotice
                                                                        )
                                                                    }
                                                                }
                                                                Column(Modifier.weight(1f)) {
                                                                    Text(
                                                                        text = req.displayName.ifBlank { "শিক্ষক" },
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        fontSize = 15.sp,
                                                                        color = SlateText
                                                                    )
                                                                    if (req.email.isNotBlank()) {
                                                                        Text(req.email, fontSize = 12.5.sp, color = SlateMuted)
                                                                    }
                                                                }
                                                            }
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                            ) {
                                                                Surface(
                                                                    color = RoseBg,
                                                                    shape = RoundedCornerShape(50),
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .heightIn(min = 48.dp)
                                                                        .clip(RoundedCornerShape(50))
                                                                        .clickable { onRejectJoinRequest(req.uid) }
                                                                ) {
                                                                    Box(contentAlignment = Alignment.Center) {
                                                                        Text("বাতিল", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RoseDanger)
                                                                    }
                                                                }
                                                                Button(
                                                                    onClick = { pendingApproveRequest = req },
                                                                    shape = RoundedCornerShape(50),
                                                                    modifier = Modifier.weight(1.5f).heightIn(min = 48.dp)
                                                                ) {
                                                                    Text("অনুমোদন ও অ্যাক্সেস", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                SettingsChromePage.MEMBERS -> {
                                    if (activeSchool != null) {
                                        ChromeSectionTitle("সদস্য তালিকা (${bn(activeSchool.members.size.toString())} জন)")
                                        ChromePreferenceGroup {
                                            activeSchool.members.forEachIndexed { idx, member ->
                                                if (idx > 0) ChromeRowDivider()
                                                val memberIsOwner = member.uid == activeSchool.ownerUid
                                                val isSelf = member.uid == currentUserId
                                                val roleLabel = if (memberIsOwner) "প্রতিষ্ঠাতা" else member.role.labelBn
                                                val accessSubtitle = if (member.role == MemberRole.ADMIN) {
                                                    "পূর্ণ অ্যাডমিন অ্যাক্সেস"
                                                } else {
                                                    member.permissions.summaryBn()
                                                }
                                                val subtitleParts = buildList {
                                                    if (member.email.isNotBlank()) add(member.email)
                                                    add(accessSubtitle)
                                                }.joinToString(" · ")
                                                ChromePreferenceRow(
                                                    title = member.name.ifBlank { "শিক্ষক" } + if (isSelf) " (আপনি)" else "",
                                                    subtitle = subtitleParts,
                                                    icon = if (member.role == MemberRole.ADMIN) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Person,
                                                    badgeText = roleLabel,
                                                    badgeColor = if (member.role == MemberRole.ADMIN) TealDark else SlateMuted,
                                                    badgeContainerColor = if (member.role == MemberRole.ADMIN) TealContainer else MaterialTheme.colorScheme.surfaceVariant,
                                                    testTag = "settings_member_row_${member.uid}",
                                                    onClick = {
                                                        selectedMemberUid = member.uid
                                                        pushChromePage(SettingsChromePage.MEMBER_DETAIL)
                                                    }
                                                )
                                            }
                                        }
                                    } else {
                                        ChromeSubpageCard {
                                            Text("কোনো সক্রিয় বিদ্যালয় যুক্ত নেই।", fontSize = 13.sp, color = SlateMuted)
                                        }
                                    }
                                }

                                SettingsChromePage.MEMBER_DETAIL -> {
                                    val member = activeSchool?.members?.firstOrNull { it.uid == selectedMemberUid }
                                    if (activeSchool != null && member != null) {
                                        val memberIsOwner = member.uid == activeSchool.ownerUid
                                        val isSelf = member.uid == currentUserId
                                        val roleLabel = if (memberIsOwner) "প্রতিষ্ঠাতা" else member.role.labelBn
                                        ChromeSectionTitle("সদস্যের পরিচয় ও ভূমিকা")
                                        ChromeSubpageCard(verticalSpacing = 10.dp) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Surface(
                                                    color = if (member.role == MemberRole.ADMIN) TealContainer else MaterialTheme.colorScheme.surfaceVariant,
                                                    shape = RoundedCornerShape(50),
                                                    modifier = Modifier.size(44.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = if (member.role == MemberRole.ADMIN) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Person,
                                                            contentDescription = null,
                                                            tint = if (member.role == MemberRole.ADMIN) TealDark else SlateMuted,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    }
                                                }
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        text = member.name.ifBlank { "শিক্ষক" } + if (isSelf) " (আপনি)" else "",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 15.sp,
                                                        color = SlateText,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (member.email.isNotBlank()) {
                                                        Text(member.email, fontSize = 12.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                                Surface(
                                                    color = if (member.role == MemberRole.ADMIN) TealContainer else MaterialTheme.colorScheme.surfaceVariant,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = roleLabel,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (member.role == MemberRole.ADMIN) TealDark else SlateMuted,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                            Surface(
                                                color = if (member.role == MemberRole.ADMIN) TealSoft else MaterialTheme.colorScheme.surfaceVariant,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text("ডেটা অ্যাক্সেস ও অনুমতি", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
                                                    Text(
                                                        text = if (member.role == MemberRole.ADMIN) "পূর্ণ অ্যাডমিন অ্যাক্সেস" else member.permissions.summaryBn(),
                                                        fontSize = 12.5.sp,
                                                        color = SlateText
                                                    )
                                                }
                                            }
                                        }
                                        if (isAdmin && !memberIsOwner && !isSelf) {
                                            ChromeSectionTitle("অনুমতি ও পরিচালনা")
                                            ChromeSubpageCard(verticalSpacing = 8.dp) {
                                                if (member.role == MemberRole.TEACHER) {
                                                    FilledTonalButton(
                                                        onClick = { pendingEditMember = member },
                                                        shape = RoundedCornerShape(50),
                                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_member_edit_permissions_btn")
                                                    ) {
                                                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                                        Spacer(Modifier.size(6.dp))
                                                        Text("অ্যাক্সেস / অনুমতি পরিবর্তন করুন", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                                    }
                                                }
                                                val nextRole = if (member.role == MemberRole.ADMIN) MemberRole.TEACHER else MemberRole.ADMIN
                                                OutlinedButton(
                                                    onClick = { onUpdateMemberRole(member.uid, nextRole) },
                                                    shape = RoundedCornerShape(50),
                                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_member_toggle_role_btn")
                                                ) {
                                                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.size(6.dp))
                                                    Text(if (nextRole == MemberRole.ADMIN) "অ্যাডমিন বানান" else "শিক্ষক বানান", fontSize = 13.sp)
                                                }
                                                OutlinedButton(
                                                    onClick = { pendingRemoveMember = member },
                                                    shape = RoundedCornerShape(50),
                                                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.5f)),
                                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_member_remove_btn")
                                                ) {
                                                    Icon(Icons.Rounded.PersonRemove, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.size(6.dp))
                                                    Text("সদস্য অপসারণ করুন", fontSize = 13.sp, color = RoseDanger)
                                                }
                                            }
                                        } else {
                                            ChromeSubpageFooterNote(
                                                when {
                                                    memberIsOwner -> "বিদ্যালয়ের প্রতিষ্ঠাতার ভূমিকা পরিবর্তন বা অপসারণ করা যায় না।"
                                                    isSelf -> "নিজের ভূমিকা বা অ্যাক্সেস এখান থেকে পরিবর্তন করা যায় না।"
                                                    else -> "সদস্যের ভূমিকা ও অনুমতি পরিবর্তনের জন্য অ্যাডমিন অ্যাক্সেস প্রয়োজন।"
                                                }
                                            )
                                        }
                                    } else {
                                        ChromeSubpageCard {
                                            Text("নির্বাচিত সদস্যটি এখন তালিকায় নেই।", fontSize = 13.sp, color = SlateMuted)
                                        }
                                    }
                                }

                                SettingsChromePage.SIGNATURES -> {
                                    SettingsSignatureHubContent(
                                        students = students,
                                        settings = s,
                                        isAdmin = isAdmin,
                                        signatureVersion = signatureVersion,
                                        highlightedClassId = highlightedSigClassId,
                                        onUpdateSettings = { next ->
                                            s = next
                                            onUpdateSettings(next)
                                        },
                                        onRequestAddCustomClass = { showAddCustomClassDialog = true },
                                        onRequestRemoveCustomClass = { cc -> pendingRemoveCustomClass = cc },
                                        onSignatureChanged = onSignatureChanged,
                                        onShowMessage = onShowMessage
                                    )
                                }

                                SettingsChromePage.RULES,
                                SettingsChromePage.RULES_PRESETS,
                                SettingsChromePage.RULES_PASS,
                                SettingsChromePage.RULES_CORE_SUBJECTS,
                                SettingsChromePage.RULES_MERIT,
                                SettingsChromePage.RULES_ATTENDANCE_TERM,
                                SettingsChromePage.RULES_GUIDELINES -> {
                                    SettingsRulesTab(
                                        rules = settings.resultRules,
                                        isAdmin = isAdmin,
                                        onUpdateRules = { nextRules ->
                                            s = s.copy(resultRules = nextRules)
                                            onUpdateResultRules(nextRules)
                                        },
                                        onShowMessage = onShowMessage,
                                        activeRuleGroupKey = page.ruleGroupKey,
                                        onOpenRuleGroup = { ruleKey ->
                                            pushChromePage(chromePageForRuleGroup(ruleKey))
                                        }
                                    )
                                }

                                SettingsChromePage.THEME -> {
                                    val themeOptions = listOf(
                                        Triple(com.kgps.result.ui.theme.AppThemeMode.SYSTEM, Icons.Rounded.BrightnessAuto, "settings_theme_mode_system"),
                                        Triple(com.kgps.result.ui.theme.AppThemeMode.LIGHT, Icons.Rounded.LightMode, "settings_theme_mode_light"),
                                        Triple(com.kgps.result.ui.theme.AppThemeMode.DARK, Icons.Rounded.DarkMode, "settings_theme_mode_dark")
                                    )
                                    val activeThemeIcon = themeOptions.firstOrNull { it.first == appThemeMode }?.second ?: Icons.Rounded.BrightnessAuto

                                    // Visual theme swatch preview
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(26.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(18.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            Surface(
                                                color = TealContainer,
                                                shape = RoundedCornerShape(18.dp),
                                                modifier = Modifier.size(56.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = activeThemeIcon,
                                                        contentDescription = null,
                                                        tint = TealDark,
                                                        modifier = Modifier.size(28.dp)
                                                    )
                                                }
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = appThemeMode.labelBn,
                                                    fontSize = 17.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SlateText
                                                )
                                                Text(
                                                    text = appThemeMode.descriptionBn,
                                                    fontSize = 12.5.sp,
                                                    color = SlateMuted,
                                                    lineHeight = 17.sp
                                                )
                                            }
                                        }
                                    }

                                    ChromeDropdownCard(
                                        title = "অ্যাপ থিম নির্বাচন",
                                        valueText = appThemeMode.labelBn,
                                        icon = activeThemeIcon,
                                        options = themeOptions,
                                        isSelected = { it.first == appThemeMode },
                                        optionLabel = { it.first.labelBn },
                                        optionSubtitle = { it.first.descriptionBn },
                                        optionLeadingContent = { (_, modeIcon, _) ->
                                            Icon(
                                                imageVector = modeIcon,
                                                contentDescription = null,
                                                tint = TealDark,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        onSelect = { (modeOption, _, _) -> onSelectAppThemeMode(modeOption) },
                                        testTag = "settings_theme_mode_dropdown",
                                        optionTestTag = { it.third }
                                    )

                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(24.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            themeOptions.forEach { (modeOption, modeIcon, modeTag) ->
                                                val selected = appThemeMode == modeOption
                                                Surface(
                                                    color = if (selected) TealPrimary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                                    shape = RoundedCornerShape(18.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 58.dp)
                                                        .clip(RoundedCornerShape(18.dp))
                                                        .clickable { onSelectAppThemeMode(modeOption) }
                                                        .testTag("${modeTag}_pill")
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = modeIcon,
                                                            contentDescription = null,
                                                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else SlateMuted,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Text(
                                                            text = modeOption.labelBn,
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else SlateText,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                SettingsChromePage.FONTS_MENU -> {
                                    ChromeScriptShowcaseCard(
                                        badgeLabel = "মিশ্র ফন্ট প্রিভিউ (অ্যাপ)",
                                        headline = "পাঠশালা · Class 3 (2026)",
                                        subline = "রোল 01 — মিতু · প্রাপ্ত নম্বর 92 · GPA A+",
                                        bnFamily = activeAppBnFamily,
                                        enFamily = activeAppEnFamily,
                                        buildMixedText = ::buildMixedScriptAnnotatedString
                                    )
                                    ChromePreferenceGroup {
                                        ChromePreferenceRow(
                                            title = "অ্যাপ ফন্ট",
                                            subtitle = "বাংলা: $activeAppBnFontLabel · ইংরেজি: $activeAppEnFontLabel",
                                            icon = Icons.Rounded.TextFields,
                                            testTag = "settings_menu_app_fonts",
                                            onClick = { pushChromePage(SettingsChromePage.APP_FONTS_MENU) }
                                        )
                                        ChromeRowDivider()
                                        ChromePreferenceRow(
                                            title = "PDF ফন্ট",
                                            subtitle = "বাংলা: $activePdfBnFontLabel · ইংরেজি: $activePdfEnFontLabel",
                                            icon = Icons.Rounded.FontDownload,
                                            testTag = "settings_menu_pdf_fonts",
                                            onClick = { pushChromePage(SettingsChromePage.PDF_FONTS_MENU) }
                                        )
                                    }
                                }

                                SettingsChromePage.APP_FONTS_MENU -> {
                                    ChromeScriptShowcaseCard(
                                        badgeLabel = "লাইভ মিশ্র প্রিভিউ (অ্যাপ UI)",
                                        headline = "শ্রেণি: Class 3 · রোল 01",
                                        subline = "মিতু আক্তার — GPA A+ · শিক্ষাবর্ষ 2026",
                                        bnFamily = activeAppBnFamily,
                                        enFamily = activeAppEnFamily,
                                        buildMixedText = ::buildMixedScriptAnnotatedString
                                    )
                                    ChromePreferenceGroup {
                                        ChromeOptionDropdownRow(
                                            title = "বাংলা ফন্ট",
                                            valueText = activeAppBnFontLabel,
                                            icon = Icons.Rounded.TextFields,
                                            valueFontFamily = activeAppBnFamily,
                                            options = BENGALI_APP_FONT_LIST,
                                            isSelected = { it.id == appFontId },
                                            optionLabel = { it.labelBn },
                                            optionSubtitle = { "নমুনা: পাঠশালা — ১ম থেকে ৫ম শ্রেণি" },
                                            optionFontFamily = { appComposeFontFamily(it.id) },
                                            testTag = "settings_menu_app_font_bn",
                                            optionTestTag = { "settings_app_font_${it.id}" },
                                            onSelect = { font -> onSelectAppFont(font.id) }
                                        )
                                        ChromeRowDivider()
                                        ChromeOptionDropdownRow(
                                            title = "ইংরেজি ও সংখ্যা ফন্ট",
                                            valueText = activeAppEnFontLabel,
                                            icon = Icons.Rounded.TextFields,
                                            valueFontFamily = activeAppEnFamily,
                                            options = ENGLISH_APP_FONT_LIST,
                                            isSelected = { it.id == appEnglishFontId },
                                            optionLabel = { it.labelBn },
                                            optionSubtitle = { "Sample: Roll 05 · Grade A+ · 2026" },
                                            optionFontFamily = { appComposeFontFamily(it.id) },
                                            testTag = "settings_menu_app_font_en",
                                            optionTestTag = { "settings_app_font_${it.id}" },
                                            onSelect = { font -> onSelectAppEnglishFont(font.id) }
                                        )
                                    }
                                }

                                SettingsChromePage.PDF_FONTS_MENU -> {
                                    ChromeScriptShowcaseCard(
                                        badgeLabel = "লাইভ মিশ্র প্রিভিউ (PDF)",
                                        headline = "ফাঁকা শিট / Progress Report",
                                        subline = "Roll 05 · REF:C3-BAN · Grade A+",
                                        bnFamily = activePdfBnFamily,
                                        enFamily = activePdfEnFamily,
                                        buildMixedText = ::buildMixedScriptAnnotatedString
                                    )
                                    ChromePreferenceGroup {
                                        ChromeOptionDropdownRow(
                                            title = "PDF বাংলা ফন্ট",
                                            valueText = activePdfBnFontLabel,
                                            icon = Icons.Rounded.FontDownload,
                                            valueFontFamily = activePdfBnFamily,
                                            options = BENGALI_PDF_FONT_LIST,
                                            isSelected = { it.id == s.pdfFont },
                                            optionLabel = { it.labelBn },
                                            optionSubtitle = { "নমুনা: প্রগতি প্রতিবেদন ও মূল্যায়ন ফলাফল" },
                                            optionFontFamily = { font ->
                                                FontFamily(androidx.compose.ui.text.font.Typeface(PdfGen.resolveTypeface(ctx, font.id, false)))
                                            },
                                            testTag = "settings_menu_pdf_font_bn",
                                            optionTestTag = { "settings_font_${it.id}" },
                                            onSelect = { font ->
                                                val next = s.copy(pdfFont = font.id)
                                                s = next
                                                onUpdateSettings(next)
                                            }
                                        )
                                        ChromeRowDivider()
                                        ChromeOptionDropdownRow(
                                            title = "PDF ইংরেজি ও কোড ফন্ট",
                                            valueText = activePdfEnFontLabel,
                                            icon = Icons.Rounded.FontDownload,
                                            valueFontFamily = activePdfEnFamily,
                                            options = ENGLISH_PDF_FONT_LIST,
                                            isSelected = { it.id == s.pdfEnglishFont },
                                            optionLabel = { it.labelBn },
                                            optionSubtitle = { "Sample: REF:C3-BAN · Roll 05 · A+" },
                                            optionFontFamily = { font ->
                                                FontFamily(androidx.compose.ui.text.font.Typeface(PdfGen.resolveTypeface(ctx, font.id, false)))
                                            },
                                            testTag = "settings_menu_pdf_font_en",
                                            optionTestTag = { "settings_font_${it.id}" },
                                            onSelect = { font ->
                                                val next = s.copy(pdfEnglishFont = font.id)
                                                s = next
                                                onUpdateSettings(next)
                                            }
                                        )
                                    }
                                }

                                SettingsChromePage.APP_FONT_BN -> {
                                    ChromeScriptShowcaseCard(
                                        badgeLabel = "লাইভ প্রিভিউ (অ্যাপ বাংলা)",
                                        headline = "পাঠশালা — ১ম থেকে ৫ম শ্রেণি",
                                        subline = "শ্রেণি: Class 3 · রোল 01 — মিতু (GPA A+ 2026)",
                                        bnFamily = activeAppBnFamily,
                                        enFamily = activeAppEnFamily,
                                        buildMixedText = ::buildMixedScriptAnnotatedString
                                    )
                                    ChromeDropdownCard(
                                        title = "অ্যাপ বাংলা ফন্ট নির্বাচন",
                                        valueText = activeAppBnFontLabel,
                                        icon = Icons.Rounded.TextFields,
                                        valueFontFamily = activeAppBnFamily,
                                        options = BENGALI_APP_FONT_LIST,
                                        isSelected = { it.id == appFontId },
                                        optionLabel = { it.labelBn },
                                        optionSubtitle = { it.descriptionBn },
                                        optionFontFamily = { appComposeFontFamily(it.id) },
                                        testTag = "settings_app_font_bn_dropdown",
                                        optionTestTag = { "settings_app_font_${it.id}" },
                                        onSelect = { font -> onSelectAppFont(font.id) }
                                    )
                                }

                                SettingsChromePage.APP_FONT_EN -> {
                                    ChromeScriptShowcaseCard(
                                        badgeLabel = "লাইভ প্রিভিউ (অ্যাপ ইংরেজি ও সংখ্যা)",
                                        headline = "Roll 05 · Grade A+ · 2026",
                                        subline = "শ্রেণি: Class 3 · GPA 5.00",
                                        bnFamily = activeAppBnFamily,
                                        enFamily = activeAppEnFamily,
                                        buildMixedText = ::buildMixedScriptAnnotatedString
                                    )
                                    ChromeDropdownCard(
                                        title = "অ্যাপ ইংরেজি ফন্ট নির্বাচন",
                                        valueText = activeAppEnFontLabel,
                                        icon = Icons.Rounded.TextFields,
                                        valueFontFamily = activeAppEnFamily,
                                        options = ENGLISH_APP_FONT_LIST,
                                        isSelected = { it.id == appEnglishFontId },
                                        optionLabel = { it.labelBn },
                                        optionSubtitle = { it.descriptionBn },
                                        optionFontFamily = { appComposeFontFamily(it.id) },
                                        testTag = "settings_app_font_en_dropdown",
                                        optionTestTag = { "settings_app_font_${it.id}" },
                                        onSelect = { font -> onSelectAppEnglishFont(font.id) }
                                    )
                                }

                                SettingsChromePage.PDF_FONT_BN -> {
                                    ChromeScriptShowcaseCard(
                                        badgeLabel = "লাইভ প্রিভিউ (PDF বাংলা)",
                                        headline = "প্রগতি প্রতিবেদন ও মূল্যায়ন ফলাফল",
                                        subline = "ফাঁকা শিট / Progress Report · Roll 05 · Grade A+",
                                        bnFamily = activePdfBnFamily,
                                        enFamily = activePdfEnFamily,
                                        buildMixedText = ::buildMixedScriptAnnotatedString
                                    )
                                    ChromeDropdownCard(
                                        title = "PDF বাংলা ফন্ট নির্বাচন",
                                        valueText = activePdfBnFontLabel,
                                        icon = Icons.Rounded.FontDownload,
                                        valueFontFamily = activePdfBnFamily,
                                        options = BENGALI_PDF_FONT_LIST,
                                        isSelected = { it.id == s.pdfFont },
                                        optionLabel = { it.labelBn },
                                        optionSubtitle = { it.descriptionBn },
                                        optionFontFamily = { font ->
                                            FontFamily(androidx.compose.ui.text.font.Typeface(PdfGen.resolveTypeface(ctx, font.id, false)))
                                        },
                                        testTag = "settings_pdf_font_bn_dropdown",
                                        optionTestTag = { "settings_font_${it.id}" },
                                        onSelect = { font ->
                                            val next = s.copy(pdfFont = font.id)
                                            s = next
                                            onUpdateSettings(next)
                                        }
                                    )
                                }

                                SettingsChromePage.PDF_FONT_EN -> {
                                    ChromeScriptShowcaseCard(
                                        badgeLabel = "লাইভ প্রিভিউ (PDF ইংরেজি ও কোড)",
                                        headline = "REF:C3-BAN · Roll 05 · A+",
                                        subline = "Progress Report · Academic Year 2026",
                                        bnFamily = activePdfBnFamily,
                                        enFamily = activePdfEnFamily,
                                        buildMixedText = ::buildMixedScriptAnnotatedString
                                    )
                                    ChromeDropdownCard(
                                        title = "PDF ইংরেজি ফন্ট নির্বাচন",
                                        valueText = activePdfEnFontLabel,
                                        icon = Icons.Rounded.FontDownload,
                                        valueFontFamily = activePdfEnFamily,
                                        options = ENGLISH_PDF_FONT_LIST,
                                        isSelected = { it.id == s.pdfEnglishFont },
                                        optionLabel = { it.labelBn },
                                        optionSubtitle = { it.descriptionBn },
                                        optionFontFamily = { font ->
                                            FontFamily(androidx.compose.ui.text.font.Typeface(PdfGen.resolveTypeface(ctx, font.id, false)))
                                        },
                                        testTag = "settings_pdf_font_en_dropdown",
                                        optionTestTag = { "settings_font_${it.id}" },
                                        onSelect = { font ->
                                            val next = s.copy(pdfEnglishFont = font.id)
                                            s = next
                                            onUpdateSettings(next)
                                        }
                                    )
                                }

                                SettingsChromePage.REPORTS_MENU -> {
                                    ChromePreferenceGroup {
                                        ChromePreferenceRow(
                                            title = "নম্বর ও ফলাফলের দশমিক ঘর",
                                            subtitle = "সক্রিয়: ${s.resultRules.markDecimalPrecision.labelBn}",
                                            icon = Icons.Rounded.Tune,
                                            badgeText = s.resultRules.markDecimalPrecision.shortLabelBn,
                                            testTag = "settings_group_mark_precision",
                                            onClick = { pushChromePage(SettingsChromePage.MARK_PRECISION) }
                                        )
                                        ChromeRowDivider()
                                        ChromePreferenceRow(
                                            title = "পাসপোর্ট ছবির সাইজ",
                                            subtitle = "সক্রিয়: ${activePassportSize.labelBn} · ${activePassportSize.subtitleBn}",
                                            icon = Icons.Rounded.Badge,
                                            badgeText = activePassportSize.labelBn,
                                            testTag = "settings_group_passport_photo_size",
                                            onClick = { pushChromePage(SettingsChromePage.PASSPORT_PHOTO_SIZE) }
                                        )
                                        ChromeRowDivider()
                                        ChromePreferenceRow(
                                            title = "শিক্ষার্থী আইডি কম্বিনেশন",
                                            subtitle = "উদাহরণ: $studentIdPreview · প্যাটার্ন: ${activeStudentIdConfig.pattern}",
                                            icon = Icons.Rounded.Badge,
                                            badgeText = studentIdPreview,
                                            testTag = "settings_group_student_id_format",
                                            onClick = { pushChromePage(SettingsChromePage.STUDENT_ID_FORMAT) }
                                        )
                                        ChromeRowDivider()
                                        ChromePreferenceRow(
                                            title = "প্রাথমিক শিক্ষা অধিদপ্তর লোগো",
                                            subtitle = "সক্রিয়: $activeLogoLabel",
                                            icon = Icons.Rounded.Image,
                                            badgeText = "কভার",
                                            testTag = "settings_group_logo",
                                            onClick = { pushChromePage(SettingsChromePage.LOGO) }
                                        )
                                        ChromeRowDivider()
                                        ChromePreferenceRow(
                                            title = "কাস্টম ডাটাবেস ফিল্ড",
                                            subtitle = customFieldsSubtitle,
                                            icon = Icons.Rounded.Description,
                                            badgeText = "${bn(s.customFields.size.toString())}টি",
                                            testTag = "settings_group_custom_fields",
                                            onClick = { pushChromePage(SettingsChromePage.CUSTOM_FIELDS) }
                                        )
                                    }
                                }

                                SettingsChromePage.MARK_PRECISION -> {
                                    ChromeSubpageCard {
                                        MarkDecimalPrecisionSelectorBody(
                                            selectedPrecision = s.resultRules.markDecimalPrecision,
                                            enabled = isAdmin,
                                            onSelect = { prec ->
                                                val nextRules = s.resultRules.copy(markDecimalPrecision = prec)
                                                s = s.copy(resultRules = nextRules)
                                                onUpdateResultRules(nextRules)
                                                onShowMessage("নম্বর হিসাবের দশমিক ঘর '${prec.labelBn}' নির্ধারিত হয়েছে")
                                            }
                                        )
                                    }
                                }

                                SettingsChromePage.PASSPORT_PHOTO_SIZE -> {
                                    // Proportional visual preview card
                                    Surface(
                                        color = TealContainer.copy(alpha = 0.42f),
                                        shape = RoundedCornerShape(26.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 20.dp, vertical = 20.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                                        ) {
                                            val frameH = 84.dp
                                            val frameW = (84f * activePassportSize.aspect).dp
                                            Surface(
                                                color = MaterialTheme.colorScheme.surface,
                                                shape = RoundedCornerShape(10.dp),
                                                shadowElevation = 2.dp,
                                                modifier = Modifier.size(width = frameW, height = frameH)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PhotoCamera,
                                                        contentDescription = null,
                                                        tint = TealDark.copy(alpha = 0.6f),
                                                        modifier = Modifier.size(28.dp)
                                                    )
                                                }
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                                    shape = RoundedCornerShape(999.dp)
                                                ) {
                                                    Text(
                                                        text = "নির্বাচিত সাইজ",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = TealDark,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                    )
                                                }
                                                Text(
                                                    text = activePassportSize.labelBn,
                                                    fontSize = 19.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SlateText
                                                )
                                                Text(
                                                    text = activePassportSize.subtitleBn,
                                                    fontSize = 12.5.sp,
                                                    color = SlateMuted,
                                                    lineHeight = 17.sp
                                                )
                                            }
                                        }
                                    }

                                    ChromeDropdownCard(
                                        title = "পাসপোর্ট ছবির সাইজ",
                                        valueText = activePassportSize.labelBn,
                                        subtitle = activePassportSize.subtitleBn,
                                        icon = Icons.Rounded.PhotoCamera,
                                        options = PassportPhotoSize.entries,
                                        isSelected = { activePassportSize == it },
                                        optionLabel = { it.labelBn },
                                        optionSubtitle = { it.subtitleBn },
                                        optionLeadingContent = { opt ->
                                            val h = 30.dp
                                            val w = (30f * opt.aspect).dp
                                            Surface(
                                                color = if (activePassportSize == opt) TealContainer else MaterialTheme.colorScheme.surfaceVariant,
                                                shape = RoundedCornerShape(4.dp),
                                                modifier = Modifier.size(width = w, height = h)
                                            ) {}
                                        },
                                        testTag = "settings_passport_size_dropdown",
                                        optionTestTag = { "settings_passport_size_${it.id}" },
                                        onSelect = { sizeOption ->
                                            PassportPhotoPrefsStore.setSize(ctx, sizeOption)
                                            onShowMessage("পাসপোর্ট ছবির সাইজ '${sizeOption.labelBn}' নির্ধারিত হয়েছে")
                                        }
                                    )
                                }

                                SettingsChromePage.STUDENT_ID_FORMAT -> {
                                    var patternDraft by remember(activeStudentIdConfig.pattern) {
                                        mutableStateOf(activeStudentIdConfig.pattern)
                                    }
                                    val draftConfig = StudentIdConfig(
                                        pattern = patternDraft,
                                        useBanglaDigits = activeStudentIdConfig.useBanglaDigits
                                    )
                                    val livePreview = StudentIdGenerator.preview(
                                        config = draftConfig,
                                        yearRaw = s.year.ifBlank { "২০২৬" },
                                        cls = 5,
                                        roll = 3,
                                        prePrimaryClassId = prePrimaryClassIdFor(s.customClasses)
                                    )
                                    val matchedPreset = StudentIdGenerator.PRESETS.firstOrNull {
                                        StudentIdGenerator.normalizedPattern(patternDraft) == it.pattern
                                    }

                                    // Hero live preview card
                                    Surface(
                                        color = TealContainer.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(26.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 20.dp, vertical = 18.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = "প্রিভিউ (${s.year.ifBlank { "২০২৬" }} · পঞ্চম · রোল ০৩)",
                                                    fontSize = 12.sp,
                                                    color = SlateMuted
                                                )
                                                Text(
                                                    text = livePreview.ifBlank { "—" },
                                                    fontSize = 24.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TealDark,
                                                    modifier = Modifier.testTag("settings_student_id_preview")
                                                )
                                            }
                                            Surface(
                                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    text = if (activeStudentIdConfig.useBanglaDigits) "বাংলা সংখ্যা" else "English",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TealDark,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }

                                    ChromePreferenceGroup {
                                        ChromeOptionDropdownRow(
                                            title = "দ্রুত আইডি প্রিসেট",
                                            valueText = matchedPreset?.labelBn ?: "কাস্টম ($patternDraft)",
                                            icon = Icons.Rounded.Badge,
                                            options = StudentIdGenerator.PRESETS,
                                            isSelected = { StudentIdGenerator.normalizedPattern(patternDraft) == it.pattern },
                                            optionLabel = { "${it.labelBn} (${it.pattern})" },
                                            testTag = "settings_student_id_preset_dropdown",
                                            optionTestTag = { preset -> "settings_student_id_preset_${preset.pattern.replace("{", "").replace("}", "")}" },
                                            onSelect = { preset ->
                                                patternDraft = preset.pattern
                                                val nextCfg = activeStudentIdConfig.copy(pattern = preset.pattern)
                                                StudentIdPrefsStore.update(ctx, nextCfg)
                                                val pv = StudentIdGenerator.preview(
                                                    config = nextCfg,
                                                    yearRaw = s.year.ifBlank { "২০২৬" },
                                                    cls = 5,
                                                    roll = 3,
                                                    prePrimaryClassId = prePrimaryClassIdFor(s.customClasses)
                                                )
                                                onShowMessage("আইডি প্রিসেট নির্ধারিত: $pv")
                                            }
                                        )
                                        ChromeRowDivider()
                                        ChromeSwitchRow(
                                            title = "বাংলা সংখ্যায় আইডি",
                                            subtitle = "বন্ধ থাকলে ইংরেজি সংখ্যা (যেমন: 26503) তৈরি হবে",
                                            icon = Icons.Rounded.TextFields,
                                            checked = activeStudentIdConfig.useBanglaDigits,
                                            testTag = "settings_student_id_bangla_switch",
                                            onCheckedChange = { useBn ->
                                                val nextCfg = StudentIdConfig(
                                                    pattern = StudentIdGenerator.normalizedPattern(patternDraft),
                                                    useBanglaDigits = useBn
                                                )
                                                StudentIdPrefsStore.update(ctx, nextCfg)
                                            }
                                        )
                                    }

                                    ChromeSectionTitle("কাস্টম প্যাটার্ন ও টোকেন")
                                    ChromeSubpageCard(verticalSpacing = 12.dp) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            ChromeTextField(
                                                value = patternDraft,
                                                onValueChange = { patternDraft = it },
                                                label = { Text("আইডি ফরম্যাট কম্বিনেশন") },
                                                placeholder = { Text("{YY}{C}{RR}") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f).testTag("settings_student_id_pattern_input")
                                            )
                                            Button(
                                                onClick = {
                                                    StudentIdPrefsStore.update(ctx, draftConfig)
                                                    onShowMessage("আইডি ফরম্যাট সংরক্ষিত: $livePreview")
                                                },
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.heightIn(min = 48.dp).testTag("settings_student_id_save_btn")
                                            ) { Text("সংরক্ষণ", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            StudentIdGenerator.TOKENS.forEach { (tok, desc) ->
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                                    shape = RoundedCornerShape(999.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .clickable { patternDraft += tok }
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                    ) {
                                                        Text("$tok · $desc", fontSize = 12.sp, color = SlateText)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                SettingsChromePage.LOGO -> {
                                    val activeLogo = DPE_LOGO_LIST.firstOrNull { it.id == s.dpeLogo } ?: DPE_LOGO_LIST.first()
                                    val activeLogoBmp = remember(activeLogo.id) { PdfGen.resolveLogoBitmap(ctx, activeLogo.id) }

                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(28.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 20.dp, vertical = 22.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                                shape = CircleShape,
                                                modifier = Modifier.size(96.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(14.dp)) {
                                                    if (activeLogoBmp != null) {
                                                        Image(
                                                            bitmap = activeLogoBmp.asImageBitmap(),
                                                            contentDescription = activeLogo.labelBn,
                                                            contentScale = ContentScale.Fit,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Image,
                                                            contentDescription = null,
                                                            tint = TealDark,
                                                            modifier = Modifier.size(38.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = activeLogo.labelBn,
                                                fontSize = 16.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = SlateText
                                            )
                                            Text(
                                                text = activeLogo.descriptionBn,
                                                fontSize = 12.5.sp,
                                                color = SlateMuted
                                            )
                                        }
                                    }

                                    ChromeDropdownCard(
                                        title = "অধিদপ্তর লোগো নির্বাচন",
                                        valueText = activeLogo.labelBn,
                                        subtitle = activeLogo.descriptionBn,
                                        icon = Icons.Rounded.Image,
                                        options = DPE_LOGO_LIST,
                                        isSelected = { s.dpeLogo == it.id },
                                        optionLabel = { it.labelBn },
                                        optionSubtitle = { it.descriptionBn },
                                        optionLeadingContent = { logo ->
                                            val thumbBmp = remember(logo.id) { PdfGen.resolveLogoBitmap(ctx, logo.id) }
                                            if (thumbBmp != null) {
                                                Image(
                                                    bitmap = thumbBmp.asImageBitmap(),
                                                    contentDescription = logo.labelBn,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.size(32.dp)
                                                )
                                            }
                                        },
                                        enabled = isAdmin,
                                        testTag = "settings_logo_dropdown",
                                        optionTestTag = { "settings_logo_${it.id}" },
                                        onSelect = { logo ->
                                            val next = s.copy(dpeLogo = logo.id)
                                            s = next
                                            onUpdateSettings(next)
                                        }
                                    )
                                }

                                SettingsChromePage.CUSTOM_FIELDS -> {
                                    val dupCleanup = remember(students, s.customFields) {
                                        StudentProfileHelper.findDuplicateBuiltInCleanupPreview(students, s)
                                    }
                                    val dupLabels = remember(dupCleanup) {
                                        buildList {
                                            dupCleanup.duplicateFields.forEach { add(it.label) }
                                            dupCleanup.legacyKeysInStudents.forEach { k ->
                                                when {
                                                    StudentProfileHelper.isLegacyGenderHashKey(k) -> add("লিঙ্গ ($k)")
                                                    StudentProfileHelper.isLegacySpecialNeedsHashKey(k) -> add("বিশেষ চাহিদা ($k)")
                                                    else -> add(k)
                                                }
                                            }
                                        }.distinct()
                                    }
                                    if (isAdmin && dupCleanup.hasAnything) {
                                        Surface(
                                            color = AmberBg,
                                            shape = RoundedCornerShape(24.dp),
                                            modifier = Modifier.fillMaxWidth().testTag("settings_dup_builtin_cleanup_card")
                                        ) {
                                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Text("ডুপ্লিকেট পুরোনো কাস্টম ফিল্ড পাওয়া গেছে (${bn(dupLabels.size.toString())}টি)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AmberNotice)
                                                Text(
                                                    text = buildString {
                                                        append(dupLabels.joinToString(", "))
                                                        append(" — এগুলো ইতিমধ্যে মেইন ফিল্ডে আছে।")
                                                        if (dupCleanup.affectedStudentCount > 0) {
                                                            append(" ${bn(dupCleanup.affectedStudentCount.toString())} জন শিক্ষার্থীর তথ্য মেইন ফিল্ডে মিলিয়ে স্থায়ীভাবে মুছে ফেলুন।")
                                                        }
                                                    },
                                                    fontSize = 12.5.sp,
                                                    color = SlateText,
                                                    lineHeight = 18.sp
                                                )
                                                Button(
                                                    onClick = onCleanupDuplicateBuiltInFields,
                                                    shape = RoundedCornerShape(50),
                                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_cleanup_dup_builtin_btn")
                                                ) {
                                                    Text("মেইন ফিল্ডে নিয়ে মুছুন", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        }
                                    }
                                    val orphanSummaries = remember(students, s.customFields) {
                                        StudentProfileHelper.findOrphanCustomFieldSummaries(students, s)
                                    }
                                    if (isAdmin && orphanSummaries.isNotEmpty()) {
                                        Surface(
                                            color = AmberBg,
                                            shape = RoundedCornerShape(24.dp),
                                            modifier = Modifier.fillMaxWidth().testTag("settings_orphan_recovery_card")
                                        ) {
                                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Text("মুছে ফেলা ফিল্ডের সংরক্ষিত তথ্য (${bn(orphanSummaries.size.toString())}টি)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AmberNotice)
                                                Text("নমুনা দেখে 'মাতার নাম হিসেবে ফিরান' চাপলেই তথ্যগুলো স্থায়ীভাবে মেইন ফিল্ডে চলে আসবে।", fontSize = 12.sp, color = SlateText, lineHeight = 17.sp)
                                                orphanSummaries.forEach { info ->
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.surface,
                                                        shape = RoundedCornerShape(18.dp),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                            Text(
                                                                text = if (info.looksLikeMotherName) "মাতার নাম (সম্ভাব্য) · ${bn(info.count.toString())} জন শিক্ষার্থী" else "ফিল্ড কী: ${info.key} · ${bn(info.count.toString())} জন শিক্ষার্থী",
                                                                fontSize = 13.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = if (info.looksLikeMotherName) TealDark else SlateText
                                                            )
                                                            if (info.samples.isNotEmpty()) {
                                                                Text("নমুনা: ${info.samples.joinToString(", ")}", fontSize = 11.5.sp, color = SlateMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                            }
                                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                Button(
                                                                    onClick = { onRecoverOrphanToMother(info.key) },
                                                                    shape = RoundedCornerShape(50),
                                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_recover_mother_${info.key}")
                                                                ) { Text("মাতার নাম হিসেবে ফিরান", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                                                FilledTonalButton(
                                                                    onClick = {
                                                                        val defaultLabel = if (info.looksLikeMotherName) "মাতার নাম" else info.key
                                                                        onRestoreOrphanCustomField(info.key, defaultLabel)
                                                                    },
                                                                    shape = RoundedCornerShape(50),
                                                                    modifier = Modifier.heightIn(min = 48.dp).testTag("settings_restore_cf_${info.key}")
                                                                ) { Text("কাস্টম ফিরান", fontSize = 12.sp, maxLines = 1) }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (isAdmin) {
                                        ChromeSubpageCard(verticalSpacing = 10.dp) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                ChromeTextField(
                                                    value = newFieldLabel,
                                                    onValueChange = { newFieldLabel = it },
                                                    placeholder = { Text("নতুন ফিল্ড (যেমন: রক্তের গ্রুপ)", fontSize = 13.sp) },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f).testTag("settings_new_custom_field_input")
                                                )
                                                Button(
                                                    onClick = { if (onAddCustomField(newFieldLabel)) newFieldLabel = "" },
                                                    enabled = newFieldLabel.isNotBlank(),
                                                    shape = RoundedCornerShape(50),
                                                    modifier = Modifier.heightIn(min = 48.dp).testTag("settings_add_custom_field_btn")
                                                ) { Text("+ যোগ", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                                            }
                                        }
                                    }
                                    val visibleCustomFieldChips = remember(s.customFields) {
                                        s.customFields.filterNot { StudentProfileHelper.isHandledProfileCustomField(it) }
                                    }
                                    ChromeSectionTitle("সক্রিয় কাস্টম ফিল্ড (${bn(visibleCustomFieldChips.size.toString())})")
                                    if (visibleCustomFieldChips.isEmpty()) {
                                        ChromeSubpageCard {
                                            Text("এখনো কোনো কাস্টম ফিল্ড যোগ করা হয়নি।", fontSize = 13.5.sp, color = SlateMuted)
                                        }
                                    } else {
                                        ChromePreferenceGroup {
                                            visibleCustomFieldChips.forEachIndexed { idx, cf: CustomFieldDef ->
                                                if (idx > 0) ChromeRowDivider()
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 60.dp)
                                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        color = TealSoft,
                                                        shape = CircleShape,
                                                        modifier = Modifier.size(38.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = TealDark, modifier = Modifier.size(19.dp))
                                                        }
                                                    }
                                                    Spacer(Modifier.width(14.dp))
                                                    Text(
                                                        text = cf.label,
                                                        fontSize = 15.sp,
                                                        color = SlateText,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (isAdmin) {
                                                        IconButton(
                                                            onClick = { pendingRemoveField = cf },
                                                            modifier = Modifier
                                                                .size(48.dp)
                                                                .testTag("settings_remove_field_${cf.key}")
                                                        ) {
                                                            Surface(
                                                                color = RoseBg,
                                                                shape = CircleShape,
                                                                modifier = Modifier.size(34.dp)
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center) {
                                                                    Icon(Icons.Rounded.Close, contentDescription = "${cf.label} মুছুন", tint = RoseDanger, modifier = Modifier.size(17.dp))
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                SettingsChromePage.BACKUP,
                                SettingsChromePage.BACKUP_MODULAR,
                                SettingsChromePage.BACKUP_PHOTOS,
                                SettingsChromePage.BACKUP_DRIVE,
                                SettingsChromePage.BACKUP_LOCAL,
                                SettingsChromePage.BACKUP_CSV -> {
                                    val renderBackupContent: @Composable () -> Unit = {
                                        SettingsAutoBackupContent(
                                            backupStatus = backupStatus,
                                            onBackupNowAll = onBackupNowAll,
                                            onBackupLocalNow = onBackupLocalNow,
                                            onToggleDriveSync = onToggleDriveSync,
                                            onSelectDriveSyncIdleDelaySec = onSelectDriveSyncIdleDelaySec,
                                            onSyncDriveNow = onSyncDriveNow,
                                            onRestoreAllFromDrive = onRestoreAllFromDrive,
                                            isAdmin = isAdmin,
                                            legacyMigrationHidden = legacyMigrationHidden,
                                            onOpenLegacyDriveMigration = onOpenLegacyDriveMigration,
                                            onSetLegacyMigrationHidden = onSetLegacyMigrationHidden,
                                            onTogglePhotoSync = onTogglePhotoSync,
                                            onSyncPhotosNow = onSyncPhotosNow,
                                            onImportPhotosFromDrive = onImportPhotosFromDrive,
                                            onOpenPhotoArchive = onOpenPhotoArchive,
                                            rawImportDriveStatus = rawImportDriveStatus,
                                            onSelectRawImportRetentionDays = onSelectRawImportRetentionDays,
                                            onSyncRawImportBackup = onSyncRawImportBackup,
                                            onBackupDriveNow = onBackupDriveNow,
                                            onToggleSecondaryDriveBackup = onToggleSecondaryDriveBackup,
                                            onPickSecondaryDriveEmail = {
                                                @Suppress("DEPRECATION")
                                                val intent = AccountManager.newChooseAccountIntent(
                                                    null, null, arrayOf("com.google"), null, null, null, null
                                                )
                                                secondaryDriveAccountLauncher.launch(intent)
                                            },
                                            onClearSecondaryDriveEmail = { onSelectSecondaryDriveAccount("") },
                                            onBackupSecondaryDriveNow = onBackupSecondaryDriveNow,
                                            onBackupCsvNow = { showInstantExportDialog = true },
                                            onToggleLocalAutoBackup = onToggleLocalAutoBackup,
                                            onPickLocalFolder = { folderPickerLauncher.launch(null) },
                                            onShowLocalSnapshots = { showLocalSnapshotsDialog = true },
                                            onToggleDriveAutoBackup = onToggleDriveAutoBackup,
                                            onShowDriveBackups = {
                                                onLoadDriveBackups()
                                                showDriveBackupsDialog = true
                                            },
                                            onToggleCsvAutoBackup = onToggleCsvAutoBackup,
                                            onPickCsvFolder = { csvFolderPickerLauncher.launch(null) },
                                            onShowCsvSnapshots = { showCsvSnapshotsDialog = true },
                                            onSelectCsvHeaderStyle = onSelectCsvHeaderStyle,
                                            onSelectCsvBackupFormat = onSelectCsvBackupFormat,
                                            onUpdateBackupSchedule = onUpdateBackupSchedule,
                                            onUpdateBackupRetentionMode = onUpdateBackupRetentionMode,
                                            formatTime = ::formatTimeBn,
                                            activeSubPage = page.subKey,
                                            onOpenSubPage = { subKey ->
                                                pushChromePage(chromePageForBackupSub(subKey))
                                            }
                                        )
                                    }
                                    renderBackupContent()
                                }

                                SettingsChromePage.CSV_JSON,
                                SettingsChromePage.CSV_JSON_PDF,
                                SettingsChromePage.CSV_JSON_CSV_EXPORT,
                                SettingsChromePage.CSV_JSON_CSV_IMPORT,
                                SettingsChromePage.CSV_JSON_JSON -> {
                                    val allClsIds = remember(s.customClasses) { activeClassIds(s) }
                                    val countByClass = remember(students, allClsIds) {
                                        allClsIds.associateWith { c -> students.count { it.cls == c && it.name.isNotBlank() } }
                                    }
                                    val renderCsvJsonContent: @Composable () -> Unit = {
                                        SettingsCsvJsonContent(
                                            permissions = permissions,
                                            isAdmin = isAdmin,
                                            availableClassIds = allClsIds,
                                            studentCountByClass = countByClass,
                                            csvHeaderStyle = backupStatus.csvHeaderStyle,
                                            onSelectCsvHeaderStyle = onSelectCsvHeaderStyle,
                                            onInstantCsvExport = { showInstantExportDialog = true },
                                            onExportAllPdf = onExportAllPdf,
                                            onEmailAllPdf = onEmailAllPdf,
                                            onExportAllCsvSingleFile = {
                                                pendingCsvExportCls = null
                                                csvExportLauncher.launch("PathShala_AllClasses.csv")
                                            },
                                            onExportExcelMultiTab = { xlsxExportLauncher.launch("PathShala_AllClasses.xlsx") },
                                            onExportCsvForClass = { c ->
                                                pendingCsvExportCls = c
                                                csvExportLauncher.launch("students_class_$c.csv")
                                            },
                                            onExportCsvTemplateForClass = { c ->
                                                pendingCsvTemplateCls = c
                                                csvTemplateLauncher.launch("template_class_$c.csv")
                                            },
                                            onExportPerClassCsvZip = { csvZipExportLauncher.launch("students_per_class_csv.zip") },
                                            onOpenSmartCsvImport = { onOpenCsvImport("") },
                                            onOpenBasicStudentImport = onOpenBasicImport,
                                            onPickCsvFile = { csvFilePickLauncher.launch(arrayOf("*/*")) },
                                            onExportJson = { jsonExportLauncher.launch("pathshala_backup.json") },
                                            onRestoreJsonFile = { jsonRestoreLauncher.launch(arrayOf("application/json", "*/*")) },
                                            activeSubPage = page.subKey,
                                            onOpenSubPage = { subKey ->
                                                pushChromePage(chromePageForDataSub(subKey))
                                            }
                                        )
                                    }
                                    renderCsvJsonContent()
                                }

                                SettingsChromePage.DANGER -> {
                                    if (isAdmin) {
                                        ChromeSubpageCard {
                                            DangerZoneRevealGuard(
                                                unlocked = dangerOptionsRevealed,
                                                onUnlock = { dangerOptionsRevealed = true },
                                                onLock = { dangerOptionsRevealed = false }
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(
                                                        onClick = {
                                                            dataResetInitialCategory = null
                                                            showDataResetWizard = true
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                                        shape = RoundedCornerShape(50),
                                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_step_reset_btn")
                                                    ) {
                                                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                                                        Spacer(Modifier.size(6.dp))
                                                        Text("ধাপে ধাপে ডাটা রিসেট (শ্রেণি, বিষয়, বেসিক তথ্য)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                    }
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                                        FilledTonalButton(
                                                            onClick = {
                                                                dataResetInitialCategory = DataResetCategory.SAMPLE_DATA
                                                                showDataResetWizard = true
                                                            },
                                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_reset_sample_btn"),
                                                            shape = RoundedCornerShape(50)
                                                        ) { Text("নমুনা রিসেট", fontSize = 12.sp) }
                                                        Button(
                                                            onClick = {
                                                                dataResetInitialCategory = DataResetCategory.ALL_STUDENTS
                                                                showDataResetWizard = true
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_clear_all_btn"),
                                                            shape = RoundedCornerShape(50)
                                                        ) { Text("সব মুছুন", fontSize = 12.sp) }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                SettingsChromePage.AI_MODELS,
                                SettingsChromePage.AI_API_KEY,
                                SettingsChromePage.AI_MODEL_PICKER,
                                SettingsChromePage.AI_CUSTOM_MODEL -> {
                                    val renderAiContent: @Composable () -> Unit = {
                                        SettingsGeminiAiContent(
                                            apiKeyInput = apiKeyInput,
                                            onApiKeyChange = { apiKeyInput = it },
                                            showApiKey = showApiKey,
                                            onToggleShowApiKey = { showApiKey = !showApiKey },
                                            modelSearchQuery = modelSearchQuery,
                                            onModelSearchChange = { modelSearchQuery = it },
                                            showAllLiveModels = showAllLiveModels,
                                            onToggleShowAllLiveModels = { showAllLiveModels = !showAllLiveModels },
                                            geminiApiKey = geminiApiKey,
                                            geminiOrderedModels = geminiOrderedModels,
                                            geminiAvailableModels = geminiAvailableModels,
                                            geminiCustomModels = geminiCustomModels,
                                            geminiNewModelIds = geminiNewModelIds,
                                            geminiRefreshingModels = geminiRefreshingModels,
                                            geminiModelsError = geminiModelsError,
                                            geminiTesting = geminiTesting,
                                            geminiTestStatus = geminiTestStatus,
                                            geminiTestSuccess = geminiTestSuccess,
                                            onSaveGeminiConfig = onSaveGeminiConfig,
                                            onTestGeminiConnection = onTestGeminiConnection,
                                            onRefreshGeminiModels = onRefreshGeminiModels,
                                            onToggleOrderedModel = onToggleOrderedGeminiModel,
                                            onSetOrderedModelSlot = onSetOrderedGeminiModelSlot,
                                            onMoveOrderedModelSlot = onMoveOrderedGeminiModel,
                                            onAddCustomGeminiModel = onAddCustomGeminiModel,
                                            onRemoveCustomGeminiModel = onRemoveCustomGeminiModel,
                                            onClearGeminiApiKey = {
                                                apiKeyInput = ""
                                                onClearGeminiApiKey()
                                            },
                                            geminiUsageByModel = geminiUsageByModel,
                                            onSetGeminiModelRpmLimit = onSetGeminiModelRpmLimit,
                                            geminiScanDelaySec = geminiScanDelaySec,
                                            onSetGeminiScanDelaySec = onSetGeminiScanDelaySec,
                                            activeSubPage = page.subKey,
                                            onOpenSubPage = { subKey ->
                                                pushChromePage(chromePageForAiSub(subKey))
                                            }
                                        )
                                    }
                                    renderAiContent()
                                }

                                SettingsChromePage.ACCOUNT -> {
                                    val sessionSummary = buildString {
                                        if (showCollaborationUi && activeSchool != null) {
                                            append(activeSchool.settings.school.ifBlank { "সক্রিয় বিদ্যালয়" })
                                            append(" · ")
                                            append(if (isOwner) "প্রতিষ্ঠাতা" else if (isAdmin) "অ্যাডমিন" else "শিক্ষক")
                                        } else {
                                            append("সাইন আউট ও অ্যাকাউন্ট নিরাপত্তা")
                                        }
                                    }
                                    ChromePreferenceGroup {
                                        ChromePreferenceRow(
                                            title = "সেশন ও নিরাপত্তা",
                                            subtitle = sessionSummary,
                                            icon = Icons.Rounded.Security,
                                            testTag = "settings_menu_account_session",
                                            onClick = { pushChromePage(SettingsChromePage.ACCOUNT_SESSION) }
                                        )
                                        ChromeRowDivider()
                                        ChromePreferenceRow(
                                            title = "অ্যাপ তথ্য",
                                            subtitle = "পাঠশালা · ভার্সন 1.0.0",
                                            icon = Icons.Rounded.Info,
                                            testTag = "settings_menu_account_about",
                                            onClick = { pushChromePage(SettingsChromePage.ACCOUNT_ABOUT) }
                                        )
                                    }
                                }

                                SettingsChromePage.ACCOUNT_SESSION -> {
                                    ChromeSectionTitle("সেশন ও নিরাপত্তা")
                                    ChromePreferenceGroup {
                                        if (showCollaborationUi && activeSchool != null && !isOwner) {
                                            ChromePreferenceRow(
                                                title = "এই বিদ্যালয় ত্যাগ করুন",
                                                subtitle = "অন্য বিদ্যালয়ে যুক্ত হতে চাইলে এখান থেকে বের হন",
                                                icon = Icons.AutoMirrored.Rounded.ExitToApp,
                                                iconTint = RoseDanger,
                                                titleColor = RoseDanger,
                                                testTag = "settings_leave_school_btn",
                                                onClick = { askLeaveSchool = true }
                                            )
                                            ChromeRowDivider()
                                        }
                                        ChromePreferenceRow(
                                            title = "সাইন আউট",
                                            subtitle = "বর্তমান অ্যাকাউন্ট থেকে বের হন",
                                            icon = Icons.AutoMirrored.Rounded.Logout,
                                            iconTint = RoseDanger,
                                            titleColor = RoseDanger,
                                            testTag = "settings_sign_out_btn",
                                            onClick = { askSignOut = true }
                                        )
                                    }
                                }

                                SettingsChromePage.ACCOUNT_ABOUT -> {
                                    Surface(
                                        color = TealContainer.copy(alpha = 0.42f),
                                        shape = RoundedCornerShape(28.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 20.dp, vertical = 22.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                color = TealPrimary,
                                                shape = CircleShape,
                                                modifier = Modifier.size(62.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.School,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(32.dp)
                                                    )
                                                }
                                            }
                                            Text("পাঠশালা", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = SlateText)
                                            Surface(
                                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    text = "ভার্সন 1.0.0",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TealDark,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                    ChromePreferenceGroup {
                                        ChromePreferenceRow(
                                            title = "অ্যাপ আইডি",
                                            subtitle = "com.pathshala.school",
                                            icon = Icons.Rounded.Info,
                                            testTag = "settings_about_app_id",
                                            onClick = {}
                                        )
                                        ChromeRowDivider()
                                        ChromePreferenceRow(
                                            title = "রিপোর্ট ফরম্যাট",
                                            subtitle = "NCTB প্রাথমিক বিদ্যালয় (১ম–৫ম ও কাস্টম শ্রেণি) A4 Landscape ভাঁজযোগ্য বুকলেট",
                                            icon = Icons.Rounded.Description,
                                            testTag = "settings_about_format",
                                            onClick = {}
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }

    // Dialog: Approve Join Request + Assign Granular Permissions
    pendingApproveRequest?.let { req ->
        TeacherPermissionsEditorDialog(
            title = "শিক্ষক অনুমোদন ও অনুমতি নির্ধারণ",
            teacherLabel = "${req.displayName.ifBlank { "শিক্ষক" }} (${req.email})",
            initialPermissions = TeacherPermissions.fullAccess(),
            confirmButtonText = "অনুমোদন করুন",
            availableClasses = activeSchoolClasses(s),
            onDismiss = { pendingApproveRequest = null },
            onConfirm = { chosenPerm ->
                onApproveJoinRequest(req, chosenPerm)
                pendingApproveRequest = null
            }
        )
    }

    // Dialog: Edit Existing Teacher's Granular Permissions
    pendingEditMember?.let { member ->
        TeacherPermissionsEditorDialog(
            title = "শিক্ষকের ডেটা অ্যাক্সেস পরিবর্তন",
            teacherLabel = "${member.name.ifBlank { "শিক্ষক" }} (${member.email})",
            initialPermissions = member.permissions,
            confirmButtonText = "সংরক্ষণ করুন",
            availableClasses = activeSchoolClasses(s),
            onDismiss = { pendingEditMember = null },
            onConfirm = { chosenPerm ->
                onUpdateMemberPermissions(member.uid, chosenPerm)
                pendingEditMember = null
            }
        )
    }

    // Dialog: Local Backup Snapshots List
    if (showLocalSnapshotsDialog) {
        AlertDialog(
            onDismissRequest = { showLocalSnapshotsDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 760.dp),
            title = { Text("লোকাল অটো ব্যাকআপ স্ন্যাপশট") },
            text = {
                if (backupStatus.localSnapshots.isEmpty()) {
                    Text("এখনো কোনো লোকাল ব্যাকআপ ফাইল তৈরি হয়নি।", fontSize = 13.sp, color = SlateMuted)
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        backupStatus.localSnapshots.forEach { entry ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = null,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = isAdmin) {
                                        showLocalSnapshotsDialog = false
                                        confirmLocalRestore = entry
                                    }
                            ) {
                                Row(
                                    Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(entry.fileName, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                        Text(
                                            "${formatTimeBn(entry.modifiedMs)} · ${bn((entry.sizeBytes / 1024).coerceAtLeast(1).toString())} KB",
                                            fontSize = 11.sp,
                                            color = SlateMuted
                                        )
                                    }
                                    if (isAdmin) {
                                        Text("রিস্টোর", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TealPrimary)
                                    }
                                }
                            }
                        }
                        if (!isAdmin) {
                            Text("নোট: ব্যাকআপ রিস্টোর শুধুমাত্র অ্যাডমিন করতে পারবেন।", fontSize = 11.sp, color = AmberNotice)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLocalSnapshotsDialog = false }) { Text("বন্ধ করুন") }
            }
        )
    }

    // Dialog: Ask CSV vs Excel on Instant Export
    if (showInstantExportDialog) {
        AlertDialog(
            onDismissRequest = { showInstantExportDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 760.dp),
            title = { Text("তাৎক্ষণিক এক্সপোর্ট — ফরম্যাট বেছে নিন", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "আপনি কোন ধরনের ১টি ফাইল হিসেবে সকল শ্রেণির তথ্য এক্সপোর্ট করতে চান?",
                        fontSize = 12.sp,
                        color = SlateMuted
                    )
                    CsvBackupFormat.entries.forEach { fmt ->
                        val isPreferred = backupStatus.csvBackupFormat == fmt
                        Surface(
                            color = if (isPreferred) TealSoft else SlateBg,
                            border = BorderStroke(if (isPreferred) 1.5.dp else 1.dp, if (isPreferred) TealPrimary else SlateOutline),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("instant_export_choice_${fmt.id}")
                                .clickable {
                                    showInstantExportDialog = false
                                    onBackupCsvNow(fmt)
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = fmt.labelBn,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = TealDark
                                )
                                Text(
                                    text = fmt.descBn,
                                    fontSize = 11.sp,
                                    color = SlateMuted,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showInstantExportDialog = false }) { Text("বাতিল") }
            },
            confirmButton = {}
        )
    }

    // Dialog: CSV / Excel Auto Backup Files List (Share / Open in Excel/Sheets)
    if (showCsvSnapshotsDialog) {
        AlertDialog(
            onDismissRequest = { showCsvSnapshotsDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 760.dp),
            title = { Text("CSV ও Excel অটো ব্যাকআপ ফাইল") },
            text = {
                if (backupStatus.csvSnapshots.isEmpty()) {
                    Text("এখনো কোনো CSV বা Excel অটো ব্যাকআপ ফাইল তৈরি হয়নি।", fontSize = 13.sp, color = SlateMuted)
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        backupStatus.csvSnapshots.forEach { entry ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = null,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        runCatching {
                                            val fileUri = FileProvider.getUriForFile(
                                                ctx,
                                                "${ctx.packageName}.fileprovider",
                                                File(entry.path)
                                            )
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = if (entry.fileName.endsWith(".xlsx", ignoreCase = true)) {
                                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                                } else {
                                                    "text/csv"
                                                }
                                                putExtra(Intent.EXTRA_STREAM, fileUri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            ctx.startActivity(Intent.createChooser(shareIntent, entry.fileName))
                                        }.onFailure { err ->
                                            onShowMessage(err.localizedMessage ?: "ফাইল খোলা যায়নি")
                                        }
                                    }
                            ) {
                                Row(
                                    Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(entry.fileName, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                        Text(
                                            "${formatTimeBn(entry.modifiedMs)} · ${bn((entry.sizeBytes / 1024).coerceAtLeast(1).toString())} KB",
                                            fontSize = 11.sp,
                                            color = SlateMuted
                                        )
                                    }
                                    Text("শেয়ার / খুলুন", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TealPrimary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCsvSnapshotsDialog = false }) { Text("বন্ধ করুন") }
            }
        )
    }

    // Dialog: Google Drive Backups List
    if (showDriveBackupsDialog) {
        AlertDialog(
            onDismissRequest = { showDriveBackupsDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 760.dp),
            title = { Text("Google Drive ব্যাকআপ ফাইল") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (driveFilesLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Google Drive থেকে তালিকা আনা হচ্ছে...", fontSize = 12.5.sp, color = SlateMuted)
                        }
                    } else if (driveFiles.isEmpty()) {
                        Text("\"PathShala Backups\" ফোল্ডারে এখনো কোনো ব্যাকআপ ফাইল পাওয়া যায়নি।", fontSize = 12.5.sp, color = SlateMuted)
                    } else {
                        driveFiles.forEach { file ->
                            Surface(
                                color = TealSoft,
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.3f)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = isAdmin) {
                                        showDriveBackupsDialog = false
                                        confirmDriveRestore = file
                                    }
                            ) {
                                Row(
                                    Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(file.name, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                        Text(
                                            "${file.modifiedTime.take(16).replace('T', ' ')} · ${bn((file.sizeBytes / 1024).coerceAtLeast(1).toString())} KB",
                                            fontSize = 11.sp,
                                            color = SlateMuted
                                        )
                                    }
                                    if (isAdmin) {
                                        Text("রিস্টোর", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TealPrimary)
                                    }
                                }
                            }
                        }
                        if (!isAdmin) {
                            Text("নোট: Google Drive থেকে রিস্টোর শুধুমাত্র অ্যাডমিন করতে পারবেন।", fontSize = 11.sp, color = AmberNotice)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDriveBackupsDialog = false }) { Text("বন্ধ করুন") }
            }
        )
    }

    // Confirm Dialogs before Restoring (Mutating Firestore)
    confirmLocalRestore?.let { entry ->
        AlertDialog(
            onDismissRequest = { confirmLocalRestore = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 720.dp),
            title = { Text("লোকাল ব্যাকআপ রিস্টোর করবেন?") },
            text = { Text("\"${entry.fileName}\" থেকে ডাটা রিস্টোর করলে বিদ্যালয়ের বর্তমান সকল শিক্ষার্থী ও সেটিংস প্রতিস্থাপিত হবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreLocalSnapshot(entry.path)
                        confirmLocalRestore = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger)
                ) { Text("হ্যাঁ, রিস্টোর করুন") }
            },
            dismissButton = {
                TextButton(onClick = { confirmLocalRestore = null }) { Text("বাতিল") }
            }
        )
    }

    confirmDriveRestore?.let { file ->
        AlertDialog(
            onDismissRequest = { confirmDriveRestore = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 720.dp),
            title = { Text("Google Drive থেকে রিস্টোর করবেন?") },
            text = { Text("Drive-এর \"${file.name}\" ফাইল থেকে ডাটা আনলে বিদ্যালয়ের বর্তমান সকল শিক্ষার্থী ও সেটিংস প্রতিস্থাপিত হবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreFromDriveFile(file.id)
                        confirmDriveRestore = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger)
                ) { Text("হ্যাঁ, রিস্টোর করুন") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDriveRestore = null }) { Text("বাতিল") }
            }
        )
    }

    pendingManualJsonRestore?.let { jsonText ->
        AlertDialog(
            onDismissRequest = { pendingManualJsonRestore = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 720.dp),
            title = { Text("ফাইল থেকে ব্যাকআপ রিস্টোর করবেন?") },
            text = { Text("নির্বাচিত JSON ফাইল থেকে রিস্টোর করলে বিদ্যালয়ের বর্তমান সকল শিক্ষার্থী ও সেটিংস প্রতিস্থাপিত হবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreBackupJson(jsonText)
                        pendingManualJsonRestore = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger)
                ) { Text("হ্যাঁ, রিস্টোর করুন") }
            },
            dismissButton = {
                TextButton(onClick = { pendingManualJsonRestore = null }) { Text("বাতিল") }
            }
        )
    }

    if (showDataResetWizard) {
        DataResetDialog(
            students = students,
            settings = settings,
            initialCategory = dataResetInitialCategory,
            onDismiss = { showDataResetWizard = false },
            onConfirmReset = { req ->
                when (req.category) {
                    DataResetCategory.SAMPLE_DATA -> onResetSampleData()
                    DataResetCategory.ALL_STUDENTS -> onClearAllStudents()
                    else -> onExecuteDataReset(req)
                }
            }
        )
    }

    if (askRegenerateCode) {
        AlertDialog(
            onDismissRequest = { askRegenerateCode = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 680.dp),
            title = { Text("নতুন স্কুল কোড তৈরি করবেন?") },
            text = { Text("নতুন কোড তৈরি করলে পুরোনো কোড (${activeSchool?.joinCode.orEmpty()}) সাথে সাথে বাতিল হয়ে যাবে।") },
            confirmButton = {
                Button(
                    onClick = { askRegenerateCode = false; onRegenerateJoinCode() },
                    modifier = Modifier.testTag("settings_confirm_regen_code_btn")
                ) { Text("নতুন কোড তৈরি করুন") }
            },
            dismissButton = {
                TextButton(onClick = { askRegenerateCode = false }) { Text("বাতিল") }
            }
        )
    }

    if (askLeaveSchool) {
        AlertDialog(
            onDismissRequest = { askLeaveSchool = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 680.dp),
            title = { Text("বিদ্যালয় ত্যাগ করবেন?") },
            text = { Text("আপনি \"${activeSchool?.settings?.school.orEmpty()}\" থেকে বের হয়ে যাবেন। এরপর নতুন বিদ্যালয় তৈরি করতে বা অন্য বিদ্যালয়ে কোড দিয়ে যোগদানের অনুরোধ পাঠাতে পারবেন।") },
            confirmButton = {
                Button(
                    onClick = { askLeaveSchool = false; onLeaveSchool() },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                    modifier = Modifier.testTag("settings_confirm_leave_school_btn")
                ) { Text("হ্যাঁ, ত্যাগ করুন") }
            },
            dismissButton = {
                TextButton(onClick = { askLeaveSchool = false }) { Text("বাতিল") }
            }
        )
    }

    if (askSignOut) {
        AlertDialog(
            onDismissRequest = { askSignOut = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 680.dp),
            title = { Text("সাইন আউট করবেন?") },
            text = { Text("আপনার সকল ডেটা ক্লাউডে নিরাপদ থাকবে। পুনরায় Google দিয়ে সাইন-ইন করলে সব ফিরে পাবেন।") },
            confirmButton = {
                Button(
                    onClick = { askSignOut = false; onSignOut() },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                    modifier = Modifier.testTag("settings_confirm_signout_btn")
                ) { Text("হ্যাঁ, সাইন আউট") }
            },
            dismissButton = {
                TextButton(onClick = { askSignOut = false }) { Text("বাতিল") }
            }
        )
    }

    pendingRemoveField?.let { field ->
        BiometricDeleteConfirmDialog(
            title = "কাস্টম ফিল্ড মুছবেন?",
            description = "\"${field.label}\" কাস্টম ফিল্ডটি তালিকা থেকে মুছে ফেলা হবে।",
            warningDescription = "\"${field.label}\" কাস্টম ফিল্ডটি মুছে ফেলতে আপনার ফিঙ্গারপ্রিন্ট অনুমতি দিন।",
            confirmActionLabel = "ফিঙ্গারপ্রিন্ট অনুমতি দিয়ে মুছুন",
            confirmButtonTestTag = "settings_confirm_remove_field_btn",
            onDismiss = { pendingRemoveField = null },
            onConfirmedDelete = { onRemoveCustomField(field.key) }
        )
    }

    pendingRemoveMember?.let { member ->
        val memberLabel = member.name.ifBlank { member.email }
        BiometricDeleteConfirmDialog(
            title = "সদস্য অপসারণ করবেন?",
            description = "\"$memberLabel\"-কে এই বিদ্যালয় থেকে অপসারণ করলে তিনি আর তথ্য দেখতে বা সম্পাদনা করতে পারবেন না।",
            warningDescription = "\"$memberLabel\"-কে বিদ্যালয় থেকে অপসারণ করতে আপনার ফিঙ্গারপ্রিন্ট অনুমতি দিন।",
            confirmActionLabel = "ফিঙ্গারপ্রিন্ট অনুমতি দিয়ে অপসারণ করুন",
            confirmButtonTestTag = "settings_confirm_remove_member_btn",
            onDismiss = { pendingRemoveMember = null },
            onConfirmedDelete = { onRemoveMember(member.uid) }
        )
    }

    if (showAddCustomClassDialog) {
        AddCustomClassDialog(
            settings = s,
            onDismiss = { showAddCustomClassDialog = false },
            onConfirm = { nameBn, shortBn, tier ->
                onAddCustomClass(nameBn, shortBn, tier)
            }
        )
    }

    pendingRemoveCustomClass?.let { cc ->
        val stuCount = students.count { it.cls == cc.id && it.name.isNotBlank() }
        val desc = if (stuCount > 0) {
            "এই শ্রেণির নামের তালিকা সরানো হবে। বর্তমানে থাকা ${bn(stuCount.toString())} জন শিক্ষার্থীর ডাটা মুছে যাবে না।"
        } else {
            "\"${cc.nameBn}\" শ্রেণিটি শ্রেণির তালিকা থেকে সরানো হবে।"
        }
        BiometricDeleteConfirmDialog(
            title = "\"${cc.nameBn}\" শ্রেণি মুছবেন?",
            description = desc,
            warningDescription = "\"${cc.nameBn}\" শ্রেণিটি মুছে ফেলতে আপনার ফিঙ্গারপ্রিন্ট অনুমতি দিন।",
            confirmActionLabel = "ফিঙ্গারপ্রিন্ট অনুমতি দিয়ে মুছুন",
            confirmButtonTestTag = "settings_confirm_remove_class_btn",
            onDismiss = { pendingRemoveCustomClass = null },
            onConfirmedDelete = { onRemoveCustomClass(cc.id) }
        )
    }

    if (showAgeBaseDatePicker) {
        val currentBase = remember(s) {
            StudentProfileHelper.resolveEffectiveAgeBaseDate(s)
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = currentBase.toUtcMidnightMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showAgeBaseDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedMillis = datePickerState.selectedDateMillis
                        if (pickedMillis != null) {
                            val pickedDate = StudentProfileHelper.utcPickerMillisToDate(pickedMillis)
                            val updatedRules = s.resultRules.copy(ageBaseDate = pickedDate.toAsciiDdMmYyyy())
                            s = s.copy(resultRules = updatedRules)
                            onUpdateResultRules(updatedRules)
                            onShowMessage("বয়স গণনার বেস তারিখ নির্ধারিত হয়েছে: ${pickedDate.toBnDdMmYyyy()}")
                        }
                        showAgeBaseDatePicker = false
                    },
                    modifier = Modifier.testTag("settings_confirm_age_base_date_btn")
                ) {
                    Text("নিশ্চিত করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAgeBaseDatePicker = false }) {
                    Text("বাতিল")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (photoArchiveOpen) {
        val activeIds = remember(students) { students.map { it.id }.toSet() }
        PhotoArchiveDialog(
            index = photoArchiveIndex,
            loading = photoArchiveLoading,
            error = photoArchiveError,
            activeStudentIds = activeIds,
            onRefresh = onRefreshPhotoArchive,
            onSyncNow = {
                onClosePhotoArchive()
                onSyncPhotosNow()
            },
            loadThumbnail = onLoadPhotoArchiveThumbnail,
            loadPhotoBytes = onLoadPhotoArchiveBytes,
            onMessage = onShowMessage,
            onSaveToDevice = onSaveArchivedPhotoToDevice,
            onDeleteFromDrive = onDeletePhotoFromDrive,
            onDismiss = onClosePhotoArchive
        )
    }

    if (showSwitchYearSetupDialog) {
        val sourceActiveYear = multiYearState.currentAcademicYear.ifBlank { s.year }.ifBlank { "২০২৬" }
        SwitchActiveAcademicYearSetupDialog(
            sourceActiveYear = sourceActiveYear,
            multiYearState = multiYearState,
            onDismiss = { showSwitchYearSetupDialog = false },
            onProceedToConfirmArchive = { targetNewYear, carryStudents ->
                showSwitchYearSetupDialog = false
                pendingArchiveSwitchRequest = targetNewYear to carryStudents
            }
        )
    }

    pendingArchiveSwitchRequest?.let { (targetNewYear, carryStudents) ->
        val sourceActiveYear = multiYearState.currentAcademicYear.ifBlank { s.year }.ifBlank { "২০২৬" }
        TwoTierArchiveYearConfirmDialog(
            sourceYearToArchive = sourceActiveYear,
            targetNewActiveYear = targetNewYear,
            carryStudents = carryStudents,
            onDismiss = { pendingArchiveSwitchRequest = null },
            onConfirmedArchiveAndSwitch = {
                pendingArchiveSwitchRequest = null
                onSwitchOrCreateActiveYear(targetNewYear, carryStudents)
            }
        )
    }
}

private fun formatTimeBn(millis: Long): String {
    if (millis <= 0L) return ""
    val formatted = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(millis))
    return bn(formatted)
}
