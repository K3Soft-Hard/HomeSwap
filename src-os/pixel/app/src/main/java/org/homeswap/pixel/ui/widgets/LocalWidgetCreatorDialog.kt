package org.homeswap.pixel.ui.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import org.homeswap.pixel.data.LauncherSettings
import org.homeswap.pixel.data.LocalWidgetParser
import org.homeswap.pixel.data.LocalWidgetSpec
import org.homeswap.pixel.data.LocalWidgetType
import org.homeswap.pixel.data.WidgetAccentToken
import org.homeswap.pixel.ui.icons.PixelIcons

private data class WidgetTemplateCarouselItem(
    val title: String,
    val prompt: String,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LocalWidgetCreatorDialog(
    settings: LauncherSettings,
    initialSpec: LocalWidgetSpec? = null,
    onDismiss: () -> Unit,
    onCreateWidget: (LocalWidgetSpec) -> Unit,
) {
    val context = LocalContext.current
    val parser = remember { LocalWidgetParser(context) }

    var prompt by remember { mutableStateOf("") }
    var previewSpec by remember(initialSpec) { mutableStateOf(initialSpec) }
    var showEditPanel by remember(initialSpec) { mutableStateOf(initialSpec != null) }
    var refinePrompt by remember { mutableStateOf("") }
    var editingField by remember { mutableStateOf<String?>(null) }
    var editingValue by remember { mutableStateOf("") }

    val weatherCityHint = settings.weatherCity.ifBlank { "Local" }
    val templates = remember(weatherCityHint) {
        listOf(
            WidgetTemplateCarouselItem("Holidays countdown", "Holidays countdown next week Monday blue"),
            WidgetTemplateCarouselItem("World clock", "World clock in Manila mono"),
            WidgetTemplateCarouselItem("Daily habit", "Track 8 glasses of water green"),
            WidgetTemplateCarouselItem("Weather", "Weather in $weatherCityHint blue"),
            WidgetTemplateCarouselItem("Battery & alarm", "Battery and alarm"),
        )
    }
    val templateSpecs = remember(templates) {
        templates.map { it to parser.parse(it.prompt).spec }
    }
    val gridSuggestions = remember(weatherCityHint) {
        listOf(
            "Movie release in 34 days blue" to parser.parse("Movie release in 34 days blue").spec,
            "World clock in Manila mono" to parser.parse("World clock in Manila mono").spec,
            "Daily steps 10000 green" to parser.parse("Daily steps 10000 green").spec,
            "Weather in $weatherCityHint primary" to parser.parse("Weather in $weatherCityHint primary").spec,
        )
    }
    val carouselPagerState = rememberPagerState(initialPage = 0, pageCount = { templateSpecs.size })

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Header: circular back button + outlined Beta pill next to circular action badge
                Box(modifier = Modifier.fillMaxWidth()) {
                    IconButton(
                        onClick = {
                            if (previewSpec != null && initialSpec == null) {
                                previewSpec = null
                                showEditPanel = false
                                refinePrompt = ""
                            } else {
                                onDismiss()
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    ) {
                        Icon(
                            imageVector = PixelIcons.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Row(
                        modifier = Modifier.align(Alignment.TopEnd),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "Beta",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = PixelIcons.Widgets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (previewSpec == null) {
                        val emblemColor = MaterialTheme.colorScheme.primary
                        Canvas(modifier = Modifier.size(28.dp)) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val outer = size.minDimension / 2f
                            val path = Path().apply {
                                moveTo(cx, cy - outer)
                                quadraticTo(cx, cy, cx + outer, cy)
                                quadraticTo(cx, cy, cx, cy + outer)
                                quadraticTo(cx, cy, cx - outer, cy)
                                quadraticTo(cx, cy, cx, cy - outer)
                                close()
                            }
                            drawPath(path, color = emblemColor)
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(
                        text = when {
                            initialSpec != null -> "Edit widget"
                            previewSpec != null -> "Here it is!"
                            else -> "Create your own\ncustom widget"
                        },
                        fontSize = if (previewSpec != null) 28.sp else 25.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (previewSpec == null) {
                            "Choose a suggestion, or describe your own"
                        } else {
                            "Add your widget now, or keep editing"
                        },
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

            Spacer(Modifier.height(14.dp))

            val activeSpec = previewSpec
            if (activeSpec == null) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 82.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // IMG_603ed577 Centered Carousel with Peeking Sides
                        HorizontalPager(
                            state = carouselPagerState,
                            contentPadding = PaddingValues(horizontal = 72.dp),
                            pageSpacing = 14.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) { page ->
                            val (tpl, sampleSpec) = templateSpecs[page]
                            val offset = abs(
                                (carouselPagerState.currentPage - page) + carouselPagerState.currentPageOffsetFraction,
                            ).coerceIn(0f, 1f)
                            val scale = 1f - 0.14f * offset
                            val alpha = 1f - 0.32f * offset
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(182.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        this.alpha = alpha
                                    }
                                    .clip(RoundedCornerShape(28.dp))
                                    .clickable {
                                        prompt = tpl.prompt
                                        val res = parser.parse(tpl.prompt)
                                        previewSpec = res.spec
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(if (sampleSpec.spanX <= 2) 0.92f else 1f)
                                        .height(if (sampleSpec.spanY == 1) 88.dp else 174.dp),
                                ) {
                                    if (page == 0) {
                                        val cookieColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                                        val cookieFg = Color.White
                                        Box(
                                            modifier = Modifier.fillMaxWidth().height(174.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Canvas(modifier = Modifier.size(170.dp)) {
                                                val cx = size.width / 2f
                                                val cy = size.height / 2f
                                                val r = size.minDimension / 2f
                                                val lobes = 8
                                                val steps = 160
                                                val path = Path()
                                                for (i in 0 until steps) {
                                                    val a = (i.toFloat() / steps) * (2.0 * Math.PI)
                                                    val rad = r * (0.945f + 0.050f * cos(lobes * a).toFloat())
                                                    val x = cx + rad * cos(a).toFloat()
                                                    val y = cy + rad * sin(a).toFloat()
                                                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                                }
                                                path.close()
                                                drawPath(path, color = cookieColor)
                                            }
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(16.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.White.copy(alpha = 0.22f)),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = PixelIcons.Calendar,
                                                        contentDescription = null,
                                                        tint = cookieFg,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                }
                                                Spacer(Modifier.height(8.dp))
                                                Text(
                                                    text = "Holidays\ncountdown",
                                                    fontSize = 17.sp,
                                                    lineHeight = 20.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = cookieFg,
                                                    textAlign = TextAlign.Center,
                                                )
                                            }
                                        }
                                    } else {
                                        LocalWidgetView(
                                            spec = sampleSpec,
                                            settings = settings,
                                            isEditMode = true,
                                            onAdjustHabit = { _, _ -> },
                                            onOpenWeather = {},
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // 5-dot Pager Indicator
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(templateSpecs.size) { idx ->
                                val selected = carouselPagerState.currentPage == idx
                                Box(
                                    modifier = Modifier
                                        .width(if (selected) 16.dp else 5.dp)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                                        ),
                                )
                            }
                        }

                        Spacer(Modifier.height(22.dp))

                        Text(
                            text = "Make these your own",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, bottom = 12.dp),
                        )

                        // 2-column suggestion grid below "Make these your own"
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            gridSuggestions.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    pair.forEach { (examplePrompt, exampleSpec) ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(144.dp)
                                                .clip(RoundedCornerShape(26.dp))
                                                .clickable {
                                                    prompt = examplePrompt
                                                    val res = parser.parse(examplePrompt)
                                                    previewSpec = res.spec
                                                },
                                        ) {
                                            LocalWidgetView(
                                                spec = exampleSpec.copy(spanX = 2, spanY = 2),
                                                settings = settings,
                                                isEditMode = true,
                                                onAdjustHabit = { _, _ -> },
                                                onOpenWeather = {},
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Soft gradient scrim behind the floating bottom prompt pill
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(84.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
                                    ),
                                ),
                            ),
                    )

                    // Compact Centered Floating Prompt Pill hovering over the bottom of the grid
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .widthIn(max = 310.dp)
                            .fillMaxWidth(0.84f)
                            .padding(bottom = 8.dp)
                            .height(54.dp),
                        shape = RoundedCornerShape(27.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shadowElevation = 8.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = PixelIcons.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (prompt.isEmpty()) {
                                    Text(
                                        text = "Describe your widget",
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f),
                                        fontSize = 15.sp,
                                    )
                                }
                                BasicTextField(
                                    value = prompt,
                                    onValueChange = { prompt = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontSize = 15.sp,
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(
                                        onSend = {
                                            if (prompt.isNotBlank()) {
                                                val res = parser.parse(prompt)
                                                previewSpec = res.spec
                                            }
                                        },
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            val canSend = prompt.isNotBlank()
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (canSend) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f),
                                    )
                                    .clickable(enabled = canSend) {
                                        val res = parser.parse(prompt)
                                        previewSpec = res.spec
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = PixelIcons.ArrowUp,
                                    contentDescription = "Create",
                                    tint = if (canSend) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }
            } else {
                // Step 2: Spacious Live Preview Canvas + Accent Swatches + Refinement + Size
                // Step 2: Pixel "Here it is!" Fullscreen Preview + Add / Edit / Create new
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(vertical = 28.dp, horizontal = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (activeSpec.spanX <= 2) 0.56f else 1f)
                                .height(if (activeSpec.spanY == 1) 88.dp else 174.dp),
                        ) {
                            LocalWidgetView(
                                spec = activeSpec,
                                settings = settings,
                                isEditMode = true,
                                onAdjustHabit = { _, _ -> },
                                onOpenWeather = {},
                            )
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    if (showEditPanel) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                WidgetAccentToken.entries.forEach { token ->
                                    val swatchColor = when (token) {
                                        WidgetAccentToken.PRIMARY -> MaterialTheme.colorScheme.primary
                                        WidgetAccentToken.BLUE -> Color(0xFF1A73E8)
                                        WidgetAccentToken.RED -> Color(0xFFD93025)
                                        WidgetAccentToken.GREEN -> Color(0xFF1E8E3E)
                                        WidgetAccentToken.MONO -> Color(0xFF5F6368)
                                    }
                                    val selected = activeSpec.accentToken == token
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .then(
                                                if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                                else Modifier,
                                            )
                                            .clickable { previewSpec = activeSpec.copy(accentToken = token) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = PixelIcons.Check,
                                                contentDescription = token.label,
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(2 to 2, 4 to 1, 4 to 2).forEach { (sx, sy) ->
                                    val sel = activeSpec.spanX == sx && activeSpec.spanY == sy
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { previewSpec = activeSpec.copy(spanX = sx, spanY = sy) },
                                    ) {
                                        Text(
                                            text = "${sx}×$sy",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (sel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (refinePrompt.isEmpty()) {
                                        Text(
                                            text = "Refine title, date, goal, or color...",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 14.sp,
                                        )
                                    }
                                    BasicTextField(
                                        value = refinePrompt,
                                        onValueChange = { refinePrompt = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 14.sp,
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                        keyboardActions = KeyboardActions(
                                            onSend = {
                                                if (refinePrompt.isNotBlank()) {
                                                    previewSpec = parser.patch(activeSpec, refinePrompt)
                                                    refinePrompt = ""
                                                }
                                            },
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                val canRefine = refinePrompt.isNotBlank()
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (canRefine) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainer,
                                        )
                                        .clickable(enabled = canRefine) {
                                            previewSpec = parser.patch(activeSpec, refinePrompt)
                                            refinePrompt = ""
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = PixelIcons.ArrowUp,
                                        contentDescription = "Apply",
                                        tint = if (canRefine) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TonalEditPill(
                                label = "Type",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    val types = LocalWidgetType.entries
                                    val next = types[(types.indexOf(activeSpec.type) + 1) % types.size]
                                    val (sx, sy) = when (next) {
                                        LocalWidgetType.COUNTDOWN, LocalWidgetType.WEATHER, LocalWidgetType.HABIT_COUNTER, LocalWidgetType.WORLD_CLOCK -> 2 to 2
                                        LocalWidgetType.NOTE_CARD -> 4 to 2
                                        LocalWidgetType.BATTERY_ALARM -> 4 to 1
                                    }
                                    previewSpec = activeSpec.copy(type = next, spanX = sx, spanY = sy)
                                },
                            )
                            TonalEditPill(
                                label = "Title",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    editingField = "title"
                                    editingValue = activeSpec.title
                                },
                            )
                            TonalEditPill(
                                label = when (activeSpec.type) {
                                    LocalWidgetType.COUNTDOWN -> "Date"
                                    LocalWidgetType.HABIT_COUNTER -> "Goal"
                                    LocalWidgetType.WEATHER, LocalWidgetType.WORLD_CLOCK -> "City"
                                    else -> "Subtitle"
                                },
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    editingField = "value"
                                    editingValue = when (activeSpec.type) {
                                        LocalWidgetType.COUNTDOWN -> activeSpec.targetDateIso.orEmpty()
                                        LocalWidgetType.HABIT_COUNTER -> (activeSpec.habitGoal ?: 8).toString()
                                        else -> activeSpec.subtitle.orEmpty()
                                    }
                                },
                            )
                        }

                        Spacer(Modifier.height(18.dp))
                    }

                    Button(
                        onClick = { onCreateWidget(activeSpec) },
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .height(52.dp),
                    ) {
                        Text(
                            text = if (initialSpec != null) "Save" else "Add",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                        )
                    }

                    if (initialSpec == null) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { showEditPanel = !showEditPanel },
                            shape = RoundedCornerShape(28.dp),
                            modifier = Modifier
                                .fillMaxWidth(0.76f)
                                .height(52.dp),
                        ) {
                            Text(
                                text = if (showEditPanel) "Done editing" else "Edit",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                previewSpec = null
                                showEditPanel = false
                                refinePrompt = ""
                            },
                            shape = RoundedCornerShape(28.dp),
                            modifier = Modifier
                                .fillMaxWidth(0.76f)
                                .height(52.dp),
                        ) {
                            Text(
                                text = "Create new",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
            }
            }
        }
    }

    val field = editingField
    val specForEdit = previewSpec
    if (field != null && specForEdit != null) {
        val dialogTitle = when (field) {
            "title" -> "Edit title"
            else -> when (specForEdit.type) {
                LocalWidgetType.COUNTDOWN -> "Target date (YYYY-MM-DD)"
                LocalWidgetType.HABIT_COUNTER -> "Daily goal"
                LocalWidgetType.WEATHER, LocalWidgetType.WORLD_CLOCK -> "City name"
                else -> "Subtitle"
            }
        }
        AlertDialog(
            onDismissRequest = { editingField = null },
            title = { Text(dialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editingValue,
                        onValueChange = { editingValue = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (field == "value" && specForEdit.type == LocalWidgetType.COUNTDOWN) {
                        val today = LocalDate.now()
                        val fmt = DateTimeFormatter.ISO_LOCAL_DATE
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "Today" to today.format(fmt),
                                "Tomorrow" to today.plusDays(1).format(fmt),
                                "+7d" to today.plusDays(7).format(fmt),
                                "+30d" to today.plusDays(30).format(fmt),
                            ).forEach { (lbl, iso) ->
                                FilterChip(
                                    selected = editingValue == iso,
                                    onClick = { editingValue = iso },
                                    label = { Text(lbl) },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = editingValue.trim()
                        previewSpec = if (field == "title") {
                            specForEdit.copy(title = trimmed.ifBlank { specForEdit.title })
                        } else {
                            when (specForEdit.type) {
                                LocalWidgetType.COUNTDOWN -> specForEdit.copy(targetDateIso = trimmed.ifBlank { specForEdit.targetDateIso })
                                LocalWidgetType.HABIT_COUNTER -> {
                                    val g = trimmed.toIntOrNull()?.coerceAtLeast(1) ?: specForEdit.habitGoal ?: 8
                                    specForEdit.copy(habitGoal = g, subtitle = "Daily goal: $g")
                                }
                                else -> specForEdit.copy(subtitle = trimmed.ifBlank { null })
                            }
                        }
                        editingField = null
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingField = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun TonalEditPill(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
        )
    }
}
