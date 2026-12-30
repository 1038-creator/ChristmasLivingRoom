package com.example.snowmanbutler.pa7c3e91b.content

import android.app.Activity
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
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

    LaunchedEffect(Unit) {
        val perms = arrayOf(
            "com.picovr.permission.HAND_TRACKING",
            "com.picovr.permission.SPATIAL_DATA",
        )
        val missing = perms.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            var cur = context
            while (cur is ContextWrapper && cur !is Activity) {
                cur = cur.baseContext
            }
            (cur as? Activity)?.let { act ->
                ActivityCompat.requestPermissions(act, missing.toTypedArray(), 1001)
            }
        }
    }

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
            AttachmentPanel("bubble", size = IntSize(680, 150)) {
                BlessingBubble(world)
            }
        },
        initial = { content, attachments ->
            val created = buildChristmasWorld(context)
            ChristmasWorldHolder.activeWorld.value = created
            content.addEntity(created.root)
            attachments.entity("bubble")?.let(created::attachBubblePanel)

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
    val lightsOn = world?.lightsInstalled?.value ?: false
    val musicOn = world?.musicBoxRunning?.value ?: false
    val weatherOn = world?.weatherEnabled?.value ?: false
    val blessing = world?.blessing?.value ?: "欢迎来到圣诞奇幻乐园！🎄"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xDC201918))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "🎄 圣诞奇幻乐园",
                color = PanelAccent,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "⛄ $blessing",
                color = Color(0xFFFFF3D6),
                fontSize = 14.sp,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            )
            Button(onClick = { world?.hidePanel() }) {
                Text("✕", fontSize = 15.sp)
            }
        }

        val stage = world?.magicStage?.value ?: 0
        val nightOn = world?.nightTownMode?.value ?: false

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { world?.advanceMagicStage() },
                modifier = Modifier.weight(1f),
            ) {
                Text(if (stage < 5) "✨ 魔法 $stage/5" else "✨ 满级", fontSize = 15.sp)
            }
            Button(
                onClick = { world?.toggleNightTownMode() },
                modifier = Modifier.weight(1f),
            ) {
                Text(if (nightOn) "🌃 小镇" else "🏠 MR", fontSize = 15.sp)
            }
            Button(
                onClick = { world?.toggleLightColorMode() },
                modifier = Modifier.weight(1f),
            ) {
                Text(if (world?.lightsColorful?.value != false) "🌈 彩灯" else "🕯️ 暖金", fontSize = 15.sp)
            }
            Button(
                onClick = { world?.toggleMusicBox() },
                modifier = Modifier.weight(1f),
            ) {
                Text(if (musicOn) "🔇 关音乐" else "🎵 开音乐", fontSize = 15.sp)
            }
            Button(
                onClick = { world?.toggleWeather() },
                modifier = Modifier.weight(1f),
            ) {
                Text(if (weatherOn) "❄️ 下雪" else "☀️ 晴朗", fontSize = 15.sp)
            }
            Button(
                onClick = { world?.recenterInFrontOfUser() },
                modifier = Modifier.weight(1f),
            ) {
                Text("📍 移到面前", fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun BlessingBubble(world: ChristmasWorld?) {
    if (world?.showWaveGuide?.value != true) return
    Box(
        modifier = Modifier
            .width(660.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xB8181622))
            .padding(horizontal = 26.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "✨ 挥动手臂 · 开启圣诞魔法",
                color = Color(0xFFFFE599),
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (world?.handPermissionMissing?.value == true) {
                    "请先在弹窗中允许「手势追踪」权限，授权后挥手即可开启魔法 ✨"
                } else {
                    "请大幅度向左右或向天空挥动手臂，触发第一幕奇迹"
                },
                color = Color(0xFFF5F7FA),
                fontSize = 21.sp,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "（小动作不会误触 · 首次触发后自动隐藏）",
                color = Color(0xFFB8C4D9),
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}
