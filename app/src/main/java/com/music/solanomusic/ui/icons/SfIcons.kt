package com.music.solanomusic.ui.icons

import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.music.solanomusic.ui.icons.SolanoMusicIcons
import com.composables.sfsymbols.SfSymbols
import com.composables.sfsymbols.monochrome.SFApplewatch
import com.composables.sfsymbols.monochrome.SFArchivebox
import com.composables.sfsymbols.monochrome.SFArrowDownCircle
import com.composables.sfsymbols.monochrome.SFArrowDownDocument
import com.composables.sfsymbols.monochrome.SFArrowRightCircle
import com.composables.sfsymbols.monochrome.SFArrowTrianglehead2Clockwise
import com.composables.sfsymbols.monochrome.SFArrowUpArrowDown
import com.composables.sfsymbols.monochrome.SFArrowUpCircle
import com.composables.sfsymbols.monochrome.SFArrowUpDocument
import com.composables.sfsymbols.monochrome.SFArrowUpLeftAndArrowDownRight
import com.composables.sfsymbols.monochrome.SFArrowUturnBackward
import com.composables.sfsymbols.monochrome.SFCableConnector
import com.composables.sfsymbols.monochrome.SFCellularbars
import com.composables.sfsymbols.monochrome.SFCharacterBubble
import com.composables.sfsymbols.monochrome.SFChartBar
import com.composables.sfsymbols.monochrome.SFChartLineUptrendXyaxis
import com.composables.sfsymbols.monochrome.SFCheckmark
import com.composables.sfsymbols.monochrome.SFCheckmarkCircle
import com.composables.sfsymbols.monochrome.SFCheckmarkIcloud
import com.composables.sfsymbols.monochrome.SFChevronBackward
import com.composables.sfsymbols.monochrome.SFChevronRight
import com.composables.sfsymbols.monochrome.SFCircleLefthalfFilled
import com.composables.sfsymbols.monochrome.SFClock
import com.composables.sfsymbols.monochrome.SFClockArrowTriangleheadCounterclockwiseRotate90
import com.composables.sfsymbols.monochrome.SFDocumentOnDocument
import com.composables.sfsymbols.monochrome.SFDotRadiowavesLeftAndRight
import com.composables.sfsymbols.monochrome.SFDrop
import com.composables.sfsymbols.monochrome.SFDropHalffull
import com.composables.sfsymbols.monochrome.SFEllipsisCircle
import com.composables.sfsymbols.monochrome.SFExclamationmarkCircle
import com.composables.sfsymbols.monochrome.SFExclamationmarkTriangle
import com.composables.sfsymbols.monochrome.SFEyeSlash
import com.composables.sfsymbols.monochrome.SFFigureWalkMotion
import com.composables.sfsymbols.monochrome.SFFolder
import com.composables.sfsymbols.monochrome.SFGaugeWithDotsNeedle67percent
import com.composables.sfsymbols.monochrome.SFGearshape
import com.composables.sfsymbols.monochrome.SFGlobe
import com.composables.sfsymbols.monochrome.SFHandTap
import com.composables.sfsymbols.monochrome.SFHeadphones
import com.composables.sfsymbols.monochrome.SFHeart
import com.composables.sfsymbols.monochrome.SFHeartFill
import com.composables.sfsymbols.monochrome.SFHifispeaker
import com.composables.sfsymbols.monochrome.SFIcloud
import com.composables.sfsymbols.monochrome.SFIcloudAndArrowUp
import com.composables.sfsymbols.monochrome.SFIcloudSlash
import com.composables.sfsymbols.monochrome.SFIphone
import com.composables.sfsymbols.monochrome.SFInfoCircle
import com.composables.sfsymbols.monochrome.SFInternaldrive
import com.composables.sfsymbols.monochrome.SFKey
import com.composables.sfsymbols.monochrome.SFLadybug
import com.composables.sfsymbols.monochrome.SFLine3Horizontal
import com.composables.sfsymbols.monochrome.SFLine3HorizontalDecreaseCircle
import com.composables.sfsymbols.monochrome.SFLivephotoSlash
import com.composables.sfsymbols.monochrome.SFLock
import com.composables.sfsymbols.monochrome.SFMoonZzz
import com.composables.sfsymbols.monochrome.SFMusicMicrophone
import com.composables.sfsymbols.monochrome.SFMusicNote
import com.composables.sfsymbols.monochrome.SFMusicNoteHouse
import com.composables.sfsymbols.monochrome.SFMusicNoteList
import com.composables.sfsymbols.monochrome.SFMusicNoteSlash
import com.composables.sfsymbols.monochrome.SFPaintbrushPointed
import com.composables.sfsymbols.monochrome.SFPencil
import com.composables.sfsymbols.monochrome.SFPencilTip
import com.composables.sfsymbols.monochrome.SFPerson
import com.composables.sfsymbols.monochrome.SFPerson2
import com.composables.sfsymbols.monochrome.SFPerson2BadgeGearshape
import com.composables.sfsymbols.monochrome.SFPersonCropCircle
import com.composables.sfsymbols.monochrome.SFPersonCropCircleBadgePlus
import com.composables.sfsymbols.monochrome.SFPersonCropCircleFill
import com.composables.sfsymbols.monochrome.SFPin
import com.composables.sfsymbols.monochrome.SFPlay
import com.composables.sfsymbols.monochrome.SFPlayCircle
import com.composables.sfsymbols.monochrome.SFPlus
import com.composables.sfsymbols.monochrome.SFPuzzlepieceExtension
import com.composables.sfsymbols.monochrome.SFRecordCircle
import com.composables.sfsymbols.monochrome.SFRectanglePortraitAndArrowRight
import com.composables.sfsymbols.monochrome.SFRectangleSlash
import com.composables.sfsymbols.monochrome.SFServerRack
import com.composables.sfsymbols.monochrome.SFShuffle
import com.composables.sfsymbols.monochrome.SFSliderHorizontal3
import com.composables.sfsymbols.monochrome.SFSparkles
import com.composables.sfsymbols.monochrome.SFSpeakerSlash
import com.composables.sfsymbols.monochrome.SFSpeakerWave2
import com.composables.sfsymbols.monochrome.SFSquareAndArrowUp
import com.composables.sfsymbols.monochrome.SFSquareGrid2x2
import com.composables.sfsymbols.monochrome.SFSquareStack
import com.composables.sfsymbols.monochrome.SFStar
import com.composables.sfsymbols.monochrome.SFStarFill
import com.composables.sfsymbols.monochrome.SFStopwatch
import com.composables.sfsymbols.monochrome.SFSunMax
import com.composables.sfsymbols.monochrome.SFTag
import com.composables.sfsymbols.monochrome.SFTextAlignleft
import com.composables.sfsymbols.monochrome.SFTextBadgeMinus
import com.composables.sfsymbols.monochrome.SFTextBadgePlus
import com.composables.sfsymbols.monochrome.SFTextformat
import com.composables.sfsymbols.monochrome.SFTextLineFirstAndArrowtriangleForward
import com.composables.sfsymbols.monochrome.SFTextLineLastAndArrowtriangleForward
import com.composables.sfsymbols.monochrome.SFTrash
import com.composables.sfsymbols.monochrome.SFVideo
import com.composables.sfsymbols.monochrome.SFWaterWaves
import com.composables.sfsymbols.monochrome.SFWaveform
import com.composables.sfsymbols.monochrome.SFWifi
import com.composables.sfsymbols.monochrome.SFWrenchAndScrewdriver
import com.composables.sfsymbols.monochrome.SFXmark

/**
 * The SF Symbols the settings pages and the iOS-style menus draw, named for
 * what they stand for here rather than for the symbol, so a call site reads
 * `SfIcons.Download` and the choice of symbol lives in one place.
 *
 * The symbols come from Jetpack_SF_Symbols, the port Convx uses. Apple licenses
 * SF Symbols for apps on its own platforms; using them here was a deliberate
 * choice by the project owner.
 *
 * The port's ready-made vectors are Apple's Regular weight, drawn at 85% opacity,
 * which reads thin and grey beside Convx — that draws them at Bold through the
 * port's own renderer. Here each is rebuilt fully opaque and traced with a stroke
 * of its own colour, which thickens every line evenly to about Bold, and stays a
 * plain vector that drops into any `Icon`.
 */
object SfIcons {
    private var selectedPack by mutableStateOf("SF")
    private var selectedWeight by mutableStateOf("REGULAR")
    private var selectedFill by mutableStateOf("OUTLINE")
    private var selectedRounded by mutableStateOf(true)

    /** Called from the app root. Property reads below observe these snapshot states. */
    fun setLookStyle(pack: String, weight: String, fill: String, rounded: Boolean) {
        selectedPack = pack.uppercase()
        selectedWeight = weight.uppercase()
        selectedFill = fill.uppercase()
        selectedRounded = rounded
    }

    private fun themed(name: String, regular: ImageVector): ImageVector = when (selectedPack) {
        "PRISM" -> prismIcon(name)?.let(::bold) ?: bold(regular)
        "CLASSIC" -> classicIcon(name)?.let(::bold) ?: bold(regular)
        else -> bold(regular)
    }

    private fun prismIcon(name: String): ImageVector? = when (name) {
        "Apps" -> SolanoMusicIcons.TabExplore
        "LibraryMusic" -> SolanoMusicIcons.TabLibrary
        "Radio" -> SolanoMusicIcons.TabRadio
        "Play" -> SolanoMusicIcons.Play
        "Heart" -> if (selectedFill == "FILLED") SolanoMusicIcons.HeartFilled else SolanoMusicIcons.Heart
        "HeartFill" -> SolanoMusicIcons.HeartFilled
        "Star" -> SolanoMusicIcons.Star
        "StarFill" -> SolanoMusicIcons.StarFilled
        "MusicNote" -> SolanoMusicIcons.MusicNote
        else -> null
    }

    private fun classicIcon(name: String): ImageVector? = when (name) {
        "Apps" -> Icons.Rounded.Apps
        "AutoAwesome" -> Icons.Rounded.AutoAwesome
        "Check" -> Icons.Rounded.Check
        "Close" -> Icons.Rounded.Close
        "Download" -> Icons.Rounded.Download
        "History" -> Icons.Rounded.History
        "LibraryMusic" -> Icons.Rounded.LibraryMusic
        "MusicNote" -> Icons.Rounded.MusicNote
        "Play" -> Icons.Rounded.PlayArrow
        "PlayCircle" -> Icons.Rounded.PlayCircle
        "Radio" -> Icons.Rounded.Radio
        "Settings" -> Icons.Rounded.Settings
        "Tune" -> Icons.Rounded.Tune
        "Heart" -> if (selectedFill == "OUTLINE" || !selectedRounded) Icons.Outlined.FavoriteBorder else Icons.Rounded.Favorite
        "HeartFill" -> Icons.Rounded.Favorite
        "Star" -> if (selectedFill == "OUTLINE" || !selectedRounded) Icons.Outlined.StarBorder else Icons.Rounded.Star
        "StarFill" -> Icons.Rounded.Star
        else -> null
    }

    // ---- Settings ----
    val AccountPlaceholder: ImageVector get() = themed("AccountPlaceholder", SfSymbols.Monochrome.SFPersonCropCircleFill)
    val Add: ImageVector get() = themed("Add", SfSymbols.Monochrome.SFPlus)
    val Animation: ImageVector get() = themed("Animation", SfSymbols.Monochrome.SFFigureWalkMotion)
    val Appearance: ImageVector get() = themed("Appearance", SfSymbols.Monochrome.SFPaintbrushPointed)
    val Apps: ImageVector get() = themed("Apps", SfSymbols.Monochrome.SFSquareGrid2x2)
    val ArrowBack: ImageVector get() = themed("ArrowBack", SfSymbols.Monochrome.SFChevronBackward)
    val AutoAwesome: ImageVector get() = themed("AutoAwesome", SfSymbols.Monochrome.SFSparkles)
    val BarChart: ImageVector get() = themed("BarChart", SfSymbols.Monochrome.SFChartBar)
    val Bluetooth: ImageVector get() = themed("Bluetooth", SfSymbols.Monochrome.SFHeadphones)
    val BlurOff: ImageVector get() = themed("BlurOff", SfSymbols.Monochrome.SFDrop)
    val BlurOn: ImageVector get() = themed("BlurOn", SfSymbols.Monochrome.SFDropHalffull)
    val Brightness: ImageVector get() = themed("Brightness", SfSymbols.Monochrome.SFSunMax)
    val Cached: ImageVector get() = themed("Cached", SfSymbols.Monochrome.SFArrowTrianglehead2Clockwise)
    val Check: ImageVector get() = themed("Check", SfSymbols.Monochrome.SFCheckmark)
    val ChevronRight: ImageVector get() = themed("ChevronRight", SfSymbols.Monochrome.SFChevronRight)
    val Clock: ImageVector get() = themed("Clock", SfSymbols.Monochrome.SFClock)
    val Cloud: ImageVector get() = themed("Cloud", SfSymbols.Monochrome.SFIcloud)
    val CloudUpload: ImageVector get() = themed("CloudUpload", SfSymbols.Monochrome.SFIcloudAndArrowUp)
    val Phone: ImageVector get() = themed("Phone", SfSymbols.Monochrome.SFIphone)
    val CloudDone: ImageVector get() = themed("CloudDone", SfSymbols.Monochrome.SFCheckmarkIcloud)
    val CloudOff: ImageVector get() = themed("CloudOff", SfSymbols.Monochrome.SFIcloudSlash)
    val ContentCopy: ImageVector get() = themed("ContentCopy", SfSymbols.Monochrome.SFDocumentOnDocument)
    val DeleteSweep: ImageVector get() = themed("DeleteSweep", SfSymbols.Monochrome.SFTrash)
    val Dns: ImageVector get() = themed("Dns", SfSymbols.Monochrome.SFServerRack)
    val Download: ImageVector get() = themed("Download", SfSymbols.Monochrome.SFArrowDownCircle)
    val DragHandle: ImageVector get() = themed("DragHandle", SfSymbols.Monochrome.SFLine3Horizontal)
    val Draw: ImageVector get() = themed("Draw", SfSymbols.Monochrome.SFPencilTip)
    val ErrorOutline: ImageVector get() = themed("ErrorOutline", SfSymbols.Monochrome.SFExclamationmarkCircle)
    val Extension: ImageVector get() = themed("Extension", SfSymbols.Monochrome.SFPuzzlepieceExtension)
    val FileDownload: ImageVector get() = themed("FileDownload", SfSymbols.Monochrome.SFArrowDownDocument)
    val FileDownloadOff: ImageVector get() = themed("FileDownloadOff", SfSymbols.Monochrome.SFIcloudSlash)
    val FileUpload: ImageVector get() = themed("FileUpload", SfSymbols.Monochrome.SFArrowUpDocument)
    val FilterAlt: ImageVector get() = themed("FilterAlt", SfSymbols.Monochrome.SFLine3HorizontalDecreaseCircle)
    val Folder: ImageVector get() = themed("Folder", SfSymbols.Monochrome.SFFolder)
    val Font: ImageVector get() = themed("Font", SfSymbols.Monochrome.SFTextformat)
    val FrameRate: ImageVector get() = themed("FrameRate", SfSymbols.Monochrome.SFStopwatch)
    val Fullscreen: ImageVector get() = themed("Fullscreen", SfSymbols.Monochrome.SFArrowUpLeftAndArrowDownRight)
    val Gradient: ImageVector get() = themed("Gradient", SfSymbols.Monochrome.SFCircleLefthalfFilled)
    val GraphicEq: ImageVector get() = themed("GraphicEq", SfSymbols.Monochrome.SFWaveform)
    val Groups: ImageVector get() = themed("Groups", SfSymbols.Monochrome.SFPerson2)
    val History: ImageVector get() = themed("History", SfSymbols.Monochrome.SFClockArrowTriangleheadCounterclockwiseRotate90)
    val Key: ImageVector get() = themed("Key", SfSymbols.Monochrome.SFKey)
    val Label: ImageVector get() = themed("Label", SfSymbols.Monochrome.SFTag)
    val Language: ImageVector get() = themed("Language", SfSymbols.Monochrome.SFGlobe)
    val LibraryMusic: ImageVector get() = themed("LibraryMusic", SfSymbols.Monochrome.SFMusicNoteHouse)
    val LocalOffer: ImageVector get() = themed("LocalOffer", SfSymbols.Monochrome.SFTag)
    val Lock: ImageVector get() = themed("Lock", SfSymbols.Monochrome.SFLock)
    val Login: ImageVector get() = themed("Login", SfSymbols.Monochrome.SFArrowRightCircle)
    val Logout: ImageVector get() = themed("Logout", SfSymbols.Monochrome.SFRectanglePortraitAndArrowRight)
    val Miscellaneous: ImageVector get() = themed("Miscellaneous", SfSymbols.Monochrome.SFEllipsisCircle)
    val MotionPhotosOff: ImageVector get() = themed("MotionPhotosOff", SfSymbols.Monochrome.SFLivephotoSlash)
    val MusicNote: ImageVector get() = themed("MusicNote", SfSymbols.Monochrome.SFMusicNote)
    val MusicOff: ImageVector get() = themed("MusicOff", SfSymbols.Monochrome.SFMusicNoteSlash)
    val Notes: ImageVector get() = themed("Notes", SfSymbols.Monochrome.SFTextAlignleft)
    val Performance: ImageVector get() = themed("Performance", SfSymbols.Monochrome.SFGaugeWithDotsNeedle67percent)
    val Person: ImageVector get() = themed("Person", SfSymbols.Monochrome.SFPerson)
    val PlayCircle: ImageVector get() = themed("PlayCircle", SfSymbols.Monochrome.SFPlayCircle)
    val PlaylistPlay: ImageVector get() = themed("PlaylistPlay", SfSymbols.Monochrome.SFMusicNoteList)
    val RadioButtonChecked: ImageVector get() = themed("RadioButtonChecked", SfSymbols.Monochrome.SFRecordCircle)
    val Settings: ImageVector get() = themed("Settings", SfSymbols.Monochrome.SFGearshape)
    val Share: ImageVector get() = themed("Share", SfSymbols.Monochrome.SFSquareAndArrowUp)
    val ShowChart: ImageVector get() = themed("ShowChart", SfSymbols.Monochrome.SFChartLineUptrendXyaxis)
    val SignalCellularAlt: ImageVector get() = themed("SignalCellularAlt", SfSymbols.Monochrome.SFCellularbars)
    val SmartButton: ImageVector get() = themed("SmartButton", SfSymbols.Monochrome.SFHandTap)
    val Storage: ImageVector get() = themed("Storage", SfSymbols.Monochrome.SFInternaldrive)
    val SurroundSound: ImageVector get() = themed("SurroundSound", SfSymbols.Monochrome.SFHifispeaker)
    val SwitchAccount: ImageVector get() = themed("SwitchAccount", SfSymbols.Monochrome.SFPersonCropCircle)
    val Translate: ImageVector get() = themed("Translate", SfSymbols.Monochrome.SFCharacterBubble)
    val Tune: ImageVector get() = themed("Tune", SfSymbols.Monochrome.SFSliderHorizontal3)
    val Usb: ImageVector get() = themed("Usb", SfSymbols.Monochrome.SFCableConnector)
    val VisibilityOff: ImageVector get() = themed("VisibilityOff", SfSymbols.Monochrome.SFEyeSlash)
    val VolumeOff: ImageVector get() = themed("VolumeOff", SfSymbols.Monochrome.SFSpeakerSlash)
    val VolumeUp: ImageVector get() = themed("VolumeUp", SfSymbols.Monochrome.SFSpeakerWave2)
    val Warning: ImageVector get() = themed("Warning", SfSymbols.Monochrome.SFExclamationmarkTriangle)
    val Watch: ImageVector get() = themed("Watch", SfSymbols.Monochrome.SFApplewatch)
    val Waves: ImageVector get() = themed("Waves", SfSymbols.Monochrome.SFWaterWaves)
    val WebAssetOff: ImageVector get() = themed("WebAssetOff", SfSymbols.Monochrome.SFRectangleSlash)
    val Wifi: ImageVector get() = themed("Wifi", SfSymbols.Monochrome.SFWifi)
    val YourData: ImageVector get() = themed("YourData", SfSymbols.Monochrome.SFArchivebox)

    // ---- Menus ----
    val AddToPlaylist: ImageVector get() = themed("AddToPlaylist", SfSymbols.Monochrome.SFTextBadgePlus)
    val Album: ImageVector get() = themed("Album", SfSymbols.Monochrome.SFSquareStack)
    val Artist: ImageVector get() = themed("Artist", SfSymbols.Monochrome.SFMusicMicrophone)
    val Bug: ImageVector get() = themed("Bug", SfSymbols.Monochrome.SFLadybug)
    val Close: ImageVector get() = themed("Close", SfSymbols.Monochrome.SFXmark)
    val Downloaded: ImageVector get() = themed("Downloaded", SfSymbols.Monochrome.SFCheckmarkCircle)
    val Heart: ImageVector get() = themed("Heart", SfSymbols.Monochrome.SFHeart)
    val HeartFill: ImageVector get() = themed("HeartFill", SfSymbols.Monochrome.SFHeartFill)
    val Info: ImageVector get() = themed("Info", SfSymbols.Monochrome.SFInfoCircle)
    val Open: ImageVector get() = themed("Open", SfSymbols.Monochrome.SFChevronRight)
    val Pencil: ImageVector get() = themed("Pencil", SfSymbols.Monochrome.SFPencil)
    val Pin: ImageVector get() = themed("Pin", SfSymbols.Monochrome.SFPin)
    val Play: ImageVector get() = themed("Play", SfSymbols.Monochrome.SFPlay)
    val PlayLast: ImageVector get() = themed("PlayLast", SfSymbols.Monochrome.SFTextLineLastAndArrowtriangleForward)
    val PlayNext: ImageVector get() = themed("PlayNext", SfSymbols.Monochrome.SFTextLineFirstAndArrowtriangleForward)
    val Radio: ImageVector get() = themed("Radio", SfSymbols.Monochrome.SFDotRadiowavesLeftAndRight)
    val RemoveFromPlaylist: ImageVector get() = themed("RemoveFromPlaylist", SfSymbols.Monochrome.SFTextBadgeMinus)
    val Reorder: ImageVector get() = themed("Reorder", SfSymbols.Monochrome.SFArrowUpArrowDown)
    val Revert: ImageVector get() = themed("Revert", SfSymbols.Monochrome.SFArrowUturnBackward)
    val Shuffle: ImageVector get() = themed("Shuffle", SfSymbols.Monochrome.SFShuffle)
    val SleepTimer: ImageVector get() = themed("SleepTimer", SfSymbols.Monochrome.SFMoonZzz)
    val Sliders: ImageVector get() = themed("Sliders", SfSymbols.Monochrome.SFSliderHorizontal3)
    val Star: ImageVector get() = themed("Star", SfSymbols.Monochrome.SFStar)
    val StarFill: ImageVector get() = themed("StarFill", SfSymbols.Monochrome.SFStarFill)
    val Trash: ImageVector get() = themed("Trash", SfSymbols.Monochrome.SFTrash)
    val Upgrade: ImageVector get() = themed("Upgrade", SfSymbols.Monochrome.SFSparkles)
    val Upload: ImageVector get() = themed("Upload", SfSymbols.Monochrome.SFArrowUpCircle)
    val Video: ImageVector get() = themed("Video", SfSymbols.Monochrome.SFVideo)

    /** Added to every line, in the symbols' own units: Regular's ~1.7 to Bold's ~2.6. */
    internal const val BOLD_STROKE = 0.9f

    /**
     * The port cuts every symbol to its own bounds, so drawn as it comes each one
     * is stretched to fill whatever box it is given: a square gear fills it, a wide
     * two-person glyph shrinks to fit its width, and a row of them reads as a jumble
     * of sizes. Apple sets them all at one point size instead. So does this: every
     * symbol goes onto one square canvas of [CANVAS] units, at the units it was
     * drawn in, centred — only one too large for the canvas is scaled to fit.
     */
    internal const val CANVAS = 31f

    /** A [width]×[height] drawing, in symbol units, centred on the shared canvas. */
    internal inline fun canvas(
        name: String,
        width: Float,
        height: Float,
        autoMirror: Boolean = false,
        content: ImageVector.Builder.() -> Unit,
    ): ImageVector {
        val fit = minOf(1f, CANVAS / width, CANVAS / height)
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = CANVAS,
            viewportHeight = CANVAS,
            autoMirror = autoMirror,
        ).apply {
            addGroup(
                translationX = (CANVAS - width * fit) / 2f,
                translationY = (CANVAS - height * fit) / 2f,
                scaleX = fit,
                scaleY = fit,
            )
            content()
            clearGroup()
        }.build()
    }

    /** Grown by half the stroke on every side, which the added line reaches into. */
    private fun bold(regular: ImageVector): ImageVector {
        val extraStroke = when (selectedWeight) {
            "THIN" -> 0f
            "BOLD" -> BOLD_STROKE * 1.8f
            else -> when (selectedPack) { "CLASSIC" -> BOLD_STROKE * 0.55f; "PRISM" -> BOLD_STROKE * 0.75f; else -> BOLD_STROKE }
        }
        if (extraStroke == 0f) return regular
        val pad = extraStroke / 2f
        return canvas(
            name = regular.name + "." + selectedWeight.lowercase(),
            width = regular.viewportWidth + pad * 2f,
            height = regular.viewportHeight + pad * 2f,
            autoMirror = regular.autoMirror,
        ) {
            addGroup(translationX = pad, translationY = pad)
            copyInto(this, regular.root, extraStroke)
            clearGroup()
        }
    }

    /**
     * Adds every node of [group] to [builder], each fully opaque and traced with
     * [extraStroke] more line — Bold's by default. Give it Apple's own Regular
     * vectors: a symbol already made bold here would be thickened twice.
     */
    internal fun copyInto(builder: ImageVector.Builder, group: VectorGroup, extraStroke: Float = BOLD_STROKE) {
        for (node in group) {
            when (node) {
                is VectorGroup -> {
                    builder.addGroup(
                        name = node.name,
                        rotate = node.rotation,
                        pivotX = node.pivotX,
                        pivotY = node.pivotY,
                        scaleX = node.scaleX,
                        scaleY = node.scaleY,
                        translationX = node.translationX,
                        translationY = node.translationY,
                        clipPathData = node.clipPathData,
                    )
                    copyInto(builder, node, extraStroke)
                    builder.clearGroup()
                }
                is VectorPath -> builder.addPath(
                    pathData = node.pathData,
                    pathFillType = node.pathFillType,
                    name = node.name,
                    fill = node.fill,
                    fillAlpha = 1f,
                    // A filled shape's outline traced in its own colour: every
                    // line grows by the stroke's width, half on each side.
                    stroke = node.stroke ?: node.fill,
                    strokeAlpha = 1f,
                    strokeLineWidth = node.strokeLineWidth + extraStroke,
                    strokeLineCap = node.strokeLineCap,
                    strokeLineJoin = StrokeJoin.Round,
                    strokeLineMiter = node.strokeLineMiter,
                )
            }
        }
    }
}
