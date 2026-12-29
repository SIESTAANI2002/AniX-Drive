package com.animesh.anix.drive.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AllInbox
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.BurstMode
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Task
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.Feed
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.IntegrationInstructions
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PivotTableChart
import androidx.compose.material.icons.filled.PresentToAll
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShortText
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.SnippetFolder
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.VideoLabel
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.WebStories
import androidx.compose.material.icons.filled.Adb
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.FilePresent
import androidx.compose.material.icons.outlined.AllInbox
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeveloperMode
import androidx.compose.material.icons.outlined.Drafts
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Filter
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PresentToAll
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.SnippetFolder
import androidx.compose.material.icons.outlined.SpeakerNotes
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Subject
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.ViewComfy
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Subject
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.sharp.Adb
import androidx.compose.material.icons.sharp.Archive
import androidx.compose.material.icons.sharp.Collections
import androidx.compose.material.icons.sharp.DataObject
import androidx.compose.material.icons.sharp.Dns
import androidx.compose.material.icons.sharp.Feed
import androidx.compose.material.icons.sharp.FilePresent
import androidx.compose.material.icons.sharp.FolderCopy
import androidx.compose.material.icons.sharp.FolderShared
import androidx.compose.material.icons.sharp.Headphones
import androidx.compose.material.icons.sharp.Notes
import androidx.compose.material.icons.sharp.PictureAsPdf
import androidx.compose.material.icons.sharp.PivotTableChart
import androidx.compose.material.icons.sharp.Album
import androidx.compose.material.icons.sharp.Android
import androidx.compose.material.icons.sharp.BurstMode
import androidx.compose.material.icons.sharp.Description
import androidx.compose.material.icons.sharp.Folder
import androidx.compose.material.icons.sharp.GridView
import androidx.compose.material.icons.sharp.InsertDriveFile
import androidx.compose.material.icons.sharp.Inventory2
import androidx.compose.material.icons.sharp.OndemandVideo
import androidx.compose.material.icons.sharp.PresentToAll
import androidx.compose.material.icons.sharp.ShortText
import androidx.compose.material.icons.sharp.Storage
import androidx.compose.material.icons.sharp.Terminal
import androidx.compose.material.icons.sharp.Theaters
import androidx.compose.material.icons.sharp.VideoLabel
import androidx.compose.material.icons.twotone.Assignment
import androidx.compose.material.icons.twotone.AudioFile
import androidx.compose.material.icons.twotone.BugReport
import androidx.compose.material.icons.twotone.CloudQueue
import androidx.compose.material.icons.twotone.Dataset
import androidx.compose.material.icons.twotone.Folder
import androidx.compose.material.icons.twotone.FolderShared
import androidx.compose.material.icons.twotone.FolderZip
import androidx.compose.material.icons.twotone.InsertDriveFile
import androidx.compose.material.icons.twotone.IntegrationInstructions
import androidx.compose.material.icons.twotone.OndemandVideo
import androidx.compose.material.icons.twotone.PictureAsPdf
import androidx.compose.material.icons.twotone.PlayCircle
import androidx.compose.material.icons.twotone.Archive
import androidx.compose.material.icons.twotone.Article
import androidx.compose.material.icons.twotone.Code
import androidx.compose.material.icons.twotone.Collections
import androidx.compose.material.icons.twotone.Description
import androidx.compose.material.icons.twotone.DeveloperBoard
import androidx.compose.material.icons.twotone.FolderOpen
import androidx.compose.material.icons.twotone.Headphones
import androidx.compose.material.icons.twotone.Movie
import androidx.compose.material.icons.twotone.ReceiptLong
import androidx.compose.material.icons.twotone.Slideshow
import androidx.compose.material.icons.twotone.Storage
import androidx.compose.material.icons.twotone.TableChart
import androidx.compose.material.icons.twotone.Wallpaper
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class StudioDesignSpec(
    val themeMode: AppThemeMode,
    val isDark: Boolean,
    val isAmoled: Boolean,
    val iconPackLabel: String,
    val containerShapeLabel: String,
    val folderIcon: ImageVector,
    val sharedFolderIcon: ImageVector,
    val sharedDriveIcon: ImageVector,
    val videoIcon: ImageVector,
    val audioIcon: ImageVector,
    val imageIcon: ImageVector,
    val pdfIcon: ImageVector,
    val docIcon: ImageVector,
    val sheetIcon: ImageVector,
    val slideIcon: ImageVector,
    val apkIcon: ImageVector,
    val archiveIcon: ImageVector,
    val codeIcon: ImageVector,
    val textIcon: ImageVector,
    val otherIcon: ImageVector,
    val folderColor: Color,
    val sharedDriveColor: Color,
    val sharedWithMeColor: Color,
    val videoColor: Color,
    val audioColor: Color,
    val imageColor: Color,
    val pdfColor: Color,
    val docColor: Color,
    val sheetColor: Color,
    val slideColor: Color,
    val apkColor: Color,
    val archiveColor: Color,
    val codeColor: Color,
    val textColor: Color,
    val otherColor: Color,
    val cardCornerRadius: Dp,
    val cardBorderWidth: Dp,
    val activeBorderWidth: Dp,
    val cardBorderColor: Color,
    val iconContainerShape: RoundedCornerShape,
    val iconContainerBorderWidth: Dp,
    val iconContainerFillAlpha: Float,
    val unselectedCardColor: Color,
    val selectedCardColor: Color,
    val lastOpenedCardColor: Color,
    val activeAccountCardColor: Color,
    val selectionBarColor: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val badgeCornerRadius: Dp
)

val LocalStudioDesign = staticCompositionLocalOf {
    buildStudioDesignSpec(
        mode = AppThemeMode.COBALT_MERIDIAN,
        isDark = false,
        isAmoled = false,
        colorScheme = LightColorScheme
    )
}

private val LightColorScheme = lightColorScheme(
    primary = DriveBlue,
    onPrimary = LightSurface,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = DriveGreen,
    onSecondary = LightSurface,
    secondaryContainer = Color(0xFFD3F3DD),
    onSecondaryContainer = Color(0xFF0D4722),
    tertiary = DriveYellow,
    background = LightBackground,
    surface = LightSurface,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = Color(0xFFECEFF6),
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceVariant = LightSurfaceVariant,
    onBackground = LightOnSurface,
    onSurface = LightOnSurface,
    onSurfaceVariant = LightOnSurfaceVariant,
    outlineVariant = LightOutlineVariant
)

private fun neutralDarkColorScheme(
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    tertiary: Color,
    isAmoled: Boolean
): ColorScheme {
    val bg = if (isAmoled) AmoledBackground else SoftDarkBackground
    val surf = if (isAmoled) AmoledSurface else SoftDarkSurface
    val low = if (isAmoled) AmoledSurfaceContainerLow else SoftDarkSurfaceContainerLow
    val cont = if (isAmoled) AmoledSurfaceContainer else SoftDarkSurfaceContainer
    val high = if (isAmoled) AmoledSurfaceContainerHigh else SoftDarkSurfaceContainerHigh
    val varSurf = if (isAmoled) AmoledSurfaceVariant else SoftDarkSurfaceVariant
    val onSurf = if (isAmoled) AmoledOnSurface else SoftDarkOnSurface
    val onVar = if (isAmoled) AmoledOnSurfaceVariant else SoftDarkOnSurfaceVariant
    val outline = if (isAmoled) AmoledOutline else SoftDarkOutline
    val outlineVar = if (isAmoled) AmoledOutlineVariant else SoftDarkOutlineVariant
    val secContainer = lerp(cont, secondary, 0.20f)
    val onSecContainer = lerp(onSurf, secondary, 0.30f)

    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onPrimary,
        secondaryContainer = secContainer,
        onSecondaryContainer = onSecContainer,
        tertiary = tertiary,
        background = bg,
        surface = surf,
        surfaceContainerLow = low,
        surfaceContainer = cont,
        surfaceContainerHigh = high,
        surfaceVariant = varSurf,
        onBackground = onSurf,
        onSurface = onSurf,
        onSurfaceVariant = onVar,
        outline = outline,
        outlineVariant = outlineVar
    )
}

private val CobaltLightColorScheme = lightColorScheme(
    primary = CobaltLightPrimary,
    onPrimary = CobaltLightOnPrimary,
    primaryContainer = CobaltLightPrimaryContainer,
    onPrimaryContainer = CobaltLightOnPrimaryContainer,
    secondary = CobaltLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD0EEFC),
    onSecondaryContainer = Color(0xFF073B59),
    tertiary = CobaltLightTertiary,
    background = CobaltLightBg,
    surface = CobaltLightSurface,
    surfaceContainerLow = CobaltLightSurfaceLow,
    surfaceContainer = Color(0xFFE3EAF8),
    surfaceContainerHigh = CobaltLightSurfaceHigh,
    surfaceVariant = CobaltLightSurfaceHigh,
    onBackground = CobaltLightOnSurface,
    onSurface = CobaltLightOnSurface,
    onSurfaceVariant = CobaltLightOnSurfaceVariant,
    outline = CobaltLightOutline,
    outlineVariant = CobaltLightOutline
)

private val TerracottaLightColorScheme = lightColorScheme(
    primary = TerracottaLightPrimary,
    onPrimary = TerracottaLightOnPrimary,
    primaryContainer = TerracottaLightPrimaryContainer,
    onPrimaryContainer = TerracottaLightOnPrimaryContainer,
    secondary = TerracottaLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFCE4CA),
    onSecondaryContainer = Color(0xFF4D2304),
    tertiary = TerracottaLightTertiary,
    background = TerracottaLightBg,
    surface = TerracottaLightSurface,
    surfaceContainerLow = TerracottaLightSurfaceLow,
    surfaceContainer = Color(0xFFF1E5E0),
    surfaceContainerHigh = TerracottaLightSurfaceHigh,
    surfaceVariant = TerracottaLightSurfaceHigh,
    onBackground = TerracottaLightOnSurface,
    onSurface = TerracottaLightOnSurface,
    onSurfaceVariant = TerracottaLightOnSurfaceVariant,
    outline = TerracottaLightOutline,
    outlineVariant = TerracottaLightOutline
)

private val SaffronLightColorScheme = lightColorScheme(
    primary = SaffronLightPrimary,
    onPrimary = SaffronLightOnPrimary,
    primaryContainer = SaffronLightPrimaryContainer,
    onPrimaryContainer = SaffronLightOnPrimaryContainer,
    secondary = SaffronLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCEBE8),
    onSecondaryContainer = Color(0xFF083935),
    tertiary = SaffronLightTertiary,
    background = SaffronLightBg,
    surface = SaffronLightSurface,
    surfaceContainerLow = SaffronLightSurfaceLow,
    surfaceContainer = Color(0xFFF1E8D5),
    surfaceContainerHigh = SaffronLightSurfaceHigh,
    surfaceVariant = SaffronLightSurfaceHigh,
    onBackground = SaffronLightOnSurface,
    onSurface = SaffronLightOnSurface,
    onSurfaceVariant = SaffronLightOnSurfaceVariant,
    outline = SaffronLightOutline,
    outlineVariant = SaffronLightOutline
)

private val ViridianLightColorScheme = lightColorScheme(
    primary = ViridianLightPrimary,
    onPrimary = ViridianLightOnPrimary,
    primaryContainer = ViridianLightPrimaryContainer,
    onPrimaryContainer = ViridianLightOnPrimaryContainer,
    secondary = ViridianLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCF0C7),
    onSecondaryContainer = Color(0xFF233B06),
    tertiary = ViridianLightTertiary,
    background = ViridianLightBg,
    surface = ViridianLightSurface,
    surfaceContainerLow = ViridianLightSurfaceLow,
    surfaceContainer = Color(0xFFE3ECE5),
    surfaceContainerHigh = ViridianLightSurfaceHigh,
    surfaceVariant = ViridianLightSurfaceHigh,
    onBackground = ViridianLightOnSurface,
    onSurface = ViridianLightOnSurface,
    onSurfaceVariant = ViridianLightOnSurfaceVariant,
    outline = ViridianLightOutline,
    outlineVariant = ViridianLightOutline
)

private val AmethystLightColorScheme = lightColorScheme(
    primary = AmethystLightPrimary,
    onPrimary = AmethystLightOnPrimary,
    primaryContainer = AmethystLightPrimaryContainer,
    onPrimaryContainer = AmethystLightOnPrimaryContainer,
    secondary = AmethystLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFCD6E6),
    onSecondaryContainer = Color(0xFF560A29),
    tertiary = AmethystLightTertiary,
    background = AmethystLightBg,
    surface = AmethystLightSurface,
    surfaceContainerLow = AmethystLightSurfaceLow,
    surfaceContainer = Color(0xFFE8E1F4),
    surfaceContainerHigh = AmethystLightSurfaceHigh,
    surfaceVariant = AmethystLightSurfaceHigh,
    onBackground = AmethystLightOnSurface,
    onSurface = AmethystLightOnSurface,
    onSurfaceVariant = AmethystLightOnSurfaceVariant,
    outline = AmethystLightOutline,
    outlineVariant = AmethystLightOutline
)

private val TitaniumLightColorScheme = lightColorScheme(
    primary = TitaniumLightPrimary,
    onPrimary = TitaniumLightOnPrimary,
    primaryContainer = TitaniumLightPrimaryContainer,
    onPrimaryContainer = TitaniumLightOnPrimaryContainer,
    secondary = TitaniumLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDEEF6),
    onSecondaryContainer = Color(0xFF083948),
    tertiary = TitaniumLightTertiary,
    background = TitaniumLightBg,
    surface = TitaniumLightSurface,
    surfaceContainerLow = TitaniumLightSurfaceLow,
    surfaceContainer = Color(0xFFE5E8EE),
    surfaceContainerHigh = TitaniumLightSurfaceHigh,
    surfaceVariant = TitaniumLightSurfaceHigh,
    onBackground = TitaniumLightOnSurface,
    onSurface = TitaniumLightOnSurface,
    onSurfaceVariant = TitaniumLightOnSurfaceVariant,
    outline = TitaniumLightOutline,
    outlineVariant = TitaniumLightOutline
)

private val CrimsonLightColorScheme = lightColorScheme(
    primary = CrimsonLightPrimary,
    onPrimary = CrimsonLightOnPrimary,
    primaryContainer = CrimsonLightPrimaryContainer,
    onPrimaryContainer = CrimsonLightOnPrimaryContainer,
    secondary = CrimsonLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFDE6C2),
    onSecondaryContainer = Color(0xFF532800),
    tertiary = CrimsonLightTertiary,
    background = CrimsonLightBg,
    surface = CrimsonLightSurface,
    surfaceContainerLow = CrimsonLightSurfaceLow,
    surfaceContainer = Color(0xFFF4E4E4),
    surfaceContainerHigh = CrimsonLightSurfaceHigh,
    surfaceVariant = CrimsonLightSurfaceHigh,
    onBackground = CrimsonLightOnSurface,
    onSurface = CrimsonLightOnSurface,
    onSurfaceVariant = CrimsonLightOnSurfaceVariant,
    outline = CrimsonLightOutline,
    outlineVariant = CrimsonLightOutline
)

private val CeruleanLightColorScheme = lightColorScheme(
    primary = CeruleanLightPrimary,
    onPrimary = CeruleanLightOnPrimary,
    primaryContainer = CeruleanLightPrimaryContainer,
    onPrimaryContainer = CeruleanLightOnPrimaryContainer,
    secondary = CeruleanLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCF2EE),
    onSecondaryContainer = Color(0xFF063D38),
    tertiary = CeruleanLightTertiary,
    background = CeruleanLightBg,
    surface = CeruleanLightSurface,
    surfaceContainerLow = CeruleanLightSurfaceLow,
    surfaceContainer = Color(0xFFDDF0F8),
    surfaceContainerHigh = CeruleanLightSurfaceHigh,
    surfaceVariant = CeruleanLightSurfaceHigh,
    onBackground = CeruleanLightOnSurface,
    onSurface = CeruleanLightOnSurface,
    onSurfaceVariant = CeruleanLightOnSurfaceVariant,
    outline = CeruleanLightOutline,
    outlineVariant = CeruleanLightOutline
)

private val MintLightColorScheme = lightColorScheme(
    primary = MintLightPrimary,
    onPrimary = MintLightOnPrimary,
    primaryContainer = MintLightPrimaryContainer,
    onPrimaryContainer = MintLightOnPrimaryContainer,
    secondary = MintLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE1F5C4),
    onSecondaryContainer = Color(0xFF284204),
    tertiary = MintLightTertiary,
    background = MintLightBg,
    surface = MintLightSurface,
    surfaceContainerLow = MintLightSurfaceLow,
    surfaceContainer = Color(0xFFDCF0E9),
    surfaceContainerHigh = MintLightSurfaceHigh,
    surfaceVariant = MintLightSurfaceHigh,
    onBackground = MintLightOnSurface,
    onSurface = MintLightOnSurface,
    onSurfaceVariant = MintLightOnSurfaceVariant,
    outline = MintLightOutline,
    outlineVariant = MintLightOutline
)

private val CopperLightColorScheme = lightColorScheme(
    primary = CopperLightPrimary,
    onPrimary = CopperLightOnPrimary,
    primaryContainer = CopperLightPrimaryContainer,
    onPrimaryContainer = CopperLightOnPrimaryContainer,
    secondary = CopperLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFCE6C3),
    onSecondaryContainer = Color(0xFF4C2500),
    tertiary = CopperLightTertiary,
    background = CopperLightBg,
    surface = CopperLightSurface,
    surfaceContainerLow = CopperLightSurfaceLow,
    surfaceContainer = Color(0xFFF1E5D7),
    surfaceContainerHigh = CopperLightSurfaceHigh,
    surfaceVariant = CopperLightSurfaceHigh,
    onBackground = CopperLightOnSurface,
    onSurface = CopperLightOnSurface,
    onSurfaceVariant = CopperLightOnSurfaceVariant,
    outline = CopperLightOutline,
    outlineVariant = CopperLightOutline
)

private val BerryLightColorScheme = lightColorScheme(
    primary = BerryLightPrimary,
    onPrimary = BerryLightOnPrimary,
    primaryContainer = BerryLightPrimaryContainer,
    onPrimaryContainer = BerryLightOnPrimaryContainer,
    secondary = BerryLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEED9FF),
    onSecondaryContainer = Color(0xFF3E086B),
    tertiary = BerryLightTertiary,
    background = BerryLightBg,
    surface = BerryLightSurface,
    surfaceContainerLow = BerryLightSurfaceLow,
    surfaceContainer = Color(0xFFF4DFEC),
    surfaceContainerHigh = BerryLightSurfaceHigh,
    surfaceVariant = BerryLightSurfaceHigh,
    onBackground = BerryLightOnSurface,
    onSurface = BerryLightOnSurface,
    onSurfaceVariant = BerryLightOnSurfaceVariant,
    outline = BerryLightOutline,
    outlineVariant = BerryLightOutline
)

private val CoralLightColorScheme = lightColorScheme(
    primary = CoralLightPrimary,
    onPrimary = CoralLightOnPrimary,
    primaryContainer = CoralLightPrimaryContainer,
    onPrimaryContainer = CoralLightOnPrimaryContainer,
    secondary = CoralLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDEFF7),
    onSecondaryContainer = Color(0xFF063D4C),
    tertiary = CoralLightTertiary,
    background = CoralLightBg,
    surface = CoralLightSurface,
    surfaceContainerLow = CoralLightSurfaceLow,
    surfaceContainer = Color(0xFFF5E6E1),
    surfaceContainerHigh = CoralLightSurfaceHigh,
    surfaceVariant = CoralLightSurfaceHigh,
    onBackground = CoralLightOnSurface,
    onSurface = CoralLightOnSurface,
    onSurfaceVariant = CoralLightOnSurfaceVariant,
    outline = CoralLightOutline,
    outlineVariant = CoralLightOutline
)

internal fun buildStudioDesignSpec(
    mode: AppThemeMode,
    isDark: Boolean,
    isAmoled: Boolean = false,
    colorScheme: ColorScheme
): StudioDesignSpec {
    val baseCard = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surface
    val opaqueSelected = lerp(colorScheme.surface, colorScheme.primary, if (isDark) 0.17f else 0.11f)
    val opaqueLastOpened = lerp(colorScheme.surface, colorScheme.primary, if (isDark) 0.10f else 0.05f)
    val opaqueActiveAccount = lerp(colorScheme.surface, colorScheme.primary, if (isDark) 0.15f else 0.09f)
    val opaqueSelectionBar = lerp(colorScheme.surfaceContainerHigh, colorScheme.primary, if (isDark) 0.18f else 0.12f)
    val heroStart = lerp(colorScheme.surfaceContainerHigh, colorScheme.primary, if (isDark) 0.14f else 0.09f)
    val heroEnd = colorScheme.surfaceContainerHigh
    val calmOutline = if (isDark) colorScheme.outlineVariant else colorScheme.outline

    return when (mode) {
        AppThemeMode.COBALT_MERIDIAN -> StudioDesignSpec(
            themeMode = mode,
            isDark = isDark,
            isAmoled = isAmoled,
            iconPackLabel = "Rounded",
            containerShapeLabel = "Circle",
            folderIcon = Icons.Rounded.Folder,
            sharedFolderIcon = Icons.Rounded.FolderShared,
            sharedDriveIcon = Icons.Rounded.Dns,
            videoIcon = Icons.Rounded.Movie,
            audioIcon = Icons.Rounded.GraphicEq,
            imageIcon = Icons.Rounded.PhotoLibrary,
            pdfIcon = Icons.Rounded.PictureAsPdf,
            docIcon = Icons.Rounded.Article,
            sheetIcon = Icons.Rounded.TableChart,
            slideIcon = Icons.Rounded.Slideshow,
            apkIcon = Icons.Rounded.Android,
            archiveIcon = Icons.Rounded.FolderZip,
            codeIcon = Icons.Rounded.Code,
            textIcon = Icons.Rounded.Description,
            otherIcon = Icons.Rounded.InsertDriveFile,
            folderColor = if (isDark) CobaltDarkPrimary else CobaltLightPrimary,
            sharedDriveColor = if (isDark) CobaltDarkSecondary else CobaltLightSecondary,
            sharedWithMeColor = if (isDark) CobaltDarkTertiary else CobaltLightTertiary,
            videoColor = if (isDark) Color(0xFFF08CA0) else Color(0xFFD81B60),
            audioColor = if (isDark) Color(0xFFF2B66D) else Color(0xFFD97706),
            imageColor = if (isDark) Color(0xFF6CD6EB) else Color(0xFF0284C7),
            pdfColor = if (isDark) Color(0xFFEF8282) else Color(0xFFDC2626),
            docColor = if (isDark) CobaltDarkPrimary else CobaltLightPrimary,
            sheetColor = if (isDark) Color(0xFF6FD39B) else Color(0xFF15803D),
            slideColor = if (isDark) Color(0xFFF29D6B) else Color(0xFFEA580C),
            apkColor = if (isDark) Color(0xFFA7D977) else Color(0xFF4D7C0F),
            archiveColor = if (isDark) Color(0xFFB89CF2) else Color(0xFF7C3AED),
            codeColor = if (isDark) Color(0xFF5AD6CE) else Color(0xFF0D9488),
            textColor = if (isDark) Color(0xFF9AA9C2) else Color(0xFF475569),
            otherColor = if (isDark) Color(0xFF8A98B0) else Color(0xFF64748B),
            cardCornerRadius = 17.dp,
            cardBorderWidth = 1.dp,
            activeBorderWidth = 1.8.dp,
            cardBorderColor = calmOutline,
            iconContainerShape = RoundedCornerShape(50),
            iconContainerBorderWidth = 1.1.dp,
            iconContainerFillAlpha = if (isDark) 0.16f else 0.13f,
            unselectedCardColor = baseCard,
            selectedCardColor = opaqueSelected,
            lastOpenedCardColor = opaqueLastOpened,
            activeAccountCardColor = opaqueActiveAccount,
            selectionBarColor = opaqueSelectionBar,
            heroGradientStart = heroStart,
            heroGradientEnd = heroEnd,
            badgeCornerRadius = 9.dp
        )

        AppThemeMode.TERRACOTTA_CLAY -> StudioDesignSpec(
            themeMode = mode,
            isDark = isDark,
            isAmoled = isAmoled,
            iconPackLabel = "Outlined",
            containerShapeLabel = "Squircle",
            folderIcon = Icons.Outlined.FolderOpen,
            sharedFolderIcon = Icons.Outlined.FolderShared,
            sharedDriveIcon = Icons.Outlined.Storage,
            videoIcon = Icons.Outlined.Videocam,
            audioIcon = Icons.Outlined.LibraryMusic,
            imageIcon = Icons.Outlined.Image,
            pdfIcon = Icons.Outlined.PictureAsPdf,
            docIcon = Icons.Outlined.EditNote,
            sheetIcon = Icons.Outlined.GridOn,
            slideIcon = Icons.Outlined.PresentToAll,
            apkIcon = Icons.Outlined.DeveloperMode,
            archiveIcon = Icons.Outlined.Inventory2,
            codeIcon = Icons.Outlined.Terminal,
            textIcon = Icons.Outlined.Subject,
            otherIcon = Icons.Outlined.Drafts,
            folderColor = if (isDark) TerracottaDarkPrimary else TerracottaLightPrimary,
            sharedDriveColor = if (isDark) TerracottaDarkSecondary else TerracottaLightSecondary,
            sharedWithMeColor = if (isDark) TerracottaDarkTertiary else TerracottaLightTertiary,
            videoColor = if (isDark) Color(0xFFF08CA5) else Color(0xFFBE123C),
            audioColor = if (isDark) Color(0xFFF0B475) else Color(0xFFB45309),
            imageColor = if (isDark) Color(0xFF72C8D8) else Color(0xFF0E7490),
            pdfColor = if (isDark) Color(0xFFEE8A76) else Color(0xFFB83E2B),
            docColor = if (isDark) Color(0xFF83B1EA) else Color(0xFF1D4ED8),
            sheetColor = if (isDark) Color(0xFF79CF9E) else Color(0xFF15803D),
            slideColor = if (isDark) Color(0xFFF29D6B) else Color(0xFFC2410C),
            apkColor = if (isDark) Color(0xFFA8D678) else Color(0xFF4D7C0F),
            archiveColor = if (isDark) Color(0xFFC89CEF) else Color(0xFF7E22CE),
            codeColor = if (isDark) Color(0xFF66CEC6) else Color(0xFF0F766E),
            textColor = if (isDark) Color(0xFFB4A39D) else Color(0xFF66504A),
            otherColor = if (isDark) Color(0xFF9E8E88) else Color(0xFF7C6660),
            cardCornerRadius = 15.dp,
            cardBorderWidth = 1.dp,
            activeBorderWidth = 1.9.dp,
            cardBorderColor = calmOutline,
            iconContainerShape = RoundedCornerShape(14.dp),
            iconContainerBorderWidth = 1.2.dp,
            iconContainerFillAlpha = if (isDark) 0.16f else 0.12f,
            unselectedCardColor = baseCard,
            selectedCardColor = opaqueSelected,
            lastOpenedCardColor = opaqueLastOpened,
            activeAccountCardColor = opaqueActiveAccount,
            selectionBarColor = opaqueSelectionBar,
            heroGradientStart = heroStart,
            heroGradientEnd = heroEnd,
            badgeCornerRadius = 7.dp
        )

        AppThemeMode.SAFFRON_OCHRE -> StudioDesignSpec(
            themeMode = mode,
            isDark = isDark,
            isAmoled = isAmoled,
            iconPackLabel = "Sharp",
            containerShapeLabel = "Rounded Square",
            folderIcon = Icons.Sharp.FolderCopy,
            sharedFolderIcon = Icons.Sharp.FolderShared,
            sharedDriveIcon = Icons.Sharp.Dns,
            videoIcon = Icons.Sharp.Theaters,
            audioIcon = Icons.Sharp.Headphones,
            imageIcon = Icons.Sharp.Collections,
            pdfIcon = Icons.Sharp.PictureAsPdf,
            docIcon = Icons.Sharp.Feed,
            sheetIcon = Icons.Sharp.PivotTableChart,
            slideIcon = Icons.Sharp.VideoLabel,
            apkIcon = Icons.Sharp.Adb,
            archiveIcon = Icons.Sharp.Archive,
            codeIcon = Icons.Sharp.DataObject,
            textIcon = Icons.Sharp.Notes,
            otherIcon = Icons.Sharp.FilePresent,
            folderColor = if (isDark) SaffronDarkPrimary else SaffronLightPrimary,
            sharedDriveColor = if (isDark) SaffronDarkSecondary else SaffronLightSecondary,
            sharedWithMeColor = if (isDark) SaffronDarkTertiary else SaffronLightTertiary,
            videoColor = if (isDark) Color(0xFFEE8798) else Color(0xFFC81E4B),
            audioColor = if (isDark) SaffronDarkPrimary else SaffronLightPrimary,
            imageColor = if (isDark) Color(0xFF6CC8E0) else Color(0xFF0369A1),
            pdfColor = if (isDark) Color(0xFFED8278) else Color(0xFFB91C1C),
            docColor = if (isDark) Color(0xFF82B0EE) else Color(0xFF1D4ED8),
            sheetColor = if (isDark) Color(0xFF77CFA0) else Color(0xFF15803D),
            slideColor = if (isDark) Color(0xFFF49468) else Color(0xFFC2410C),
            apkColor = if (isDark) Color(0xFFA9D676) else Color(0xFF4D7C0F),
            archiveColor = if (isDark) Color(0xFFC49AF2) else Color(0xFF6D28D9),
            codeColor = if (isDark) SaffronDarkSecondary else SaffronLightSecondary,
            textColor = if (isDark) Color(0xFFB5ABA0) else Color(0xFF645742),
            otherColor = if (isDark) Color(0xFF9E9489) else Color(0xFF7D6F59),
            cardCornerRadius = 12.dp,
            cardBorderWidth = 1.dp,
            activeBorderWidth = 2.dp,
            cardBorderColor = calmOutline,
            iconContainerShape = RoundedCornerShape(9.dp),
            iconContainerBorderWidth = 1.1.dp,
            iconContainerFillAlpha = if (isDark) 0.16f else 0.13f,
            unselectedCardColor = baseCard,
            selectedCardColor = opaqueSelected,
            lastOpenedCardColor = opaqueLastOpened,
            activeAccountCardColor = opaqueActiveAccount,
            selectionBarColor = opaqueSelectionBar,
            heroGradientStart = heroStart,
            heroGradientEnd = heroEnd,
            badgeCornerRadius = 5.dp
        )

        AppThemeMode.VIRIDIAN_MOSS -> StudioDesignSpec(
            themeMode = mode,
            isDark = isDark,
            isAmoled = isAmoled,
            iconPackLabel = "TwoTone",
            containerShapeLabel = "Soft Pill",
            folderIcon = Icons.TwoTone.Folder,
            sharedFolderIcon = Icons.TwoTone.FolderShared,
            sharedDriveIcon = Icons.TwoTone.CloudQueue,
            videoIcon = Icons.TwoTone.PlayCircle,
            audioIcon = Icons.TwoTone.AudioFile,
            imageIcon = Icons.TwoTone.Wallpaper,
            pdfIcon = Icons.TwoTone.PictureAsPdf,
            docIcon = Icons.TwoTone.Assignment,
            sheetIcon = Icons.TwoTone.Dataset,
            slideIcon = Icons.TwoTone.OndemandVideo,
            apkIcon = Icons.TwoTone.BugReport,
            archiveIcon = Icons.TwoTone.FolderZip,
            codeIcon = Icons.TwoTone.IntegrationInstructions,
            textIcon = Icons.TwoTone.ReceiptLong,
            otherIcon = Icons.TwoTone.InsertDriveFile,
            folderColor = if (isDark) ViridianDarkPrimary else ViridianLightPrimary,
            sharedDriveColor = if (isDark) ViridianDarkTertiary else ViridianLightTertiary,
            sharedWithMeColor = if (isDark) ViridianDarkSecondary else ViridianLightSecondary,
            videoColor = if (isDark) Color(0xFFED89A4) else Color(0xFFBE185D),
            audioColor = if (isDark) Color(0xFFE8C164) else Color(0xFFCA8A04),
            imageColor = if (isDark) Color(0xFF6CC9E8) else Color(0xFF0284C7),
            pdfColor = if (isDark) Color(0xFFED8080) else Color(0xFFDC2626),
            docColor = if (isDark) Color(0xFF7FB1EC) else Color(0xFF1D4ED8),
            sheetColor = if (isDark) ViridianDarkPrimary else ViridianLightPrimary,
            slideColor = if (isDark) Color(0xFFF09D6C) else Color(0xFFEA580C),
            apkColor = if (isDark) ViridianDarkSecondary else ViridianLightSecondary,
            archiveColor = if (isDark) Color(0xFFB99CF0) else Color(0xFF7C3AED),
            codeColor = if (isDark) ViridianDarkTertiary else ViridianLightTertiary,
            textColor = if (isDark) Color(0xFF99B0A2) else Color(0xFF486051),
            otherColor = if (isDark) Color(0xFF839B8C) else Color(0xFF60796A),
            cardCornerRadius = 18.dp,
            cardBorderWidth = 1.dp,
            activeBorderWidth = 1.8.dp,
            cardBorderColor = calmOutline,
            iconContainerShape = RoundedCornerShape(18.dp),
            iconContainerBorderWidth = 1.2.dp,
            iconContainerFillAlpha = if (isDark) 0.16f else 0.13f,
            unselectedCardColor = baseCard,
            selectedCardColor = opaqueSelected,
            lastOpenedCardColor = opaqueLastOpened,
            activeAccountCardColor = opaqueActiveAccount,
            selectionBarColor = opaqueSelectionBar,
            heroGradientStart = heroStart,
            heroGradientEnd = heroEnd,
            badgeCornerRadius = 10.dp
        )

        AppThemeMode.AMETHYST_DUSK -> StudioDesignSpec(
            themeMode = mode,
            isDark = isDark,
            isAmoled = isAmoled,
            iconPackLabel = "Editorial",
            containerShapeLabel = "Bevel Square",
            folderIcon = Icons.Filled.FolderSpecial,
            sharedFolderIcon = Icons.Filled.FolderShared,
            sharedDriveIcon = Icons.Filled.Hub,
            videoIcon = Icons.Filled.SlowMotionVideo,
            audioIcon = Icons.Filled.MusicNote,
            imageIcon = Icons.Filled.BurstMode,
            pdfIcon = Icons.Filled.PictureAsPdf,
            docIcon = Icons.Filled.MenuBook,
            sheetIcon = Icons.Filled.ViewWeek,
            slideIcon = Icons.Filled.WebStories,
            apkIcon = Icons.Filled.Apps,
            archiveIcon = Icons.Filled.AllInbox,
            codeIcon = Icons.Filled.DeveloperBoard,
            textIcon = Icons.Filled.TextSnippet,
            otherIcon = Icons.Filled.Task,
            folderColor = if (isDark) AmethystDarkPrimary else AmethystLightPrimary,
            sharedDriveColor = if (isDark) AmethystDarkSecondary else AmethystLightSecondary,
            sharedWithMeColor = if (isDark) AmethystDarkTertiary else AmethystLightTertiary,
            videoColor = if (isDark) AmethystDarkSecondary else AmethystLightSecondary,
            audioColor = if (isDark) Color(0xFFF2BE6A) else Color(0xFFD97706),
            imageColor = if (isDark) Color(0xFF72C9EE) else Color(0xFF0284C7),
            pdfColor = if (isDark) Color(0xFFEF8286) else Color(0xFFDC2626),
            docColor = if (isDark) AmethystDarkTertiary else AmethystLightTertiary,
            sheetColor = if (isDark) Color(0xFF74D19E) else Color(0xFF15803D),
            slideColor = if (isDark) Color(0xFFF29E6E) else Color(0xFFEA580C),
            apkColor = if (isDark) Color(0xFFAAD879) else Color(0xFF4D7C0F),
            archiveColor = if (isDark) AmethystDarkPrimary else AmethystLightPrimary,
            codeColor = if (isDark) Color(0xFF5ED4CB) else Color(0xFF0F766E),
            textColor = if (isDark) Color(0xFFABA3BE) else Color(0xFF5A4E70),
            otherColor = if (isDark) Color(0xFF968EA9) else Color(0xFF726588),
            cardCornerRadius = 14.dp,
            cardBorderWidth = 1.dp,
            activeBorderWidth = 2.dp,
            cardBorderColor = calmOutline,
            iconContainerShape = RoundedCornerShape(11.dp),
            iconContainerBorderWidth = 1.2.dp,
            iconContainerFillAlpha = if (isDark) 0.17f else 0.13f,
            unselectedCardColor = baseCard,
            selectedCardColor = opaqueSelected,
            lastOpenedCardColor = opaqueLastOpened,
            activeAccountCardColor = opaqueActiveAccount,
            selectionBarColor = opaqueSelectionBar,
            heroGradientStart = heroStart,
            heroGradientEnd = heroEnd,
            badgeCornerRadius = 6.dp
        )

        AppThemeMode.TITANIUM_SLATE -> StudioDesignSpec(
            themeMode = mode,
            isDark = isDark,
            isAmoled = isAmoled,
            iconPackLabel = "Technical",
            containerShapeLabel = "Chamfer Square",
            folderIcon = Icons.Outlined.SnippetFolder,
            sharedFolderIcon = Icons.Outlined.FolderShared,
            sharedDriveIcon = Icons.Outlined.ViewInAr,
            videoIcon = Icons.Outlined.VideoFile,
            audioIcon = Icons.Outlined.Audiotrack,
            imageIcon = Icons.Outlined.Filter,
            pdfIcon = Icons.Outlined.PictureAsPdf,
            docIcon = Icons.Outlined.TextFields,
            sheetIcon = Icons.Outlined.ViewComfy,
            slideIcon = Icons.Outlined.SmartDisplay,
            apkIcon = Icons.Outlined.Memory,
            archiveIcon = Icons.Outlined.AllInbox,
            codeIcon = Icons.Outlined.Code,
            textIcon = Icons.Outlined.SpeakerNotes,
            otherIcon = Icons.Outlined.FindInPage,
            folderColor = if (isDark) TitaniumDarkPrimary else TitaniumLightPrimary,
            sharedDriveColor = if (isDark) TitaniumDarkSecondary else TitaniumLightSecondary,
            sharedWithMeColor = if (isDark) TitaniumDarkTertiary else TitaniumLightTertiary,
            videoColor = if (isDark) Color(0xFFEB8686) else Color(0xFFDC2626),
            audioColor = if (isDark) Color(0xFFEBB86A) else Color(0xFFD97706),
            imageColor = if (isDark) Color(0xFF7CB4EE) else Color(0xFF2563EB),
            pdfColor = if (isDark) Color(0xFFED8699) else Color(0xFFB91C1C),
            docColor = if (isDark) Color(0xFF7FB1EC) else Color(0xFF1D4ED8),
            sheetColor = if (isDark) Color(0xFF76CF9E) else Color(0xFF15803D),
            slideColor = if (isDark) Color(0xFFF0A170) else Color(0xFFC2410C),
            apkColor = if (isDark) Color(0xFFABD67A) else Color(0xFF4D7C0F),
            archiveColor = if (isDark) TitaniumDarkPrimary else TitaniumLightPrimary,
            codeColor = if (isDark) TitaniumDarkSecondary else TitaniumLightSecondary,
            textColor = if (isDark) Color(0xFFA0A7B3) else Color(0xFF525B6B),
            otherColor = if (isDark) Color(0xFF8B93A0) else Color(0xFF6B7280),
            cardCornerRadius = 10.dp,
            cardBorderWidth = 1.dp,
            activeBorderWidth = 2.dp,
            cardBorderColor = calmOutline,
            iconContainerShape = RoundedCornerShape(6.dp),
            iconContainerBorderWidth = 1.dp,
            iconContainerFillAlpha = if (isDark) 0.14f else 0.10f,
            unselectedCardColor = baseCard,
            selectedCardColor = opaqueSelected,
            lastOpenedCardColor = opaqueLastOpened,
            activeAccountCardColor = opaqueActiveAccount,
            selectionBarColor = opaqueSelectionBar,
            heroGradientStart = heroStart,
            heroGradientEnd = heroEnd,
            badgeCornerRadius = 4.dp
        )

        AppThemeMode.CRIMSON_VERMILION -> StudioDesignSpec(
            themeMode = mode,
            isDark = isDark,
            isAmoled = isAmoled,
            iconPackLabel = "Bold Sharp",
            containerShapeLabel = "Sharp Frame",
            folderIcon = Icons.Sharp.Folder,
            sharedFolderIcon = Icons.Sharp.FolderShared,
            sharedDriveIcon = Icons.Sharp.Storage,
            videoIcon = Icons.Sharp.OndemandVideo,
            audioIcon = Icons.Sharp.Album,
            imageIcon = Icons.Sharp.BurstMode,
            pdfIcon = Icons.Sharp.PictureAsPdf,
            docIcon = Icons.Sharp.Description,
            sheetIcon = Icons.Sharp.GridView,
            slideIcon = Icons.Sharp.PresentToAll,
            apkIcon = Icons.Sharp.Android,
            archiveIcon = Icons.Sharp.Inventory2,
            codeIcon = Icons.Sharp.Terminal,
            textIcon = Icons.Sharp.ShortText,
            otherIcon = Icons.Sharp.InsertDriveFile,
            folderColor = if (isDark) CrimsonDarkPrimary else CrimsonLightPrimary,
            sharedDriveColor = if (isDark) CrimsonDarkSecondary else CrimsonLightSecondary,
            sharedWithMeColor = if (isDark) CrimsonDarkTertiary else CrimsonLightTertiary,
            videoColor = if (isDark) CrimsonDarkPrimary else CrimsonLightPrimary,
            audioColor = if (isDark) CrimsonDarkSecondary else CrimsonLightSecondary,
            imageColor = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1),
            pdfColor = if (isDark) Color(0xFFFB7185) else Color(0xFFBE123C),
            docColor = if (isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8),
            sheetColor = if (isDark) Color(0xFF6EE7B7) else Color(0xFF047857),
            slideColor = if (isDark) Color(0xFFFDBA74) else Color(0xFFC2410C),
            apkColor = if (isDark) Color(0xFFBEF264) else Color(0xFF4D7C0F),
            archiveColor = if (isDark) Color(0xFFD8B4FE) else Color(0xFF7E22CE),
            codeColor = if (isDark) Color(0xFF5EEAD4) else Color(0xFF0F766E),
            textColor = if (isDark) Color(0xFFC4A7A7) else Color(0xFF664B4B),
            otherColor = if (isDark) Color(0xFFA88F8F) else Color(0xFF7C5E5E),
            cardCornerRadius = 10.dp,
            cardBorderWidth = 1.8.dp,
            activeBorderWidth = 2.4.dp,
            cardBorderColor = (if (isDark) CrimsonDarkPrimary else CrimsonLightPrimary).copy(alpha = if (isDark) 0.42f else 0.30f),
            iconContainerShape = RoundedCornerShape(8.dp),
            iconContainerBorderWidth = 1.6.dp,
            iconContainerFillAlpha = if (isDark) 0.18f else 0.13f,
            unselectedCardColor = baseCard,
            selectedCardColor = opaqueSelected,
            lastOpenedCardColor = opaqueLastOpened,
            activeAccountCardColor = opaqueActiveAccount,
            selectionBarColor = opaqueSelectionBar,
            heroGradientStart = heroStart,
            heroGradientEnd = heroEnd,
            badgeCornerRadius = 4.dp
        )

        AppThemeMode.CERULEAN_LAGOON -> StudioDesignSpec(
            themeMode = mode,
            isDark = isDark,
            isAmoled = isAmoled,
            iconPackLabel = "Airy Outline",
            containerShapeLabel = "Open Pill",
            folderIcon = Icons.Outlined.Folder,
            sharedFolderIcon = Icons.Outlined.FolderShared,
            sharedDriveIcon = Icons.Outlined.Cloud,
            videoIcon = Icons.Outlined.Movie,
            audioIcon = Icons.Outlined.Headphones,
            imageIcon = Icons.Outlined.Photo,
            pdfIcon = Icons.Outlined.PictureAsPdf,
            docIcon = Icons.Outlined.Article,
            sheetIcon = Icons.Outlined.TableChart,
            slideIcon = Icons.Outlined.Slideshow,
            apkIcon = Icons.Outlined.Android,
            archiveIcon = Icons.Outlined.FolderZip,
            codeIcon = Icons.Outlined.DataObject,
            textIcon = Icons.Outlined.Notes,
            otherIcon = Icons.Outlined.InsertDriveFile,
            folderColor = if (isDark) CeruleanDarkPrimary else CeruleanLightPrimary,
            sharedDriveColor = if (isDark) CeruleanDarkSecondary else CeruleanLightSecondary,
            sharedWithMeColor = if (isDark) CeruleanDarkTertiary else CeruleanLightTertiary,
            videoColor = if (isDark) Color(0xFFF472B6) else Color(0xFFBE185D),
            audioColor = if (isDark) Color(0xFFFCD34D) else Color(0xFFB45309),
            imageColor = if (isDark) CeruleanDarkPrimary else CeruleanLightPrimary,
            pdfColor = if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626),
            docColor = if (isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8),
            sheetColor = if (isDark) Color(0xFF6EE7B7) else Color(0xFF047857),
            slideColor = if (isDark) Color(0xFFFDBA74) else Color(0xFFEA580C),
            apkColor = if (isDark) Color(0xFFA3E635) else Color(0xFF4D7C0F),
            archiveColor = if (isDark) Color(0xFFC4B5FD) else Color(0xFF6D28D9),
            codeColor = if (isDark) CeruleanDarkSecondary else CeruleanLightSecondary,
            textColor = if (isDark) Color(0xFF95B3C4) else Color(0xFF435E6E),
            otherColor = if (isDark) Color(0xFF7D9CAE) else Color(0xFF5D7888),
            cardCornerRadius = 22.dp,
            cardBorderWidth = 0.dp,
            activeBorderWidth = 1.6.dp,
            cardBorderColor = Color.Transparent,
            iconContainerShape = RoundedCornerShape(50),
            iconContainerBorderWidth = 0.dp,
            iconContainerFillAlpha = if (isDark) 0.18f else 0.14f,
            unselectedCardColor = if (isDark) colorScheme.surfaceContainer else colorScheme.surface,
            selectedCardColor = opaqueSelected,
            lastOpenedCardColor = opaqueLastOpened,
            activeAccountCardColor = opaqueActiveAccount,
            selectionBarColor = opaqueSelectionBar,
            heroGradientStart = heroStart,
            heroGradientEnd = heroEnd,
            badgeCornerRadius = 12.dp
        )

        AppThemeMode.MINT_CELADON -> StudioDesignSpec(
            themeMode = mode,
            isDark = isDark,
            isAmoled = isAmoled,
            iconPackLabel = "Organic",
            containerShapeLabel = "Jade Pill",
            folderIcon = Icons.Rounded.FolderOpen,
            sharedFolderIcon = Icons.Rounded.FolderShared,
            sharedDriveIcon = Icons.Rounded.CloudQueue,
            videoIcon = Icons.Rounded.Videocam,
            audioIcon = Icons.Rounded.MusicNote,
            imageIcon = Icons.Rounded.Image,
            pdfIcon = Icons.Rounded.PictureAsPdf,
            docIcon = Icons.Rounded.MenuBook,
            sheetIcon = Icons.Rounded.GridOn,
            slideIcon = Icons.Rounded.Slideshow,
            apkIcon = Icons.Rounded.Memory,
            archiveIcon = Icons.Rounded.Inventory2,
            codeIcon = Icons.Rounded.Terminal,
            textIcon = Icons.Rounded.Subject,
            otherIcon = Icons.Rounded.InsertDriveFile,
            folderColor = if (isDark) MintDarkPrimary else MintLightPrimary,
            sharedDriveColor = if (isDark) MintDarkSecondary else MintLightSecondary,
            sharedWithMeColor = if (isDark) MintDarkTertiary else MintLightTertiary,
            videoColor = if (isDark) Color(0xFFF9A8D4) else Color(0xFFBE185D),
            audioColor = if (isDark) Color(0xFFFDE68A) else Color(0xFFB45309),
            imageColor = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7),
            pdfColor = if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626),
            docColor = if (isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8),
            sheetColor = if (isDark) MintDarkPrimary else MintLightPrimary,
            slideColor = if (isDark) Color(0xFFFDBA74) else Color(0xFFEA580C),
            apkColor = if (isDark) MintDarkSecondary else MintLightSecondary,
            archiveColor = if (isDark) Color(0xFFC4B5FD) else Color(0xFF7C3AED),
            codeColor = if (isDark) MintDarkTertiary else MintLightTertiary,
            textColor = if (isDark) Color(0xFF94B5A9) else Color(0xFF426157),
            otherColor = if (isDark) Color(0xFF7C9E92) else Color(0xFF5A7A6F),
            cardCornerRadius = 18.dp,
            cardBorderWidth = 1.2.dp,
            activeBorderWidth = 2.dp,
            cardBorderColor = lerp(calmOutline, if (isDark) MintDarkPrimary else MintLightPrimary, 0.36f),
            iconContainerShape = RoundedCornerShape(16.dp),
            iconContainerBorderWidth = 1.4.dp,
            iconContainerFillAlpha = if (isDark) 0.17f else 0.13f,
            unselectedCardColor = baseCard,
            selectedCardColor = opaqueSelected,
            lastOpenedCardColor = opaqueLastOpened,
            activeAccountCardColor = opaqueActiveAccount,
            selectionBarColor = opaqueSelectionBar,
            heroGradientStart = heroStart,
            heroGradientEnd = heroEnd,
            badgeCornerRadius = 10.dp
        )

        AppThemeMode.COPPER_SIENNA -> StudioDesignSpec(
            themeMode = mode,
            isDark = isDark,
            isAmoled = isAmoled,
            iconPackLabel = "Bronze Duo",
            containerShapeLabel = "Arch Box",
            folderIcon = Icons.TwoTone.FolderOpen,
            sharedFolderIcon = Icons.TwoTone.FolderShared,
            sharedDriveIcon = Icons.TwoTone.Storage,
            videoIcon = Icons.TwoTone.Movie,
            audioIcon = Icons.TwoTone.Headphones,
            imageIcon = Icons.TwoTone.Collections,
            pdfIcon = Icons.TwoTone.PictureAsPdf,
            docIcon = Icons.TwoTone.Article,
            sheetIcon = Icons.TwoTone.TableChart,
            slideIcon = Icons.TwoTone.Slideshow,
            apkIcon = Icons.TwoTone.DeveloperBoard,
            archiveIcon = Icons.TwoTone.Archive,
            codeIcon = Icons.TwoTone.Code,
            textIcon = Icons.TwoTone.Description,
            otherIcon = Icons.TwoTone.InsertDriveFile,
            folderColor = if (isDark) CopperDarkPrimary else CopperLightPrimary,
            sharedDriveColor = if (isDark) CopperDarkSecondary else CopperLightSecondary,
            sharedWithMeColor = if (isDark) CopperDarkTertiary else CopperLightTertiary,
            videoColor = if (isDark) Color(0xFFFB7185) else Color(0xFFBE123C),
            audioColor = if (isDark) CopperDarkSecondary else CopperLightSecondary,
            imageColor = if (isDark) Color(0xFF67E8F9) else Color(0xFF0E7490),
            pdfColor = if (isDark) Color(0xFFF87171) else Color(0xFFB91C1C),
            docColor = if (isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8),
            sheetColor = if (isDark) Color(0xFF6EE7B7) else Color(0xFF15803D),
            slideColor = if (isDark) CopperDarkPrimary else CopperLightPrimary,
            apkColor = if (isDark) Color(0xFFBEF264) else Color(0xFF4D7C0F),
            archiveColor = if (isDark) Color(0xFFD8B4FE) else Color(0xFF6D28D9),
            codeColor = if (isDark) Color(0xFF5EEAD4) else Color(0xFF0F766E),
            textColor = if (isDark) Color(0xFFBEA48F) else Color(0xFF665141),
            otherColor = if (isDark) Color(0xFFA68B77) else Color(0xFF7D6756),
            cardCornerRadius = 12.dp,
            cardBorderWidth = 1.6.dp,
            activeBorderWidth = 2.2.dp,
            cardBorderColor = lerp(calmOutline, if (isDark) CopperDarkSecondary else CopperLightSecondary, 0.45f),
            iconContainerShape = RoundedCornerShape(10.dp),
            iconContainerBorderWidth = 1.6.dp,
            iconContainerFillAlpha = if (isDark) 0.17f else 0.13f,
            unselectedCardColor = baseCard,
            selectedCardColor = opaqueSelected,
            lastOpenedCardColor = opaqueLastOpened,
            activeAccountCardColor = opaqueActiveAccount,
            selectionBarColor = opaqueSelectionBar,
            heroGradientStart = heroStart,
            heroGradientEnd = heroEnd,
            badgeCornerRadius = 5.dp
        )

        AppThemeMode.NEON_BERRY -> StudioDesignSpec(
            themeMode = mode,
            isDark = isDark,
            isAmoled = isAmoled,
            iconPackLabel = "Vivid Neon",
            containerShapeLabel = "Glow Tile",
            folderIcon = Icons.Filled.FolderCopy,
            sharedFolderIcon = Icons.Filled.FolderShared,
            sharedDriveIcon = Icons.Filled.CloudDone,
            videoIcon = Icons.Filled.Theaters,
            audioIcon = Icons.Filled.GraphicEq,
            imageIcon = Icons.Filled.PhotoLibrary,
            pdfIcon = Icons.Filled.PictureAsPdf,
            docIcon = Icons.Filled.Feed,
            sheetIcon = Icons.Filled.PivotTableChart,
            slideIcon = Icons.Filled.VideoLabel,
            apkIcon = Icons.Filled.Adb,
            archiveIcon = Icons.Filled.Archive,
            codeIcon = Icons.Filled.DataObject,
            textIcon = Icons.Filled.ShortText,
            otherIcon = Icons.Filled.FilePresent,
            folderColor = if (isDark) BerryDarkPrimary else BerryLightPrimary,
            sharedDriveColor = if (isDark) BerryDarkSecondary else BerryLightSecondary,
            sharedWithMeColor = if (isDark) BerryDarkTertiary else BerryLightTertiary,
            videoColor = if (isDark) BerryDarkPrimary else BerryLightPrimary,
            audioColor = if (isDark) Color(0xFFFCD34D) else Color(0xFFD97706),
            imageColor = if (isDark) Color(0xFF67E8F9) else Color(0xFF0284C7),
            pdfColor = if (isDark) Color(0xFFFB7185) else Color(0xFFE11D48),
            docColor = if (isDark) Color(0xFFA5B4FC) else Color(0xFF4338CA),
            sheetColor = if (isDark) Color(0xFF6EE7B7) else Color(0xFF059669),
            slideColor = if (isDark) Color(0xFFFDBA74) else Color(0xFFEA580C),
            apkColor = if (isDark) Color(0xFFA3E635) else Color(0xFF4D7C0F),
            archiveColor = if (isDark) BerryDarkSecondary else BerryLightSecondary,
            codeColor = if (isDark) Color(0xFF5EEAD4) else Color(0xFF0D9488),
            textColor = if (isDark) Color(0xFFC09DB3) else Color(0xFF68475B),
            otherColor = if (isDark) Color(0xFFA8869B) else Color(0xFF7D5C70),
            cardCornerRadius = 16.dp,
            cardBorderWidth = 1.5.dp,
            activeBorderWidth = 2.2.dp,
            cardBorderColor = (if (isDark) BerryDarkPrimary else BerryLightPrimary).copy(alpha = if (isDark) 0.52f else 0.36f),
            iconContainerShape = RoundedCornerShape(13.dp),
            iconContainerBorderWidth = 1.5.dp,
            iconContainerFillAlpha = if (isDark) 0.19f else 0.14f,
            unselectedCardColor = baseCard,
            selectedCardColor = opaqueSelected,
            lastOpenedCardColor = opaqueLastOpened,
            activeAccountCardColor = opaqueActiveAccount,
            selectionBarColor = opaqueSelectionBar,
            heroGradientStart = heroStart,
            heroGradientEnd = heroEnd,
            badgeCornerRadius = 8.dp
        )

        AppThemeMode.DESERT_CORAL -> StudioDesignSpec(
            themeMode = mode,
            isDark = isDark,
            isAmoled = isAmoled,
            iconPackLabel = "Modern",
            containerShapeLabel = "Soft Pebble",
            folderIcon = Icons.Filled.SnippetFolder,
            sharedFolderIcon = Icons.Filled.FolderShared,
            sharedDriveIcon = Icons.Filled.Dns,
            videoIcon = Icons.Filled.SmartDisplay,
            audioIcon = Icons.Filled.LibraryMusic,
            imageIcon = Icons.Filled.Wallpaper,
            pdfIcon = Icons.Filled.PictureAsPdf,
            docIcon = Icons.Filled.Assignment,
            sheetIcon = Icons.Filled.Dataset,
            slideIcon = Icons.Filled.PresentToAll,
            apkIcon = Icons.Filled.DeveloperMode,
            archiveIcon = Icons.Filled.AllInbox,
            codeIcon = Icons.Filled.IntegrationInstructions,
            textIcon = Icons.Filled.ReceiptLong,
            otherIcon = Icons.Filled.Drafts,
            folderColor = if (isDark) CoralDarkPrimary else CoralLightPrimary,
            sharedDriveColor = if (isDark) CoralDarkSecondary else CoralLightSecondary,
            sharedWithMeColor = if (isDark) CoralDarkTertiary else CoralLightTertiary,
            videoColor = if (isDark) Color(0xFFFB7185) else Color(0xFFE11D48),
            audioColor = if (isDark) Color(0xFFFCD34D) else Color(0xFFD97706),
            imageColor = if (isDark) CoralDarkSecondary else CoralLightSecondary,
            pdfColor = if (isDark) CoralDarkPrimary else CoralLightPrimary,
            docColor = if (isDark) Color(0xFF93C5FD) else Color(0xFF2563EB),
            sheetColor = if (isDark) Color(0xFF6EE7B7) else Color(0xFF059669),
            slideColor = if (isDark) CoralDarkTertiary else CoralLightTertiary,
            apkColor = if (isDark) Color(0xFFBEF264) else Color(0xFF4D7C0F),
            archiveColor = if (isDark) Color(0xFFC4B5FD) else Color(0xFF7C3AED),
            codeColor = if (isDark) CoralDarkSecondary else CoralLightSecondary,
            textColor = if (isDark) Color(0xFFC0A29A) else Color(0xFF6A4E48),
            otherColor = if (isDark) Color(0xFFA88B83) else Color(0xFF826660),
            cardCornerRadius = 20.dp,
            cardBorderWidth = 0.8.dp,
            activeBorderWidth = 1.8.dp,
            cardBorderColor = calmOutline.copy(alpha = 0.72f),
            iconContainerShape = RoundedCornerShape(19.dp),
            iconContainerBorderWidth = 0.9.dp,
            iconContainerFillAlpha = if (isDark) 0.16f else 0.12f,
            unselectedCardColor = baseCard,
            selectedCardColor = opaqueSelected,
            lastOpenedCardColor = opaqueLastOpened,
            activeAccountCardColor = opaqueActiveAccount,
            selectionBarColor = opaqueSelectionBar,
            heroGradientStart = heroStart,
            heroGradientEnd = heroEnd,
            badgeCornerRadius = 11.dp
        )

        AppThemeMode.SYSTEM -> StudioDesignSpec(
            themeMode = mode,
            isDark = isDark,
            isAmoled = isAmoled,
            iconPackLabel = "Classic",
            containerShapeLabel = "Rounded",
            folderIcon = Icons.Filled.Folder,
            sharedFolderIcon = Icons.Filled.FolderShared,
            sharedDriveIcon = Icons.Filled.Dns,
            videoIcon = Icons.Filled.Movie,
            audioIcon = Icons.Filled.Audiotrack,
            imageIcon = Icons.Filled.Image,
            pdfIcon = Icons.Filled.PictureAsPdf,
            docIcon = Icons.Filled.Description,
            sheetIcon = Icons.Filled.TableChart,
            slideIcon = Icons.Filled.Slideshow,
            apkIcon = Icons.Filled.Android,
            archiveIcon = Icons.Filled.FolderZip,
            codeIcon = Icons.Filled.Code,
            textIcon = Icons.Filled.Article,
            otherIcon = Icons.Filled.InsertDriveFile,
            folderColor = colorScheme.primary,
            sharedDriveColor = colorScheme.secondary,
            sharedWithMeColor = colorScheme.tertiary,
            videoColor = if (isDark) Color(0xFFEF828E) else Color(0xFFE53935),
            audioColor = if (isDark) Color(0xFFF2B165) else Color(0xFFFB8C00),
            imageColor = if (isDark) Color(0xFF6CD3E3) else Color(0xFF00ACC1),
            pdfColor = if (isDark) Color(0xFFEF7E7E) else Color(0xFFD32F2F),
            docColor = if (isDark) Color(0xFF7CB2EE) else Color(0xFF1E88E5),
            sheetColor = if (isDark) Color(0xFF75D09B) else Color(0xFF2E7D32),
            slideColor = if (isDark) Color(0xFFF29D6B) else Color(0xFFF4511E),
            apkColor = if (isDark) Color(0xFFA7D977) else Color(0xFF689F38),
            archiveColor = if (isDark) Color(0xFFC096EC) else Color(0xFF7B1FA2),
            codeColor = if (isDark) Color(0xFF5AD4C9) else Color(0xFF00897B),
            textColor = if (isDark) Color(0xFF9EA8B5) else Color(0xFF546E7A),
            otherColor = if (isDark) Color(0xFF8A94A3) else Color(0xFF78909C),
            cardCornerRadius = 14.dp,
            cardBorderWidth = 0.9.dp,
            activeBorderWidth = 1.8.dp,
            cardBorderColor = calmOutline,
            iconContainerShape = RoundedCornerShape(12.dp),
            iconContainerBorderWidth = 0.8.dp,
            iconContainerFillAlpha = if (isDark) 0.16f else 0.13f,
            unselectedCardColor = baseCard,
            selectedCardColor = opaqueSelected,
            lastOpenedCardColor = opaqueLastOpened,
            activeAccountCardColor = opaqueActiveAccount,
            selectionBarColor = opaqueSelectionBar,
            heroGradientStart = heroStart,
            heroGradientEnd = heroEnd,
            badgeCornerRadius = 6.dp
        )
    }
}

@Immutable
data class ThemePreviewSpec(
    val mode: AppThemeMode,
    val title: String,
    val subtitle: String,
    val badgeLabel: String,
    val colorScheme: ColorScheme,
    val designSpec: StudioDesignSpec
)

fun resolveColorSchemeForMode(
    mode: AppThemeMode,
    isSystemDark: Boolean,
    context: android.content.Context,
    appearanceMode: ThemeAppearanceMode = ThemeManager.appearanceMode.value,
    isAmoledBlack: Boolean = ThemeManager.isAmoledBlack.value
): ColorScheme {
    val isDark = mode.isDarkMode(isSystemDark, appearanceMode)
    val useAmoled = isDark && isAmoledBlack

    return when (mode) {
        AppThemeMode.COBALT_MERIDIAN -> if (isDark) {
            neutralDarkColorScheme(
                primary = CobaltDarkPrimary,
                onPrimary = CobaltDarkOnPrimary,
                primaryContainer = CobaltDarkPrimaryContainer,
                onPrimaryContainer = CobaltDarkOnPrimaryContainer,
                secondary = CobaltDarkSecondary,
                tertiary = CobaltDarkTertiary,
                isAmoled = useAmoled
            )
        } else {
            CobaltLightColorScheme
        }

        AppThemeMode.TERRACOTTA_CLAY -> if (isDark) {
            neutralDarkColorScheme(
                primary = TerracottaDarkPrimary,
                onPrimary = TerracottaDarkOnPrimary,
                primaryContainer = TerracottaDarkPrimaryContainer,
                onPrimaryContainer = TerracottaDarkOnPrimaryContainer,
                secondary = TerracottaDarkSecondary,
                tertiary = TerracottaDarkTertiary,
                isAmoled = useAmoled
            )
        } else {
            TerracottaLightColorScheme
        }

        AppThemeMode.SAFFRON_OCHRE -> if (isDark) {
            neutralDarkColorScheme(
                primary = SaffronDarkPrimary,
                onPrimary = SaffronDarkOnPrimary,
                primaryContainer = SaffronDarkPrimaryContainer,
                onPrimaryContainer = SaffronDarkOnPrimaryContainer,
                secondary = SaffronDarkSecondary,
                tertiary = SaffronDarkTertiary,
                isAmoled = useAmoled
            )
        } else {
            SaffronLightColorScheme
        }

        AppThemeMode.VIRIDIAN_MOSS -> if (isDark) {
            neutralDarkColorScheme(
                primary = ViridianDarkPrimary,
                onPrimary = ViridianDarkOnPrimary,
                primaryContainer = ViridianDarkPrimaryContainer,
                onPrimaryContainer = ViridianDarkOnPrimaryContainer,
                secondary = ViridianDarkSecondary,
                tertiary = ViridianDarkTertiary,
                isAmoled = useAmoled
            )
        } else {
            ViridianLightColorScheme
        }

        AppThemeMode.AMETHYST_DUSK -> if (isDark) {
            neutralDarkColorScheme(
                primary = AmethystDarkPrimary,
                onPrimary = AmethystDarkOnPrimary,
                primaryContainer = AmethystDarkPrimaryContainer,
                onPrimaryContainer = AmethystDarkOnPrimaryContainer,
                secondary = AmethystDarkSecondary,
                tertiary = AmethystDarkTertiary,
                isAmoled = useAmoled
            )
        } else {
            AmethystLightColorScheme
        }

        AppThemeMode.TITANIUM_SLATE -> if (isDark) {
            neutralDarkColorScheme(
                primary = TitaniumDarkPrimary,
                onPrimary = TitaniumDarkOnPrimary,
                primaryContainer = TitaniumDarkPrimaryContainer,
                onPrimaryContainer = TitaniumDarkOnPrimaryContainer,
                secondary = TitaniumDarkSecondary,
                tertiary = TitaniumDarkTertiary,
                isAmoled = useAmoled
            )
        } else {
            TitaniumLightColorScheme
        }

        AppThemeMode.CRIMSON_VERMILION -> if (isDark) {
            neutralDarkColorScheme(
                primary = CrimsonDarkPrimary,
                onPrimary = CrimsonDarkOnPrimary,
                primaryContainer = CrimsonDarkPrimaryContainer,
                onPrimaryContainer = CrimsonDarkOnPrimaryContainer,
                secondary = CrimsonDarkSecondary,
                tertiary = CrimsonDarkTertiary,
                isAmoled = useAmoled
            )
        } else {
            CrimsonLightColorScheme
        }

        AppThemeMode.CERULEAN_LAGOON -> if (isDark) {
            neutralDarkColorScheme(
                primary = CeruleanDarkPrimary,
                onPrimary = CeruleanDarkOnPrimary,
                primaryContainer = CeruleanDarkPrimaryContainer,
                onPrimaryContainer = CeruleanDarkOnPrimaryContainer,
                secondary = CeruleanDarkSecondary,
                tertiary = CeruleanDarkTertiary,
                isAmoled = useAmoled
            )
        } else {
            CeruleanLightColorScheme
        }

        AppThemeMode.MINT_CELADON -> if (isDark) {
            neutralDarkColorScheme(
                primary = MintDarkPrimary,
                onPrimary = MintDarkOnPrimary,
                primaryContainer = MintDarkPrimaryContainer,
                onPrimaryContainer = MintDarkOnPrimaryContainer,
                secondary = MintDarkSecondary,
                tertiary = MintDarkTertiary,
                isAmoled = useAmoled
            )
        } else {
            MintLightColorScheme
        }

        AppThemeMode.COPPER_SIENNA -> if (isDark) {
            neutralDarkColorScheme(
                primary = CopperDarkPrimary,
                onPrimary = CopperDarkOnPrimary,
                primaryContainer = CopperDarkPrimaryContainer,
                onPrimaryContainer = CopperDarkOnPrimaryContainer,
                secondary = CopperDarkSecondary,
                tertiary = CopperDarkTertiary,
                isAmoled = useAmoled
            )
        } else {
            CopperLightColorScheme
        }

        AppThemeMode.NEON_BERRY -> if (isDark) {
            neutralDarkColorScheme(
                primary = BerryDarkPrimary,
                onPrimary = BerryDarkOnPrimary,
                primaryContainer = BerryDarkPrimaryContainer,
                onPrimaryContainer = BerryDarkOnPrimaryContainer,
                secondary = BerryDarkSecondary,
                tertiary = BerryDarkTertiary,
                isAmoled = useAmoled
            )
        } else {
            BerryLightColorScheme
        }

        AppThemeMode.DESERT_CORAL -> if (isDark) {
            neutralDarkColorScheme(
                primary = CoralDarkPrimary,
                onPrimary = CoralDarkOnPrimary,
                primaryContainer = CoralDarkPrimaryContainer,
                onPrimaryContainer = CoralDarkOnPrimaryContainer,
                secondary = CoralDarkSecondary,
                tertiary = CoralDarkTertiary,
                isAmoled = useAmoled
            )
        } else {
            CoralLightColorScheme
        }

        AppThemeMode.SYSTEM -> {
            if (isDark) {
                if (useAmoled) {
                    val dyn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        dynamicDarkColorScheme(context)
                    } else {
                        neutralDarkColorScheme(
                            primary = DriveBlueDark,
                            onPrimary = Color.Black,
                            primaryContainer = Color(0xFF1A2D4D),
                            onPrimaryContainer = Color(0xFFD6E4FF),
                            secondary = DriveGreen,
                            tertiary = DriveYellow,
                            isAmoled = true
                        )
                    }
                    dyn.copy(
                        background = AmoledBackground,
                        surface = AmoledSurface,
                        surfaceContainerLow = AmoledSurfaceContainerLow,
                        surfaceContainer = AmoledSurfaceContainer,
                        surfaceContainerHigh = AmoledSurfaceContainerHigh,
                        surfaceVariant = AmoledSurfaceVariant,
                        onBackground = AmoledOnSurface,
                        onSurface = AmoledOnSurface,
                        onSurfaceVariant = AmoledOnSurfaceVariant,
                        outline = AmoledOutline,
                        outlineVariant = AmoledOutlineVariant
                    )
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    dynamicDarkColorScheme(context)
                } else {
                    neutralDarkColorScheme(
                        primary = DriveBlueDark,
                        onPrimary = SoftDarkBackground,
                        primaryContainer = Color(0xFF1E3459),
                        onPrimaryContainer = Color(0xFFD6E4FF),
                        secondary = DriveGreen,
                        tertiary = DriveYellow,
                        isAmoled = false
                    )
                }
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    dynamicLightColorScheme(context)
                } else {
                    LightColorScheme
                }
            }
        }
    }
}

fun previewThemeSpec(
    mode: AppThemeMode,
    isSystemDark: Boolean,
    context: android.content.Context,
    appearanceMode: ThemeAppearanceMode = ThemeManager.appearanceMode.value,
    isAmoledBlack: Boolean = ThemeManager.isAmoledBlack.value
): ThemePreviewSpec {
    val isDark = mode.isDarkMode(isSystemDark, appearanceMode)
    val useAmoled = isDark && isAmoledBlack
    val scheme = resolveColorSchemeForMode(mode, isSystemDark, context, appearanceMode, isAmoledBlack)
    val spec = buildStudioDesignSpec(
        mode = mode,
        isDark = isDark,
        isAmoled = useAmoled,
        colorScheme = scheme
    )
    val (title, subtitle, badge) = when (mode) {
        AppThemeMode.SYSTEM -> Triple("System Dynamic", "Wallpaper palette • Classic filled icons", "Auto")
        AppThemeMode.COBALT_MERIDIAN -> Triple("Cobalt Meridian", "Circle frames • Rounded M3 icon suite", "Circle")
        AppThemeMode.TERRACOTTA_CLAY -> Triple("Terracotta Clay", "Soft squircle • Outlined studio glyphs", "Squircle")
        AppThemeMode.SAFFRON_OCHRE -> Triple("Saffron Ochre", "Rounded square • Sharp geometric icons", "Sharp")
        AppThemeMode.VIRIDIAN_MOSS -> Triple("Viridian Moss", "Pill squircle • Two-tone layered icons", "TwoTone")
        AppThemeMode.AMETHYST_DUSK -> Triple("Amethyst Dusk", "Beveled square • Bold editorial icons", "Editorial")
        AppThemeMode.TITANIUM_SLATE -> Triple("Titanium Slate", "Chamfer square • Technical outline icons", "Minimal")
        AppThemeMode.CRIMSON_VERMILION -> Triple("Crimson Vermilion", "Bold 1.8dp frame • Sharp ruby icons", "Framed")
        AppThemeMode.CERULEAN_LAGOON -> Triple("Cerulean Lagoon", "Borderless pill • Airy ocean outlines", "Float")
        AppThemeMode.MINT_CELADON -> Triple("Mint Celadon", "Dual-tone jade outline • Organic icons", "Jade")
        AppThemeMode.COPPER_SIENNA -> Triple("Copper Sienna", "1.6dp bronze frame • Two-tone duo icons", "Bronze")
        AppThemeMode.NEON_BERRY -> Triple("Neon Berry", "Glow accent border • Vivid berry icons", "Glow")
        AppThemeMode.DESERT_CORAL -> Triple("Desert Coral", "0.8dp hairline • Soft pebble filled icons", "Hairline")
    }
    return ThemePreviewSpec(
        mode = mode,
        title = title,
        subtitle = subtitle,
        badgeLabel = badge,
        colorScheme = scheme,
        designSpec = spec
    )
}

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    ThemeManager.init(context)
    val currentThemeMode by ThemeManager.themeMode.collectAsState()
    val currentAppearance by ThemeManager.appearanceMode.collectAsState()
    val isAmoledBlack by ThemeManager.isAmoledBlack.collectAsState()
    val isSystemDark = isSystemInDarkTheme()

    val isDark = currentThemeMode.isDarkMode(isSystemDark, currentAppearance)
    val useAmoled = isDark && isAmoledBlack
    val colorScheme = resolveColorSchemeForMode(
        mode = currentThemeMode,
        isSystemDark = isSystemDark,
        context = context,
        appearanceMode = currentAppearance,
        isAmoledBlack = isAmoledBlack
    )

    val studioDesign = buildStudioDesignSpec(
        mode = currentThemeMode,
        isDark = isDark,
        isAmoled = useAmoled,
        colorScheme = colorScheme
    )

    CompositionLocalProvider(LocalStudioDesign provides studioDesign) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
