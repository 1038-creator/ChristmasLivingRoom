package com.example.snowmanbutler.pa7c3e91b.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pico.spatial.core.ecs.AccessibilityComponent
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.setAccessibilityActions
import com.pico.spatial.ui.foundation.gesture.SpatialDragValue
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import com.pico.spatial.ui.geometry.Offset3D
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter
import com.pico.spatial.ui.platform.LocalSpatialContainerStateManager
import kotlinx.coroutines.delay

private val PanelBackground = Color(0xEE201918)
private val PanelAccent = Color(0xFFE7B85C)
private val PanelText = Color(0xFFFFF8EC)
private val PanelSuccess = Color(0xFF7DD46A)

@Composable
fun HomeStage() {
    val context = LocalContext.current
    val converter = LocalPhysicalLengthConverter.current
    val isOnstage = LocalSpatialContainerStateManager.current.isOnstage.value
    val lifecycleOwner = LocalLifecycleOwner.current
    val worldState = remember { androidx.compose.runtime.mutableStateOf<ChristmasWorld?>(null) }
    val world = worldState.value

    DisposableEffect(world, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (
                event == Lifecycle.Event.ON_PAUSE ||
                event == Lifecycle.Event.ON_STOP ||
                event == Lifecycle.Event.ON_DESTROY
            ) {
                world?.onHostBackgrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            world?.close()
        }
    }

    LaunchedEffect(world, isOnstage) {
        if (world != null && !isOnstage) {
            world.onHostBackgrounded()
        }
    }

    LaunchedEffect(world) {
        if (world == null) return@LaunchedEffect
        delay(1500)
        world.greet()
        while (true) {
            delay(22000)
            world.performRandomPresentation()
        }
    }

    SpatialView(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(world) {
                val current = world ?: return@pointerInput
                detectSpatialTapGesture(
                    context = context,
                    targetedToEntity = TargetEntity.hit(current.crate),
                ) {
                    current.unboxGift(current.crate, isRed = true)
                }
            }
            .pointerInput(world) {
                val current = world ?: return@pointerInput
                detectSpatialTapGesture(
                    context = context,
                    targetedToEntity = TargetEntity.hit(current.goldGift),
                ) {
                    current.unboxGift(current.goldGift, isRed = false)
                }
            }
            .pointerInput(world) {
                val current = world ?: return@pointerInput
                detectSpatialTapGesture(
                    context = context,
                    targetedToEntity = TargetEntity.hit(current.snowman),
                ) {
                    current.greet()
                }
            }
            .pointerInput(world) {
                val current = world ?: return@pointerInput
                detectSpatialTapGesture(
                    context = context,
                    targetedToEntity = TargetEntity.hit(current.tree),
                ) {
                    current.triggerTreeRustle()
                }
            }
            .pointerInput(world) {
                val current = world ?: return@pointerInput
                detectSpatialTapGesture(
                    context = context,
                    targetedToEntity = TargetEntity.hit(current.musicBoxSwitch),
                ) {
                    current.toggleMusicBox()
                }
            }
            .pointerInput(world) {
                val current = world ?: return@pointerInput
                detectSpatialTapGesture(
                    context = context,
                    targetedToEntity = TargetEntity.hit(current.snowmanNose),
                ) {
                    current.singFunnyJingleBells()
                }
            }
            .pointerInput(world) {
                val current = world ?: return@pointerInput
                detectSpatialTapGesture(
                    context = context,
                    targetedToEntity = TargetEntity.hit(current.miracleCardEntity),
                ) {
                    current.dismissMiracleCard()
                }
            }
            .pointerInput(world) {
                val current = world ?: return@pointerInput
                detectSpatialTapGesture(
                    context = context,
                    targetedToEntity = TargetEntity.hit(current.panelCloseBtn),
                ) {
                    current.hidePanel()
                }
            }
            .pointerInput(world) {
                val current = world ?: return@pointerInput
                detectSpatialDragGesture(
                    context = context,
                    onDragStart = { _: Offset3D, value: SpatialDragValue ->
                        val target = value.targetEntity
                        if (target == current.panelDragBar) {
                            current.onPanelDragStart()
                        } else {
                            target?.let(current::onDragStart)
                        }
                    },
                    onDragEnd = { value ->
                        if (value.targetEntity != current.panelDragBar) {
                            value.targetEntity?.let(current::finishDrag)
                        }
                    },
                    onDragCancel = { value ->
                        if (value.targetEntity != current.panelDragBar) {
                            value.targetEntity?.let(current::finishDrag)
                        }
                    },
                ) { value ->
                    val target = value.targetEntity ?: return@detectSpatialDragGesture
                    val dx = with(converter) {
                        converter.dpToLength(value.dragAmount.x.toDp(), LengthUnit.Meters)
                    }
                    val dy = with(converter) {
                        converter.dpToLength(value.dragAmount.y.toDp(), LengthUnit.Meters)
                    }
                    val dz = with(converter) {
                        converter.dpToLength(value.dragAmount.z.toDp(), LengthUnit.Meters)
                    }
                    if (target == current.panelDragBar) {
                        current.dragPanelBy(dx, dy, dz)
                    } else if (current.isDecoration(target)) {
                        current.dragBy(target, dx, dy, dz)
                    }
                }
            },
        attachments = {
            AttachmentPanel("props", size = IntSize(760, 820)) {
                PropsPanel(world)
            }
        },
        initial = { content, attachments ->
            val created = buildChristmasWorld(context)
            ChristmasWorldHolder.activeWorld.value = created
            content.addEntity(created.root)
            attachments.entity("props")?.let(created::attachPropsPanel)

            created.crate.components.set(
                AccessibilityComponent(label = "圣诞道具箱", value = "道具栏已打开"),
            )
            content.setAccessibilityActions(created.crate, semanticId = "christmas.giftbox") {
                onClick(label = "打开或关闭道具栏") {
                    created.togglePanel()
                    true
                }
                customActions = listOf(
                    CustomAccessibilityAction("打开道具栏") {
                        created.setPanelOpen(true)
                        true
                    },
                    CustomAccessibilityAction("关闭道具栏") {
                        created.setPanelOpen(false)
                        true
                    },
                    CustomAccessibilityAction("取出红球并挂树") {
                        created.takeDecoration(DECORATIONS[0], true)
                        true
                    },
                    CustomAccessibilityAction("取出星星并挂树") {
                        created.takeDecoration(DECORATIONS[1], true)
                        true
                    },
                    CustomAccessibilityAction("取出铃铛并挂树") {
                        created.takeDecoration(DECORATIONS[2], true)
                        true
                    },
                    CustomAccessibilityAction("取出袜子并挂树") {
                        created.takeDecoration(DECORATIONS[3], true)
                        true
                    },
                    CustomAccessibilityAction("取出花环并挂树") {
                        created.takeDecoration(DECORATIONS[4], true)
                        true
                    },
                    CustomAccessibilityAction("挥手震树摇铃") {
                        created.triggerWaveShakeTree(1f)
                        true
                    },
                    CustomAccessibilityAction("抬手唤起飘雪") {
                        created.triggerRaiseHandSnowMagic()
                        true
                    },
                )
            }

            created.snowman.components.set(
                AccessibilityComponent(label = "雪人管家", value = "待命"),
            )
            content.setAccessibilityActions(created.snowman, semanticId = "christmas.snowman") {
                onClick(label = "说一句圣诞祝福") {
                    created.greet()
                    true
                }
                customActions = listOf(
                    CustomAccessibilityAction("随机动作并祝福") {
                        created.performRandomPresentation()
                        true
                    },
                )
            }

            worldState.value = created
        },
    )
}

@Composable
private fun PropsPanel(world: ChristmasWorld?) {
    val open = world?.panelOpen?.value ?: false
    val lightsOn = world?.lightsInstalled?.value ?: false
    val musicOn = world?.musicBoxRunning?.value ?: false
    val weatherOn = world?.weatherEnabled?.value ?: false
    val status = world?.status?.value ?: "正在准备装饰背包"
    val blessing = world?.blessing?.value ?: "圣诞快乐！"
    val actionLabel = world?.actionLabel?.value ?: "待命"
    val progress = world?.progress?.value ?: 0
    val total = world?.totalDecorations ?: 5
    val completed = world?.isCompleted?.value ?: false
    val wishStars = world?.wishStars?.value ?: List(5) { false }
    val wishCount = world?.wishCount?.value ?: 0
    val miracleActive = world?.miracleActive?.value ?: false
    val directHang = world?.directHangMode?.value ?: true
    val guideHint = world?.currentGuideHint?.value ?: "注视按钮并捏合手指开始布置圣诞树"
    val handStatus = world?.handTrackingStatus?.value ?: "手势追踪准备中"
    val showGestureGuide = remember { androidx.compose.runtime.mutableStateOf(false) }
    val highlighted = open || (world?.hudHighlightUntilMs?.value ?: 0L) > System.currentTimeMillis()
    val starBar = wishStars.joinToString(" ") { if (it) "★" else "☆" }

    Box {
        if (!open) {
            Column(
                modifier = Modifier
                    .width(500.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (highlighted) Color(0xDC261D1B) else Color(0x99201918))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (miracleActive) "🌟 圣诞奇迹时刻进行中！" else "许愿星 $starBar",
                        color = if (miracleActive || wishCount >= 5) PanelSuccess else PanelAccent,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "$wishCount / 5",
                        color = PanelText,
                        fontSize = 17.sp,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = { world?.togglePanel() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("🎒 装饰背包", fontSize = 19.sp)
                    }
                    Button(onClick = { world?.toggleFairyLights() }) {
                        Text(if (lightsOn) "✨ 灯带:开" else "✨ 装灯带", fontSize = 17.sp)
                    }
                    Button(onClick = { world?.toggleMusicBox() }) {
                        Text(if (musicOn) "🔇 关音乐" else "🎵 开音乐", fontSize = 17.sp)
                    }
                    Button(onClick = { world?.toggleWeather() }) {
                        Text(if (weatherOn) "❄️ 下雪" else "☀️ 晴朗", fontSize = 17.sp)
                    }
                    Button(onClick = { world?.togglePhotoMode() }) {
                        Text("📸 定格", fontSize = 17.sp)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
                    .background(PanelBackground)
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "🎄 圣诞控制台",
                        color = PanelAccent,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { showGestureGuide.value = !showGestureGuide.value }) {
                            Text(if (showGestureGuide.value) "📖 收起" else "📖 说明", fontSize = 15.sp)
                        }
                        Button(onClick = { world?.hidePanel() }) {
                            Text("✕ 关闭", fontSize = 15.sp)
                        }
                    }
                }

                Text(
                    text = "按住下方细白条可自由拖动面板，关闭后双手同时捏合呼出",
                    color = Color(0xFFBFA89A),
                    fontSize = 13.sp,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xCC352620))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "⛄ 雪人管家（$actionLabel）：$blessing",
                        color = Color(0xFFFFF3D6),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Text(
                    text = "$handStatus  |  👉 $guideHint",
                    color = PanelSuccess,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )

                if (showGestureGuide.value) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x88352620))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text("👌👌 双手同时捏合：呼出 / 重新召唤控制台（仅此一种方式）", color = PanelText, fontSize = 13.sp)
                        Text("👌 眼控注视 + 捏合：点按钮 / 拆礼盒 / 点雪人互动", color = PanelText, fontSize = 13.sp)
                        Text("🎁 礼盒可反复拆出各种挂件，控制台也可无限次取出挂件", color = PanelText, fontSize = 13.sp)
                        Text("🤏 右手直接捏住托盘挂件：拿到眼前细看，放树上松手挂好", color = PanelText, fontSize = 13.sp)
                        Text("👋 快挥摇树  |  🙌 单手举过头顶上扬：冰晶唤雪", color = PanelText, fontSize = 13.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { world?.toggleFairyLights() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (lightsOn) "✨ 关灯带" else "✨ 装彩灯", fontSize = 16.sp)
                    }
                    Button(
                        onClick = { world?.toggleLightColorMode() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (world?.lightsColorful?.value != false) "🌈 彩灯" else "🕯️ 暖光", fontSize = 16.sp)
                    }
                    Button(
                        onClick = { world?.toggleMusicBox() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (musicOn) "🔇 关音乐" else "🎵 开音乐", fontSize = 16.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { world?.toggleWeather() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (weatherOn) "❄️ 下雪:开" else "☀️ 晴朗", fontSize = 16.sp)
                    }
                    Button(
                        onClick = { world?.decorateQuickBatch() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("🎄 一键挂6件", fontSize = 16.sp)
                    }
                    Button(
                        onClick = { world?.let { it.directHangMode.value = !it.directHangMode.value } },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (directHang) "直挂模式" else "拖拽模式", fontSize = 16.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { world?.recenterInFrontOfUser() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("📍 移到面前", fontSize = 15.sp)
                    }
                    Button(
                        onClick = { world?.moveScene(-0.25f, 0f, 0f) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("← 左移", fontSize = 15.sp)
                    }
                    Button(
                        onClick = { world?.moveScene(0.25f, 0f, 0f) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("→ 右移", fontSize = 15.sp)
                    }
                    Button(
                        onClick = { world?.resetSceneToCleanState() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("🧹 复位", fontSize = 15.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { world?.moveScene(0f, 0f, 0.30f) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("拉近", fontSize = 15.sp)
                    }
                    Button(
                        onClick = { world?.moveScene(0f, 0f, -0.30f) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("推远", fontSize = 15.sp)
                    }
                    Button(
                        onClick = { world?.scaleScene(0.10f) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("放大", fontSize = 15.sp)
                    }
                    Button(
                        onClick = { world?.scaleScene(-0.10f) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("缩小", fontSize = 15.sp)
                    }
                }

                Text(
                    text = if (miracleActive) "🌟 圣诞奇迹时刻！" else "许愿星：$starBar ($wishCount/5)",
                    color = if (miracleActive || wishCount >= 5) PanelSuccess else PanelAccent,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DECORATIONS.filter { !it.isGroundItem }.chunked(4).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { spec ->
                                Button(
                                    onClick = { world?.takeDecoration(spec) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(spec.label, fontSize = 15.sp)
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { world?.let { it.unboxGift(it.crate, true) } },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("🎁 拆红盒", fontSize = 15.sp)
                    }
                    Button(
                        onClick = { world?.let { it.unboxGift(it.goldGift, false) } },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("🎁 拆金盒", fontSize = 15.sp)
                    }
                    Button(
                        onClick = { world?.singFunnyJingleBells() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("🎤 雪人唱歌", fontSize = 15.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { world?.greet() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("👋 雪人挥手", fontSize = 15.sp)
                    }
                    Button(
                        onClick = { world?.triggerChristmasMiracle() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("🌟 圣诞奇迹", fontSize = 15.sp)
                    }
                }
                Text(
                    text = status,
                    color = Color(0xFFD8CABB),
                    fontSize = 14.sp,
                    modifier = Modifier.heightIn(min = 28.dp),
                )
            }
        }
    }
}

@Composable
private fun BlessingBubble(world: ChristmasWorld?) {
    val text = world?.blessing?.value ?: "圣诞快乐！"
    val action = world?.actionLabel?.value ?: "待命"
    val tts = world?.ttsStatus?.value ?: "语音准备中"
    val progress = world?.progress?.value ?: 0
    val total = world?.totalDecorations ?: DECORATIONS.size
    val completed = world?.isCompleted?.value ?: false
    Box(
        modifier = Modifier
            .width(620.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xF2FFF7E8))
            .padding(horizontal = 22.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = text,
                color = Color(0xFF5B241C),
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = buildString {
                    append("动作：$action")
                    append("   进度：")
                    if (completed) append("🎉 完成！") else append("$progress / $total")
                },
                color = Color(0xFF8A5A45),
                fontSize = 22.sp,
                textAlign = TextAlign.Center,
            )
            Text(
                text = tts,
                color = Color(0xFF8A5A45),
                fontSize = 17.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}
