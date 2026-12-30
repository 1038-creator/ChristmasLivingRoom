package com.example.snowmanbutler.pa7c3e91b.content

import android.content.Context
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.compose.runtime.mutableStateOf
import com.pico.spatial.core.ecs.AccessibilityComponent
import com.pico.spatial.core.ecs.AnchorComponent
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.HoverEffectComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.ParticleComponent
import com.pico.spatial.core.ecs.PointLightComponent
import com.pico.spatial.core.ecs.SkeletonPoseComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.anchor.AnchorTarget
import com.pico.spatial.core.ecs.particle.ParticleBlendingMode
import com.pico.spatial.core.ecs.particle.ParticleColorVaryingProperty
import com.pico.spatial.core.ecs.particle.ParticleEmitterShape
import com.pico.spatial.core.ecs.particle.ParticleEmitterShapeType
import com.pico.spatial.core.ecs.particle.ParticleEmissionLocation
import com.pico.spatial.core.ecs.particle.ParticleEmissionSpace
import com.pico.spatial.core.ecs.particle.ParticleFloatVaryingProperty
import com.pico.spatial.core.ecs.particle.ParticleMaterialType
import com.pico.spatial.core.ecs.particle.ParticleVaryingPropertyType
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Int3
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Transform
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.tracking.DataProvider
import com.pico.spatial.tracking.hand.HandJoint
import com.pico.spatial.tracking.hand.HandTrackingProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private const val TAG = "ChristmasWorld"
private const val TREE_ASSET = "asset://models/handmade/christmas_tree.glb"
private const val SNOWMAN_ASSET = "asset://models/handmade/snowman.glb"
private const val GIFT_RED_ASSET = "asset://models/handmade/gift_red.glb"
private const val GIFT_GOLD_ASSET = "asset://models/handmade/gift_gold.glb"
private const val REINDEER_ASSET = "asset://models/handmade/reindeer.glb"
private const val ELF_ASSET = "asset://models/handmade/elf.glb"
private const val TOY_TRAIN_ASSET = "asset://models/handmade/toy_train.glb"
private const val TRAIN_TRACK_ASSET = "asset://models/handmade/train_track.glb"
private const val TREE_SKIRT_ASSET = "asset://models/handmade/tree_skirt.glb"
private const val GIFT_CLUSTER_ASSET = "asset://models/handmade/gift_cluster.glb"
private const val GINGERBREAD_RUNNER_ASSET = "asset://models/handmade/gingerbread_runner.glb"
private const val NIGHT_TOWN_DOME_ASSET = "asset://models/handmade/night_town_dome.glb"
private const val FAIRY_LIGHTS_ASSET = "asset://models/handmade/fairy_lights.glb"

private const val TREE_SCALE = 1.28f
private val TREE_POSITION = Vector3(0f, 0f, 0f)
private val SNOWMAN_POSITION = Vector3(1.78f, 0f, 0.72f)
private const val SNOWMAN_YAW = -24f
private val CRATE_POSITION = Vector3(-0.44f, 0f, 0.34f)
private val GOLD_GIFT_POSITION = Vector3(-0.26f, 0f, 0.48f)
private val TRAY_POSITION = Vector3(-1.18f, 0f, 0.92f)
private val PANEL_POSITION = Vector3(-0.92f, 1.15f, 0.58f)
private val BUBBLE_POSITION = Vector3(0.0f, 1.48f, -1.35f)

private val TREE_TOP = Vector3(0f, 1.65f, 0.0f)
private const val DECORATION_COUNT = 6

private val FAIRY_PALETTE = listOf(
    Color4(1.0f, 0.12f, 0.10f, 1f),
    Color4(1.0f, 0.55f, 0.08f, 1f),
    Color4(1.0f, 0.90f, 0.15f, 1f),
    Color4(0.15f, 0.95f, 0.25f, 1f),
    Color4(0.10f, 0.85f, 1.0f, 1f),
    Color4(0.20f, 0.35f, 1.0f, 1f),
    Color4(0.70f, 0.25f, 1.0f, 1f),
    Color4(1.0f, 0.35f, 0.75f, 1f),
)

internal data class DecorationSpec(
    val id: String,
    val label: String,
    val asset: String,
    val bounds: Vector3,
    val scale: Float = 1f,
    val isGroundItem: Boolean = false,
)

private val HIDDEN_GINGERBREAD_SPEC = DecorationSpec(
    "gingerbread",
    "姜饼人",
    "asset://models/handmade/gingerbread.glb",
    Vector3(0.11f, 0.14f, 0.04f),
    scale = 1.15f,
)

private val HIDDEN_CANDY_CANE_SPEC = DecorationSpec(
    "candy_cane",
    "拐杖糖",
    "asset://models/handmade/candy_cane.glb",
    Vector3(0.08f, 0.16f, 0.04f),
    scale = 1.15f,
)

internal val DECORATIONS = listOf(
    DecorationSpec("bauble", "红彩球", "asset://models/handmade/bauble_red.glb", Vector3(0.13f, 0.17f, 0.13f)),
    DecorationSpec("bells", "金铃铛", "asset://models/handmade/bells.glb", Vector3(0.19f, 0.16f, 0.12f)),
    DecorationSpec("wreath", "圣诞花环", "asset://models/handmade/wreath.glb", Vector3(0.50f, 0.49f, 0.12f), 0.55f),
    DecorationSpec("stocking", "圣诞袜", "asset://models/handmade/stocking.glb", Vector3(0.22f, 0.35f, 0.13f), 0.68f),
    DecorationSpec("star", "树顶星", "asset://models/handmade/star.glb", Vector3(0.20f, 0.19f, 0.06f), 0.95f),
    DecorationSpec("snowflake", "冰晶雪花", "asset://models/handmade/snowflake_charm.glb", Vector3(0.12f, 0.13f, 0.03f), 1.15f),
    HIDDEN_GINGERBREAD_SPEC,
    HIDDEN_CANDY_CANE_SPEC,
    DecorationSpec("gift_red", "红礼盒", GIFT_RED_ASSET, Vector3(0.36f, 0.42f, 0.36f), 1.0f, isGroundItem = true),
    DecorationSpec("gift_gold", "金礼盒", GIFT_GOLD_ASSET, Vector3(0.29f, 0.34f, 0.29f), 1.0f, isGroundItem = true),
)

private val BLESSINGS = listOf(
    "嘿！快来把彩球挂上！",
    "这棵树越来越漂亮了！",
    "圣诞老人肯定会喜欢的！",
    "别急，星星要挂在最高处！",
    "我虽然怕冷，但更喜欢热闹！",
    "再挂一个铃铛，圣诞树就会唱歌啦！",
    "哈哈，我的围巾是不是很时髦？",
    "圣诞快乐！愿你的礼物堆成小山！",
)

private const val COMPLETION_BLESSING = "全部挂完啦！圣诞树亮起来了，圣诞快乐！"

/**
 * Owns the MR scene: tree foliage sway (`Tree_Foliage` sways while `Tree_TrunkAndStand`
 * stays static), `Snowman_Rig` skeletal animation (`Body`, `Head`, `Arm_L`, `Arm_R`),
 * drag-to-hang decorations, TTS blessings, snow / star particles, fairy lights when complete.
 * Two tiny white eyelid meshes provide a real blink.
 */
internal enum class SnowmanState { IDLE, GREET, CURIOUS, CHEER, SING_FUNNY }

internal object ChristmasWorldHolder {
    val activeWorld = androidx.compose.runtime.mutableStateOf<ChristmasWorld?>(null)
}

internal class ChristmasWorld(
    context: Context,
    val root: Entity,
    val sceneStage: Entity,
    val tree: Entity,
    val crate: Entity,
    val goldGift: Entity,
    val snowman: Entity,
    val musicBoxSwitch: Entity,
    val snowmanNose: Entity,
    private val musicBoxKnob: Entity,
    private val propsAnchor: Entity,
    private val bubbleAnchor: Entity,
    private val keyLightEntity: Entity?,
    private val treeCoreLightEntity: Entity? = null,
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val actionMutex = Mutex()
    private val audioSynth = HolidayAudioSynth(appContext)
    private val treeFoliage: Entity? = tree.findEntity("Tree_Foliage")
    private val treeFoliageTiers: List<Entity> = listOf(
        "Tree_Foliage_Lower",
        "Tree_Foliage_Mid",
        "Tree_Foliage_Upper",
        "Tree_Foliage_Top",
    ).mapNotNull { tree.findEntity(it) }
    private val snowmanTorso: Entity? = snowman.findEntity("Snowman_Torso")
    private val snowmanHead: Entity? = snowman.findEntity("Snowman_Head")
    private val snowmanArmL: Entity? = snowman.findEntity("Snowman_Arm_L")
    private val snowmanArmR: Entity? = snowman.findEntity("Snowman_Arm_R")
    private val snowmanSkeleton: SkeletonPoseComponent? = null
    private val restJointRotations = HashMap<String, Quat>()
    private var redGiftUnboxCount = 0
    private var goldGiftUnboxCount = 0
    private val showcaseMode =
        (context as? android.app.Activity)?.intent?.getBooleanExtra("showcase_open", false) == true
    private val smokeTestMode =
        (context as? android.app.Activity)?.intent?.getBooleanExtra("smoke_test", false) == true

    /** decoration entity → its spec. Hung ones stay here, just reparented to [tree]. */
    private val decorations = LinkedHashMap<Entity, DecorationSpec>()
    /** decoration entity → whether it is currently hanging on the tree. */
    private val hung = HashSet<Entity>()
    /** per-decoration-id: has one been hung already. Once true, skip to next slot for the same id. */
    private val hungIds = HashSet<String>()

    private val eyelids = mutableListOf<Entity>()
    private val occupiedSlots = HashMap<Int, Entity>()
    private val slots = listOf(
        // Interleaved 360° multi-tier distribution so "一键挂6件" & direct-hang spread evenly around the tree
        Vector3(-0.36f, 0.58f, 0.46f),
        Vector3(0.42f, 0.84f, 0.18f),
        Vector3(0.38f, 0.62f, -0.32f),
        Vector3(-0.04f, 0.92f, -0.42f),
        Vector3(-0.26f, 1.14f, -0.22f),
        Vector3(0.24f, 1.18f, 0.28f),

        Vector3(0.02f, 0.64f, 0.52f),
        Vector3(-0.42f, 0.82f, 0.16f),
        Vector3(-0.38f, 0.70f, -0.30f),
        Vector3(0.28f, 1.04f, -0.24f),
        Vector3(-0.18f, 1.36f, 0.18f),
        Vector3(0.36f, 0.60f, 0.44f),

        Vector3(-0.02f, 0.90f, 0.45f),
        Vector3(0.46f, 0.56f, -0.06f),
        Vector3(0.0f, 0.76f, -0.46f),
        Vector3(-0.34f, 1.06f, 0.12f),
        Vector3(0.16f, 1.32f, -0.18f),
        Vector3(-0.24f, 1.16f, 0.28f),

        Vector3(0.28f, 0.94f, 0.40f),
        Vector3(-0.46f, 0.56f, -0.06f),
        Vector3(0.34f, 1.04f, 0.12f),
        Vector3(-0.16f, 1.38f, -0.16f),
        Vector3(0.14f, 1.42f, 0.15f),
        Vector3(-0.26f, 0.88f, 0.42f),
    )

    private var propsPanel: Entity? = null
    private var bubblePanel: Entity? = null
    var onRequestOpenControlPanel: (() -> Unit)? = null

    private data class OrnamentRig(
        val entity: Entity,
        val kind: String,
        val basePos: Vector3,
        val baseScale: Float,
        val baseYaw: Float = 0f,
        var angle: Float = 0f,
        var vel: Float = 0f,
        val phaseOffset: Float = 0f,
        var lockBounceTime: Float = 0f,
    )

    /** snow-fall emitter entity, torn down on close */
    private var snowEmitter: Entity? = null
    private var snowFarEmitter: Entity? = null
    private var miracleStardustEmitter: Entity? = null
    private var starEmitter: Entity? = null
    private val particleTextures = HashMap<String, TextureResource>()

    private data class FairyBulbRig(
        val bulb: Entity,
        val bulbMat: UnlitMaterial,
        val halo: Entity? = null,
        val haloMat: UnlitMaterial? = null,
        val baseScale: Float,
        var baseColor: Color4,
        val warmColor: Color4,
        val colorfulColor: Color4,
        val phase: Float,
        val speed: Float,
        var lastDim: Float = -1f,
    )

    private val fairyPaletteMats = mutableListOf<UnlitMaterial>()

    private val fairyRigs = mutableListOf<FairyBulbRig>()
    val lightsColorful = mutableStateOf(true)

    private data class ReindeerRig(
        val root: Entity,
        val model: Entity,
        val body: Entity?,
        val head: Entity?,
        val legFL: Entity?,
        val legFR: Entity?,
        val legBL: Entity?,
        val legBR: Entity?,
        var posX: Float,
        var posZ: Float,
        var targetX: Float,
        var targetZ: Float,
        var yawDeg: Float,
        var pauseSec: Float,
        val moveSpeed: Float,
        val phase: Float,
        val scale: Float,
    )

    private data class ElfRig(
        val root: Entity,
        val model: Entity,
        val torso: Entity?,
        val head: Entity?,
        val armL: Entity?,
        val armR: Entity?,
        val legL: Entity?,
        val legR: Entity?,
        var posX: Float,
        var posZ: Float,
        var targetX: Float,
        var targetZ: Float,
        var yawDeg: Float,
        var pauseSec: Float,
        val moveSpeed: Float,
        val phase: Float,
        val scale: Float,
    )

    private val reindeerRigs = mutableListOf<ReindeerRig>()
    private val elfRigs = mutableListOf<ElfRig>()
    private val gingerbreadRigs = mutableListOf<ElfRig>()
    private var toyTrainEntity: Entity? = null
    private var trainTrackEntity: Entity? = null
    private var treeSkirtEntity: Entity? = null
    private val giftClusterEntities = mutableListOf<Entity>()
    private var nightTownDome: Entity? = null
    private var fairyLightsGroupEntity: Entity? = null
    private var fairyColorGroups: List<Entity> = emptyList()
    val magicStage = mutableStateOf(0)
    val showWaveGuide = mutableStateOf(true)
    val nightTownMode = mutableStateOf(false)
    private var lastSkyWaveMs = 0L
    private var fireflyEmitter: Entity? = null
    private var revealJob: Job? = null
    private val autoRevealOrnaments = mutableListOf<Entity>()
    private val fairyWireSpans = mutableListOf<List<Entity>>()
    private val fairyPointLights = mutableListOf<Entity>()
    private val treeAmbientLights = mutableListOf<Entity>()
    private val ornamentRigs = mutableListOf<OrnamentRig>()
    private var snapPreviewEntity: Entity? = null
    val storageTray = Entity()
    val miracleCardEntity = Entity()
    private var miracleCardDismissed = false
    val menuOrbEntity = Entity()
    val panelDragBar = Entity()
    val panelCloseBtn = Entity()
    private var panelVisible = true
    private var bothPinchLatched = false
    private var lastPanelCloseMs = 0L
    private var bothPinchHoldSec = 0f
    private var miracleCardMat: UnlitMaterial? = null
    private var cameraTracker: Entity? = null
    private var storageLid: Entity? = null
    private val traySlotPads = mutableListOf<Entity>()
    private var trayLidJob: Job? = null
    private var starEntity: Entity? = null
    private var lightRippleJob: Job? = null
    private var lightsInstallJob: Job? = null
    private var lightsBreathJob: Job? = null
    private var miracleJob: Job? = null
    private var unboxJob: Job? = null
    private var redGiftUnboxed = false
    private var goldGiftUnboxed = false
    private var lastProximityWhisperMs = 0L
    private var headLookYaw = 0f
    private var headLookPitch = 0f
    private var trayGuideRing: Entity? = null
    private var trayGuideMat: UnlitMaterial? = null
    private var musicGuideRing: Entity? = null
    private var musicGuideMat: UnlitMaterial? = null
    private var trayHintIcon: Entity? = null
    private var trayHintMat: UnlitMaterial? = null
    private var waveHintIcon: Entity? = null
    private var waveHintMat: UnlitMaterial? = null
    private val trayPadMats = mutableListOf<UnlitMaterial>()
    private var trayOpenedOnce = false
    private var miracleGodRaysGroup: Entity? = null
    private val miracleRayMats = mutableListOf<UnlitMaterial>()
    private var floorGoboEntity: Entity? = null
    private var floorGoboMat: UnlitMaterial? = null
    private var goboYawDeg = 0f
    private var treeHeightOffset = 0f
    private var lastActionTapMs = 0L
    private var dragAccumulatedDist = 0f
    private var lastSnappedSlotIdx = -1

    /** fairy light point light entity at tree top, enabled only after completion */
    private var fairyLightEntity: Entity? = null
    private var fairyLightJob: Job? = null
    private var completedCelebrationJob: Job? = null
    private var treeRustleJob: Job? = null

    private var treeYawDeg = 0f
    private var treeYawSpeed = 0f

    private var slotIndex = 0
    private var spawnIndex = 0
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    val panelOpen = mutableStateOf(true)
    val directHangMode = mutableStateOf(true)
    val lightsInstalled = mutableStateOf(false)
    val musicBoxRunning = mutableStateOf(false)
    val weatherEnabled = mutableStateOf(false)
    val snowmanState = mutableStateOf(SnowmanState.IDLE)
    val status = mutableStateOf("👋 欢迎！用眼睛注视按钮并捏合手指即可布置圣诞树 ✨")
    val currentGuideHint = mutableStateOf("第1步：点击下方「红彩球」等挂件直接挂树（满3件亮星）")
    val blessing = mutableStateOf(BLESSINGS.first())
    val actionLabel = mutableStateOf("待命")
    val ttsStatus = mutableStateOf("语音准备中")
    val progress = mutableStateOf(0) // how many decoration IDs have been hung
    val totalDecorations = DECORATION_COUNT
    val isCompleted = mutableStateOf(false)
    val wishStars = mutableStateOf(List(5) { false })
    val wishCount = mutableStateOf(0)
    val miracleActive = mutableStateOf(false)
    val photoMode = mutableStateOf(false)
    val handTrackingStatus = mutableStateOf("手势追踪初始化中…")
    val handPermissionMissing = mutableStateOf(false)
    val hudHighlightUntilMs = mutableStateOf(0L)

    private var handProvider: HandTrackingProvider? = null
    private var leftHandTrail: Entity? = null
    private var rightHandTrail: Entity? = null
    private var leftTipOrb: Entity? = null
    private var rightTipOrb: Entity? = null
    private var handGrabbedTarget: Entity? = null
    private var lastHandShakeMs = 0L
    private var lastHandSnowMs = 0L
    private var palmUpAccumSec = 0f
    private var lastPalmSummonMs = 0L
    private var sceneOffset = Vector3(0f, 0f, -2.05f)
    private var sceneScale = 1.0f
    private var sceneYawDeg = 0f

    init {
        Log.i(
            TAG,
            "Init nodes: snowman=(torso=${snowmanTorso != null}, head=${snowmanHead != null}, armL=${snowmanArmL != null}, armR=${snowmanArmR != null}), treeTiers=${treeFoliageTiers.size}",
        )
        audioSynth.registerAnchor(AudioAnchorId.TREE_MUSIC_BOX, TREE_POSITION)
        audioSynth.registerAnchor(AudioAnchorId.TREE_BELLS, TREE_POSITION + Vector3(0f, 1.1f, 0f))
        audioSynth.registerAnchor(AudioAnchorId.SNOWMAN_VOICE, SNOWMAN_POSITION + Vector3(0f, 0.85f, 0f))
        cacheSnowmanRestPose()
        createEyelids()
        initTts()
        spawnCameraTracker()
        startMusicBoxLoop()
        spawnSnapPreview()
        spawnSnow()
        spawnMiracleGreetingCard()
        spawnMiracleStardust()
        spawnHandMagicTrails()
        spawnWonderlandCast()
        startHandTrackingLoop()
        if (showcaseMode) {
            scope.launch {
                delay(1000)
                magicStage.value = 5
                playGrandRevealShow()
                setMusicBoxRunning(true)
                setWeatherEnabled(true)
                revealGiftEntities()
                revealRunnerCast()
                setNightTownMode(true)
            }
        } else if (smokeTestMode) {
            runSmokeTest()
        } else {
            // Bare Act 0 startup: only bare Christmas tree + Snowman Butler in pure MR
            status.value = "👋 挥挥手开启第 1 个圣诞魔法：雪人唱歌！"
            showBlessing("👋 挥挥手，施展第 1 个圣诞魔法吧！")
            scope.launch {
                delay(450)
                recenterInFrontOfUser()
            }
        }
    }

    private fun runSmokeTest() {
        scope.launch {
            delay(1200)
            Log.i("SmokeTest", "STEP_1_TRAY_OPEN")
            togglePanel()

            delay(900)
            Log.i("SmokeTest", "STEP_2_TAKE_MAGNETIC_SNAP")
            takeDecoration(DECORATIONS[0])
            delay(700)
            val grabbed = decorations.keys.firstOrNull { !hung.contains(it) }
            if (grabbed != null) {
                onDragStart(grabbed)
                val targetWorld = treeLocalToRoot(slots[0])
                val cur = grabbed.components.get<TransformComponent>()?.position ?: Vector3.ZERO
                dragBy(grabbed, targetWorld.x - cur.x, cur.y - targetWorld.y, targetWorld.z - cur.z)
                delay(300)
                finishDrag(grabbed)
            }
            takeDecoration(DECORATIONS[1], hangImmediately = true)
            takeDecoration(DECORATIONS[2], hangImmediately = true)

            delay(900)
            Log.i("SmokeTest", "STEP_3_INSTALL_LIGHTS")
            installFairyLights()

            delay(1800)
            Log.i("SmokeTest", "STEP_4_UNBOX_GIFT")
            unboxGift(goldGift, isRed = false)

            delay(1200)
            Log.i("SmokeTest", "STEP_5_SNOWMAN_SING")
            singFunnyJingleBells()

            delay(2200)
            Log.i("SmokeTest", "STEP_6_MUSIC_SNOW_MIRACLE")
            setWeatherEnabled(true)
            setMusicBoxRunning(true)
            delay(800)
            triggerChristmasMiracle()

            delay(1500)
            Log.i(
                "SmokeTest",
                "SMOKE_TEST_DONE wishCount=${wishCount.value} miracle=${miracleActive.value} snowman=${snowmanState.value} lights=${lightsInstalled.value} music=${musicBoxRunning.value} weather=${weatherEnabled.value} hung=${hung.size}",
            )
        }
    }

    private fun loadParticleTexture(fileName: String): TextureResource? {
        particleTextures[fileName]?.let { return it }
        return try {
            appContext.assets.open("textures/particles/$fileName").use { stream ->
                val bmp = BitmapFactory.decodeStream(stream) ?: return null
                TextureResource.create(bmp).also { particleTextures[fileName] = it }
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun loadUiTexture(fileName: String): TextureResource? {
        particleTextures[fileName]?.let { return it }
        return try {
            appContext.assets.open("textures/ui/$fileName").use { stream ->
                val bmp = BitmapFactory.decodeStream(stream) ?: return null
                TextureResource.create(bmp).also { particleTextures[fileName] = it }
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun togglePhotoMode() {
        val next = !photoMode.value
        photoMode.value = next
        propsPanel?.enabled = !next
        bubblePanel?.enabled = !next
        status.value = if (next) "📸 定格圣诞模式：点击画面任意位置恢复界面" else "已恢复互动界面"
    }

    fun exitPhotoMode() {
        if (!photoMode.value) return
        photoMode.value = false
        propsPanel?.enabled = true
        bubblePanel?.enabled = true
        status.value = "已恢复互动界面"
    }

    fun dismissMiracleCard() {
        if (!miracleCardEntity.enabled) return
        miracleCardDismissed = true
        scope.launch {
            animateSmooth(0.35f) { p, _ ->
                miracleCardMat?.setOpacity((1f - p) * 0.96f)
            }
            miracleCardEntity.enabled = false
            miracleCardMat?.setOpacity(0f)
            status.value = "✨ 圣诞贺卡已收起，点击「🌟 奇迹时刻」可再次欣赏"
        }
    }

    private fun highlightHud() {
        hudHighlightUntilMs.value = System.currentTimeMillis() + 3500L
    }

    private fun updateGuideHint() {
        val stars = wishStars.value
        currentGuideHint.value = when {
            !stars[1] -> "第1步：点击下方「红彩球/金铃铛/花环」挂满 3 件装饰"
            !stars[0] -> "第2步：点击「✨ 装灯带」沿螺旋点亮圣诞树"
            !stars[2] -> "第3步：点击「🎁 拆红盒 / 拆金盒」收获彩蛋挂件"
            !stars[3] -> "第4步：点击「🎤 雪人唱歌」听雪人欢唱《Jingle Bells》"
            !stars[4] -> "第5步：同时开启「🎵 音乐」与「❄️ 下雪」召唤奇迹！"
            else -> "🌟 5颗许愿星已集齐！尽情欣赏圣诞奇迹时刻吧！"
        }
    }

    private fun applySceneStageTransform() {
        place(
            sceneStage,
            sceneOffset,
            EulerAngles(yaw = sceneYawDeg),
            Vector3(sceneScale, sceneScale, sceneScale),
        )
    }

    fun moveScene(dx: Float, dy: Float, dz: Float) {
        sceneOffset = Vector3(
            (sceneOffset.x + dx).coerceIn(-2.5f, 2.5f),
            (sceneOffset.y + dy).coerceIn(-0.6f, 0.8f),
            (sceneOffset.z + dz).coerceIn(-3.5f, -0.6f),
        )
        applySceneStageTransform()
        status.value = "📍 场景位置已调整（左右 ${"%+.1f".format(sceneOffset.x)}m，前后 ${"%+.1f".format(sceneOffset.z)}m）"
    }

    fun scaleScene(delta: Float) {
        sceneScale = (sceneScale + delta).coerceIn(0.65f, 1.45f)
        applySceneStageTransform()
        status.value = "🔍 场景缩放已调整为 ${"%.2f".format(sceneScale)}x"
    }

    fun rotateScene(deltaYaw: Float) {
        sceneYawDeg = (sceneYawDeg + deltaYaw + 360f) % 360f
        applySceneStageTransform()
        status.value = "↻ 场景朝向已旋转至 ${sceneYawDeg.toInt()}°"
    }

    fun recenterInFrontOfUser() {
        val camTr = cameraTracker?.components?.get<TransformComponent>()
        val cam = camTr?.position
            ?.takeIf { it.x != 0f || it.y != 0f || it.z != 0f }
            ?: Vector3(0f, 1.35f, 0f)
        val yawDeg = camTr?.eulerAngles?.yaw ?: 0f
        val yawRad = Math.toRadians(yawDeg.toDouble())
        val fx = -sin(yawRad).toFloat()
        val fz = -cos(yawRad).toFloat()
        sceneOffset = Vector3(cam.x + fx * 1.95f, 0f, cam.z + fz * 1.95f)
        sceneYawDeg = Math.toDegrees(atan2((cam.x - sceneOffset.x).toDouble(), (cam.z - sceneOffset.z).toDouble())).toFloat()
        applySceneStageTransform()
        Log.i(TAG, "recenterInFrontOfUser cam=$cam yaw=$yawDeg -> offset=$sceneOffset sceneYaw=$sceneYawDeg")
        status.value = "📍 已把圣诞树和雪人移到你正前方舒服的位置！"
    }

    private fun setPanelChromeVisible(visible: Boolean) {
        panelVisible = visible
        propsAnchor.enabled = true
        propsPanel?.enabled = true
        panelDragBar.enabled = visible
        panelCloseBtn.enabled = visible
        if (!visible) {
            place(propsAnchor, Vector3(0f, -10f, 0f), EulerAngles(), Vector3(0.001f, 0.001f, 0.001f))
        }
    }

    fun summonPanelToFront() {
        val camTr = cameraTracker?.components?.get<TransformComponent>()
        val cam = camTr?.position
            ?.takeIf { it.x != 0f || it.y != 0f || it.z != 0f }
            ?: Vector3(0f, 1.35f, 0f)
        val yawDeg = camTr?.eulerAngles?.yaw ?: 0f
        val yawRad = Math.toRadians(yawDeg.toDouble())
        val fx = -sin(yawRad).toFloat()
        val fz = -cos(yawRad).toFloat()
        val targetPos = Vector3(
            cam.x + fx * 0.65f,
            (cam.y - 0.22f).coerceIn(0.75f, 1.45f),
            cam.z + fz * 0.65f,
        )
        val faceYaw = Math.toDegrees(atan2((cam.x - targetPos.x).toDouble(), (cam.z - targetPos.z).toDouble())).toFloat()
        place(propsAnchor, targetPos, EulerAngles(yaw = faceYaw), Vector3(1.0f, 1.0f, 1.0f))
        photoMode.value = false
        setPanelChromeVisible(true)
        setPanelOpen(true)
        Log.i(TAG, "summonPanelToFront pos=$targetPos yaw=$faceYaw")
        status.value = "📋 控制台已召唤到你正前方！"
    }

    fun hidePanel() {
        lastPanelCloseMs = System.currentTimeMillis()
        setPanelChromeVisible(false)
        status.value = "控制台已关闭（双手同时捏合可重新打开）"
    }

    fun onPanelDragStart() {
        // propsAnchor is already attached directly to root
    }

    fun dragPanelBy(dx: Float, dy: Float, dz: Float) {
        val cur = propsAnchor.components.get<TransformComponent>()?.position ?: return
        val newPos = Vector3(
            cur.x + dx,
            (cur.y + dy).coerceIn(0.55f, 1.85f),
            cur.z + dz,
        )
        val cam = cameraTracker?.components?.get<TransformComponent>()?.position
            ?.takeIf { it.x != 0f || it.y != 0f || it.z != 0f }
            ?: Vector3(0f, 1.35f, 0f)
        val faceYaw = Math.toDegrees(atan2((cam.x - newPos.x).toDouble(), (cam.z - newPos.z).toDouble())).toFloat()
        place(propsAnchor, newPos, EulerAngles(yaw = faceYaw), Vector3(1.0f, 1.0f, 1.0f))
    }

    fun onHostBackgrounded() {
        audioSynth.pauseAllAudio()
        musicBoxRunning.value = false
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
        Log.i(TAG, "onHostBackgrounded: all audio stopped")
    }

    fun playGrandRevealShow() {
        revealJob?.cancel()
        revealJob = scope.launch {
            status.value = "✨ 圣诞奇幻乐园开演！点亮彩灯与礼物…"
            // Clear previous reveal ornaments
            autoRevealOrnaments.forEach { it.removeFromParent() }
            autoRevealOrnaments.clear()
            hung.clear()
            hungIds.clear()
            occupiedSlots.clear()
            ornamentRigs.clear()

            // 1. Attach 2-draw-call bokeh fairy lights GLB (tiny warm LED cores + glow_halo starbursts)
            if (fairyLightsGroupEntity == null) {
                loadModel(FAIRY_LIGHTS_ASSET)?.let { lightsModel ->
                    (treeFoliage ?: tree).addChild(lightsModel)
                    fairyLightsGroupEntity = lightsModel
                    fairyColorGroups = listOfNotNull(
                        lightsModel.findEntity("Bokeh_Gold"),
                        lightsModel.findEntity("Bokeh_Red"),
                        lightsModel.findEntity("Bokeh_Emerald"),
                        lightsModel.findEntity("Bokeh_IceBlue"),
                    )
                }
            }
            fairyLightsGroupEntity?.enabled = true
            lightsInstalled.value = true
            lightsBreathJob?.cancel()
            audioSynth.playPlaceChime(scope)

            // 2. Pop in 20 balanced 360° ornaments (14 shared-mesh PBR glass baubles + 6 lightweight GLBs)
            val revealSlots = ArrayList<Vector3>(20)
            val tiers = listOf(
                Triple(0.44f, 0.59f, 6),
                Triple(0.72f, 0.47f, 6),
                Triple(1.02f, 0.34f, 5),
                Triple(1.28f, 0.21f, 3),
            )
            for ((tierIdx, tier) in tiers.withIndex()) {
                val (ty, tr, count) = tier
                for (j in 0 until count) {
                    val ang = (j.toFloat() / count + tierIdx * 0.12f) * 2f * PI.toFloat()
                    val yJit = ty + ((j % 3) - 1) * 0.030f
                    revealSlots.add(Vector3(tr * cos(ang), yJit, tr * sin(ang)))
                }
            }
            val parentTree = treeFoliage ?: tree
            val baubleMesh = MeshResource.createSphere(0.034f)
            val capMesh = MeshResource.createCylinder(0.012f, 0.012f)
            val capMat = PhysicallyBasedMaterial.create().apply {
                setBaseColor(Color4(0.95f, 0.78f, 0.25f, 1f))
                setMetallic(0.90f)
                setRoughness(0.20f)
            }
            val glassMats = listOf(
                PhysicallyBasedMaterial.create().apply {
                    setBaseColor(Color4(0.86f, 0.08f, 0.10f, 1f))
                    setMetallic(0.55f)
                    setRoughness(0.14f)
                },
                PhysicallyBasedMaterial.create().apply {
                    setBaseColor(Color4(0.96f, 0.76f, 0.22f, 1f))
                    setMetallic(0.88f)
                    setRoughness(0.16f)
                },
                PhysicallyBasedMaterial.create().apply {
                    setBaseColor(Color4(0.10f, 0.58f, 0.24f, 1f))
                    setMetallic(0.55f)
                    setRoughness(0.16f)
                },
                PhysicallyBasedMaterial.create().apply {
                    setBaseColor(Color4(0.82f, 0.90f, 0.98f, 1f))
                    setMetallic(0.92f)
                    setRoughness(0.14f)
                },
            )
            val glbSpecs = listOf(
                DECORATIONS[1], // bells
                HIDDEN_CANDY_CANE_SPEC,
                DECORATIONS[5], // snowflake
                HIDDEN_GINGERBREAD_SPEC,
            )
            val glbIndices = setOf(0, 3, 7, 10, 14, 17)
            val preloadedGlbs = coroutineScope {
                glbIndices.mapIndexed { order, slotIdx ->
                    val spec = glbSpecs[order % glbSpecs.size]
                    slotIdx to async { spec to loadModel(spec.asset) }
                }.associate { (slotIdx, def) -> slotIdx to def.await() }
            }
            for ((idx, slot) in revealSlots.withIndex()) {
                val targetYaw = (atan2(slot.x, slot.z) * 180.0 / PI).toFloat()
                val holder = Entity()
                var kind = "bauble_red"
                var itemScale = (0.85f + (idx % 3) * 0.14f) / TREE_SCALE
                if (idx in glbIndices) {
                    val pair = preloadedGlbs[idx]
                    val loaded = pair?.second ?: continue
                    val spec = pair.first
                    kind = spec.id
                    itemScale = spec.scale / TREE_SCALE
                    holder.addChild(loaded)
                    place(holder, slot, EulerAngles(yaw = targetYaw), Vector3(itemScale, itemScale, itemScale))
                } else {
                    val bMat = glassMats[idx % glassMats.size]
                    val sphere = Entity()
                    sphere.components.set(ModelComponent(baubleMesh, bMat))
                    val cap = Entity()
                    place(cap, Vector3(0f, 0.036f, 0f))
                    cap.components.set(ModelComponent(capMesh, capMat))
                    holder.addChild(sphere)
                    holder.addChild(cap)
                    place(holder, slot, EulerAngles(yaw = targetYaw), Vector3(itemScale, itemScale, itemScale))
                }
                parentTree.addChild(holder)
                autoRevealOrnaments.add(holder)
                ornamentRigs.add(
                    OrnamentRig(
                        entity = holder,
                        kind = kind,
                        basePos = slot,
                        baseScale = itemScale,
                        baseYaw = targetYaw,
                        phaseOffset = idx * 0.72f,
                    ),
                )
                if (idx % 5 == 0) {
                    audioSynth.playPlaceChime(scope)
                }
                delay(40)
            }

            // 3. Crown the tree with the glowing Tree-Top Star + God Rays + Stardust fountain
            val starLoaded = loadModel(DECORATIONS[4].asset)
            if (starLoaded != null) {
                val starHolder = Entity()
                starHolder.addChild(starLoaded)
                val starScale = DECORATIONS[4].scale / TREE_SCALE
                place(starHolder, TREE_TOP, EulerAngles(), Vector3(0.1f, 0.1f, 0.1f))
                parentTree.addChild(starHolder)
                autoRevealOrnaments.add(starHolder)
                starEntity = starHolder
                animateSmooth(0.45f) { p, _ ->
                    val s = starScale * (0.2f + 0.95f * sin(p * PI * 0.65).toFloat())
                    starHolder.components.get<TransformComponent>()?.scaleVector = Vector3(s, s, s)
                }
                place(starHolder, TREE_TOP, EulerAngles(), Vector3(starScale, starScale, starScale))
            }
            audioSynth.playMiracleChime(scope)
            triggerTreeRustle()
            miracleGodRaysGroup?.enabled = true
            miracleRayMats.forEach { it.setOpacity(0.16f) }
            miracleStardustEmitter?.components?.get<ParticleComponent>()?.isEmitting = true
            fireflyEmitter?.components?.get<ParticleComponent>()?.isEmitting = true
            wishStars.value = List(5) { true }
            wishCount.value = 5
            isCompleted.value = true
            cheerForGift()
            status.value = "🌟 圣诞奇幻乐园已全部点亮！小火车、驯鹿与小精灵正在巡游中 ✨"
        }
    }

    fun decorateQuickBatch() = playGrandRevealShow()

    fun setNightTownMode(enabled: Boolean) {
        nightTownMode.value = enabled
        nightTownDome?.enabled = enabled
        if (enabled) {
            keyLightEntity?.components?.get<DirectionalLightComponent>()?.apply {
                color = Color4(0.58f, 0.70f, 1.0f, 1f)
                intensity = 560f
            }
            treeCoreLightEntity?.components?.get<PointLightComponent>()?.intensity = 1380f
            miracleStardustEmitter?.components?.get<ParticleComponent>()?.isEmitting = true
            if (!miracleCardDismissed) {
                miracleCardEntity.enabled = true
                scope.launch {
                    animateSmooth(0.55f) { p, _ ->
                        if (!nightTownMode.value || miracleCardDismissed) return@animateSmooth
                        val ease = 1f - (1f - p) * (1f - p)
                        miracleCardMat?.setOpacity(0.96f * ease)
                        val sc = 0.85f + 0.15f * ease
                        miracleCardEntity.components.get<TransformComponent>()?.scaleVector = Vector3(sc, sc, sc)
                    }
                }
            }
            status.value = "🌃 已进入黑夜圣诞小镇！向天空挥手可随时切回 MR"
            showBlessing("🌃 欢迎来到黑夜中的圣诞小镇！向天空挥手切回 MR ✨")
        } else {
            keyLightEntity?.components?.get<DirectionalLightComponent>()?.apply {
                color = Color4(1.0f, 0.90f, 0.76f, 1f)
                intensity = 1380f
            }
            treeCoreLightEntity?.components?.get<PointLightComponent>()?.intensity = 980f
            if (!miracleActive.value) {
                miracleStardustEmitter?.components?.get<ParticleComponent>()?.isEmitting = false
            }
            miracleCardEntity.enabled = false
            miracleCardMat?.setOpacity(0f)
            status.value = "🏠 已回到 MR 圣诞客厅！向天空挥手可进入圣诞小镇"
            showBlessing("🏠 已切换回 MR 客厅模式！向天空挥手进入圣诞小镇 🎄")
        }
    }

    fun toggleNightTownMode() = setNightTownMode(!nightTownMode.value)

    private fun revealGiftEntities() {
        treeSkirtEntity?.enabled = true
        giftClusterEntities.forEach { it.enabled = true }
        crate.enabled = true
        goldGift.enabled = true
    }

    private fun playLoopedAnimation(root: Entity, model: Entity, label: String): Boolean {
        val candidates = listOfNotNull(
            model,
            root,
            model.findEntity("Reindeer_Armature"),
            model.findEntity("Elf_Armature"),
            model.findEntity("Ginger_Armature"),
            model.findEntity("${label}_Armature"),
        )
        val target = candidates.firstOrNull { it.getAnimationResources().isNotEmpty() }
        if (target == null) {
            Log.w(TAG, "playLoopedAnimation($label): no AnimationResource found")
            return false
        }
        val anim = target.getAnimationResources().first()
        target.playAnimation(anim.repeat(100000))
        Log.i(TAG, "playLoopedAnimation($label): started anim=${anim.getName()}")
        return true
    }

    private fun revealRunnerCast() {
        trainTrackEntity?.enabled = true
        toyTrainEntity?.enabled = true
        reindeerRigs.forEach {
            it.root.enabled = true
            playLoopedAnimation(it.root, it.model, "reindeer")
        }
        elfRigs.forEach {
            it.root.enabled = true
            playLoopedAnimation(it.root, it.model, "elf")
        }
        gingerbreadRigs.forEach {
            it.root.enabled = true
            playLoopedAnimation(it.root, it.model, "gingerbread")
        }
    }

    fun advanceMagicStage() {
        val next = (magicStage.value + 1).coerceAtMost(5)
        if (next == magicStage.value && next >= 5) {
            toggleNightTownMode()
            return
        }
        magicStage.value = next
        if (next >= 1 && showWaveGuide.value) {
            showWaveGuide.value = false
            bubbleAnchor.enabled = false
        }
        when (next) {
            1 -> {
                singFunnyJingleBells()
                status.value = "⛄ 魔法 1/5：雪人管家开唱啦！再挥手装饰圣诞树"
                showBlessing("⛄ 雪人管家开唱啦！再挥挥手装饰圣诞树 🎄")
            }
            2 -> {
                setMusicBoxRunning(true)
                playGrandRevealShow()
                status.value = "🎄 魔法 2/5：圣诞树装饰点亮并播放音乐！再挥手变出礼物"
                showBlessing("🎄 圣诞树华丽点亮！再挥挥手变出圣诞礼物 🎁")
            }
            3 -> {
                revealGiftEntities()
                audioSynth.playPlaceChime(scope)
                status.value = "🎁 魔法 3/5：丝绒树裙与礼物登场！再挥手召唤小伙伴们"
                showBlessing("🎁 豪华圣诞礼物登场！再挥挥手召唤小伙伴 🦌")
            }
            4 -> {
                revealRunnerCast()
                audioSynth.playPlaceChime(scope)
                status.value = "🚂 魔法 4/5：小火车与小伙伴们满地撒欢啦！向天空挥手进小镇"
                showBlessing("🚂 小驯鹿、小精灵和姜饼人来啦！向天空挥手进入圣诞小镇 🌃")
            }
            5 -> {
                setWeatherEnabled(true)
                setNightTownMode(true)
                audioSynth.playMiracleChime(scope)
                status.value = "🌃 魔法 5/5：进入黑夜圣诞小镇！向天空挥手可来回切换 MR"
            }
        }
    }

    private fun earnWishStar(index: Int, reason: String) {
        if (index !in 0..4) return
        highlightHud()
        val current = wishStars.value
        if (current[index]) return
        val updated = current.toMutableList().apply { set(index, true) }
        wishStars.value = updated
        val count = updated.count { it }
        wishCount.value = count
        updateGuideHint()
        status.value = "$reason（许愿星 $count/5 ⭐）"
        if (count >= 5 && !miracleActive.value) {
            triggerChristmasMiracle()
        }
    }

    private fun checkComboWishStar() {
        if (musicBoxRunning.value && weatherEnabled.value) {
            earnWishStar(4, "🎵❄️ 音乐盒与飘雪共振")
        }
    }

    fun triggerChristmasMiracle() {
        miracleActive.value = true
        highlightHud()
        if (!lightsInstalled.value) {
            installFairyLights()
        }
        // Softly dim main directional key light so tree, card & stardust glow
        keyLightEntity?.components?.get<DirectionalLightComponent>()?.intensity = 580f
        miracleStardustEmitter?.components?.get<ParticleComponent>()?.isEmitting = true
        audioSynth.playMiracleChime(scope)
        audioSynth.playMiracleChorus(scope)
        if (!musicBoxRunning.value) {
            musicBoxRunning.value = true
        }
        snowmanState.value = SnowmanState.CHEER
        showBlessing("✨ 圣诞奇迹时刻降临！许愿星满格，祝你圣诞快乐！🎄🌟")
        speakBlessing("圣诞奇迹时刻到啦！许愿星全部点亮，祝你圣诞快乐！")
        scope.launch {
            performAction(SnowmanAction.SWAY)
            if (miracleActive.value) snowmanState.value = SnowmanState.CHEER
        }
        miracleJob?.cancel()
        miracleJob = scope.launch {
            // 2 rounds of bottom-to-top warm-gold chase waves across all 44 bulbs
            repeat(2) {
                animateSmooth(1.35f) { p, _ ->
                    val wavePos = p * 1.15f
                    val total = (fairyRigs.size - 1).coerceAtLeast(1)
                    fairyRigs.forEachIndexed { idx, rig ->
                        val tNorm = idx.toFloat() / total
                        val boost = (1f - kotlin.math.abs(tNorm - wavePos) * 6f).coerceIn(0f, 1f)
                        val sc = rig.baseScale * (1f + 0.65f * boost)
                        rig.bulb.components.get<TransformComponent>()?.scaleVector = Vector3(sc, sc, sc)
                        rig.halo?.components?.get<TransformComponent>()?.scaleVector = Vector3(sc * 1.15f, sc * 1.15f, sc * 1.15f)
                        rig.haloMat?.setOpacity(0.22f + 0.55f * boost)
                    }
                }
            }
            // Fade in 3D gold-foil greeting card in front of tree + volumetric God Rays
            miracleCardEntity.enabled = true
            miracleGodRaysGroup?.enabled = true
            animateSmooth(0.65f) { p, _ ->
                val ease = 1f - (1f - p) * (1f - p)
                miracleCardMat?.setOpacity(0.96f * ease)
                miracleRayMats.forEach { it.setOpacity(0.20f * ease) }
                val sc = 0.84f + 0.16f * ease
                miracleCardEntity.components.get<TransformComponent>()?.scaleVector = Vector3(sc, sc, sc)
            }
            var t = 0f
            var lastNs = System.nanoTime()
            while (isActive && miracleActive.value) {
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = now
                t += dt
                val beat = 0.5f + 0.5f * sin(t * 5.2f)
                fairyRigs.forEachIndexed { idx, rig ->
                    val phase = 0.5f + 0.5f * sin(t * 5.2f + idx * 0.45f)
                    val sc = rig.baseScale * (0.90f + 0.55f * phase)
                    rig.halo?.components?.get<TransformComponent>()?.scaleVector = Vector3(sc, sc, sc)
                    rig.haloMat?.setOpacity(0.28f + 0.36f * phase)
                }
                starEntity?.components?.get<TransformComponent>()?.let { tc ->
                    val s = 0.95f * (1f + 0.14f * beat)
                    tc.scaleVector = Vector3(s, s, s)
                }
                miracleGodRaysGroup?.components?.get<TransformComponent>()?.eulerAngles =
                    EulerAngles(yaw = (t * 14f) % 360f)
                miracleRayMats.forEachIndexed { idx, rMat ->
                    rMat.setOpacity(0.14f + 0.05f * sin(t * 2.2f + idx))
                }
                if (miracleCardEntity.enabled) {
                    val bobY = 1.32f + 0.022f * sin(t * 1.8f)
                    miracleCardEntity.components.get<TransformComponent>()?.setPosition(Vector3(0f, bobY, 1.38f))
                }
                delay(40)
            }
        }
    }

    // ---- Attachment wiring ----
    fun attachPropsPanel(panel: Entity) {
        propsPanel = panel
        propsAnchor.addChild(panel)
        panel.enabled = true
        panel.components.set(AccessibilityComponent(label = "圣诞道具栏", value = "待命"))
        if (!panelVisible && !showcaseMode) {
            setPanelChromeVisible(false)
        }
    }

    fun attachBubblePanel(panel: Entity) {
        bubblePanel = panel
        bubbleAnchor.addChild(panel)
        panel.enabled = true
        panel.components.set(AccessibilityComponent(label = "雪人祝福", value = blessing.value))
    }

    fun togglePanel() {
        val now = System.currentTimeMillis()
        if (now - lastActionTapMs < 220L) return
        lastActionTapMs = now
        setPanelOpen(!panelOpen.value)
    }

    /** Panel visibility is controlled ONLY by [summonPanelToFront] (both-hands pinch) and [hidePanel]. */
    fun setPanelOpen(@Suppress("UNUSED_PARAMETER") open: Boolean) {
        panelOpen.value = true
    }

    fun toggleFairyLights() {
        if (lightsInstalled.value) {
            uninstallFairyLights()
        } else {
            installFairyLights()
        }
    }

    fun installFairyLights() {
        if (lightsInstalled.value) return
        lightsInstalled.value = true
        lightsInstallJob?.cancel()
        lightsInstallJob = scope.launch {
            if (fairyLightsGroupEntity == null) {
                loadModel(FAIRY_LIGHTS_ASSET)?.let { lightsModel ->
                    (treeFoliage ?: tree).addChild(lightsModel)
                    fairyLightsGroupEntity = lightsModel
                    fairyColorGroups = listOfNotNull(
                        lightsModel.findEntity("Bokeh_Gold"),
                        lightsModel.findEntity("Bokeh_Red"),
                        lightsModel.findEntity("Bokeh_Emerald"),
                        lightsModel.findEntity("Bokeh_IceBlue"),
                    )
                }
            }
            fairyLightsGroupEntity?.enabled = true
            audioSynth.playPlaceChime(scope)
            musicGuideRing?.enabled = false
            earnWishStar(0, "✨ 完成暖金星芒灯带铺设")
        }
    }

    private fun uninstallFairyLights() {
        lightsInstalled.value = false
        lightsInstallJob?.cancel()
        lightsBreathJob?.cancel()
        lightRippleJob?.cancel()
        fairyLightsGroupEntity?.enabled = false
        status.value = "已收起螺旋灯带"
    }

    private fun startFairyLightsBreathing() {
        lightsBreathJob?.cancel()
        lightsBreathJob = scope.launch {
            var t = 0f
            var lastNs = System.nanoTime()
            while (isActive && lightsInstalled.value) {
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = now
                t += dt
                val colorful = lightsColorful.value
                val musicOn = musicBoxRunning.value
                val beatHz = if (musicOn) 2.0f else 2.2f
                val chaseStep = (t * beatHz).toInt() % 3
                val beatPulse = if (musicOn) 0.18f * (0.5f + 0.5f * sin(t * beatHz * 2f * PI.toFloat())) else 0f
                // Only 8 shared materials updated at 10Hz => near-zero CPU/JNI overhead!
                fairyPaletteMats.forEachIndexed { idx, mat ->
                    val base = if (colorful) FAIRY_PALETTE[idx % FAIRY_PALETTE.size] else Color4(1.0f, 0.85f, 0.48f, 1f)
                    val wave = 0.5f + 0.5f * sin(t * (2.4f + idx * 0.35f) + idx * 0.85f)
                    val dim = if (colorful) {
                        val chase = if (idx % 3 == chaseStep) 0.32f else 0f
                        (0.24f + 0.56f * wave * wave + chase + beatPulse).coerceIn(0.18f, 1f)
                    } else {
                        (0.72f + 0.28f * wave + beatPulse).coerceIn(0.2f, 1f)
                    }
                    mat.setBaseColor(
                        Color4(
                            (base.red * dim).coerceIn(0f, 1f),
                            (base.green * dim).coerceIn(0f, 1f),
                            (base.blue * dim).coerceIn(0f, 1f),
                            1f,
                        ),
                    )
                }
                delay(100)
            }
        }
    }

    private var fairyLightsPrepared = false

    /** Fairy-light entities (56 bulbs + wires) are built lazily on first install to keep app start-up light. */
    private fun ensureFairyLightsPrepared() {
        if (fairyLightsPrepared) return
        fairyLightsPrepared = true
        prepareSpiralFairyLights()
    }

    fun toggleLightColorMode() {
        lightsColorful.value = !lightsColorful.value
        applyLightPalette()
        status.value = if (lightsColorful.value) "🌈 已切换为五颜六色闪烁彩灯" else "🕯️ 已切换为温暖金光灯带"
    }

    private fun applyLightPalette() {
        val colorful = lightsColorful.value
        fairyPaletteMats.forEachIndexed { idx, mat ->
            val c = if (colorful) FAIRY_PALETTE[idx % FAIRY_PALETTE.size] else Color4(1.0f, 0.85f, 0.48f, 1f)
            mat.setBaseColor(c)
        }
    }

    fun toggleMusicBox() = setMusicBoxRunning(!musicBoxRunning.value)

    fun setMusicBoxRunning(enabled: Boolean) {
        musicBoxRunning.value = enabled
        musicBoxKnob.components.get<TransformComponent>()?.setPosition(
            Vector3(0f, if (enabled) 0.030f else 0.036f, 0f),
        )
        if (enabled) {
            musicGuideRing?.enabled = false
            waveHintIcon?.enabled = false
            audioSynth.playMusicBoxLoop(scope)
            reactCurious("哇，音乐盒转起来啦！")
            status.value = "🎵 音乐盒已开启：《Jingle Bells》伴随圣诞树旋转"
            checkComboWishStar()
        } else {
            audioSynth.stopMusicBox()
            status.value = "音乐盒已关闭，圣诞树平滑减速停止"
        }
    }

    fun toggleWeather() = setWeatherEnabled(!weatherEnabled.value)

    fun setWeatherEnabled(enabled: Boolean) {
        weatherEnabled.value = enabled
        snowEmitter?.components?.get<ParticleComponent>()?.isEmitting = enabled
        snowFarEmitter?.components?.get<ParticleComponent>()?.isEmitting = enabled
        if (enabled) {
            status.value = "❄️ 已开启纯净室内飘雪：双层雪花结晶微粒轻柔飘落"
            checkComboWishStar()
        } else {
            status.value = "☀️ 已切换为晴朗室内模式"
        }
    }

    // ---- Decoration lifecycle ----
    fun takeDecoration(spec: DecorationSpec, hangImmediately: Boolean = directHangMode.value) {
        scope.launch {
            val holder = Entity()
            val slotX = -1.26f + (spawnIndex++ % 3) * 0.14f
            val spawnPos = if (hangImmediately) {
                Vector3(slotX, 0.24f, 1.52f)
            } else {
                Vector3(-0.32f, 1.08f, 2.20f)
            }
            place(holder, spawnPos)
            sceneStage.addChild(holder)

            loadModel(spec.asset)?.let(holder::addChild)

            val scaledBounds = spec.bounds * spec.scale
            val collisionShape = ShapeResource.createBox(scaledBounds)
                .offsetByTranslation(Vector3(0f, scaledBounds.y / 2f, 0f))
            holder.components.set(
                CollisionComponent(
                    collisionShape = listOf(collisionShape),
                    physicsMaterial = PhysicsMaterialResource(),
                ),
            )
            holder.components.set(InteractableComponent())
            holder.components.set(HoverEffectComponent())
            decorations[holder] = spec
            if (hangImmediately) {
                hangOnTree(holder)
            } else {
                audioSynth.playPlaceChime(scope)
                status.value = "已从收纳托盘取出${spec.label}：拖向树冠即可出现磁吸预览 ✨"
            }
        }
    }

    fun hangLastDecoration() {
        val target = decorations.keys.firstOrNull { !hung.contains(it) }
        if (target == null) {
            status.value = "没有待悬挂的装饰了"
            return
        }
        hangOnTree(target)
    }

    fun decorateTree() {
        DECORATIONS.forEach { takeDecoration(it, hangImmediately = true) }
    }

    fun isDecoration(entity: Entity?): Boolean = entity != null && decorations.containsKey(entity)

    private fun rootToTreeLocal(rootPos: Vector3): Vector3 {
        val rel = rootPos - TREE_POSITION
        val yawRad = (-treeYawDeg * PI / 180.0).toFloat()
        val c = cos(yawRad)
        val s = sin(yawRad)
        val rx = rel.x * c + rel.z * s
        val rz = -rel.x * s + rel.z * c
        return Vector3(rx / TREE_SCALE, rel.y / TREE_SCALE, rz / TREE_SCALE)
    }

    private fun treeLocalToRoot(localPos: Vector3): Vector3 {
        val sx = localPos.x * TREE_SCALE
        val sy = localPos.y * TREE_SCALE
        val sz = localPos.z * TREE_SCALE
        val yawRad = (treeYawDeg * PI / 180.0).toFloat()
        val c = cos(yawRad)
        val s = sin(yawRad)
        val wx = sx * c + sz * s
        val wz = -sx * s + sz * c
        return TREE_POSITION + Vector3(wx, sy, wz)
    }

    private fun findNearestFreeSlot(localPos: Vector3, maxDist: Float = 0.45f): Pair<Int, Vector3>? {
        var bestIdx = -1
        var bestDist = maxDist
        for (i in slots.indices) {
            if (occupiedSlots.containsKey(i)) continue
            val s = slots[i]
            val dx = localPos.x - s.x
            val dy = localPos.y - s.y
            val dz = localPos.z - s.z
            val d = sqrt(dx * dx + dy * dy + dz * dz)
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
            }
        }
        return if (bestIdx >= 0) bestIdx to slots[bestIdx] else null
    }

    // ---- Drag feedback (re-grab, magnetic preview, smooth lock-in / fall) ----
    fun onDragStart(target: Entity) {
        if (!decorations.containsKey(target)) return
        val spec = decorations[target] ?: return
        dragAccumulatedDist = 0f
        lastSnappedSlotIdx = -1
        if (hung.contains(target)) {
            val localPos = target.components.get<TransformComponent>()?.position ?: Vector3.ZERO
            val rootPos = treeLocalToRoot(localPos)
            target.removeFromParent()
            root.addChild(target)
            place(target, rootPos, EulerAngles(), Vector3(spec.scale, spec.scale, spec.scale))
            hung.remove(target)
            ornamentRigs.removeAll { it.entity == target }
            val keyToRemove = occupiedSlots.entries.firstOrNull { it.value == target }?.key
            if (keyToRemove != null) occupiedSlots.remove(keyToRemove)
            status.value = "已重新抓起${spec.label}，可调整到其他树枝挂点"
        }
    }

    fun dragBy(target: Entity, dx: Float, dy: Float, dz: Float) {
        if (!decorations.containsKey(target)) return
        val spec = decorations[target] ?: return
        val transform = target.components.get<TransformComponent>() ?: return
        val position = transform.position
        val nextPos = Vector3(
            (position.x + dx).coerceIn(-2.2f, 2.2f),
            (position.y - dy).coerceIn(0f, 2.4f),
            (position.z + dz).coerceIn(0.35f, 2.2f),
        )
        transform.setPosition(nextPos)
        dragAccumulatedDist += sqrt(dx * dx + dy * dy + dz * dz)

        if (!spec.isGroundItem && dragAccumulatedDist >= 0.018f) {
            val localPos = rootToTreeLocal(nextPos)
            val radius = if (lastSnappedSlotIdx >= 0) 0.50f else 0.42f
            val match = findNearestFreeSlot(localPos, maxDist = radius)
            if (match != null) {
                val (slotIdx, slotPos) = match
                lastSnappedSlotIdx = slotIdx
                val yaw = (atan2(slotPos.x, slotPos.z) * 180.0 / PI).toFloat()
                snapPreviewEntity?.enabled = true
                snapPreviewEntity?.components?.get<TransformComponent>()?.apply {
                    setPosition(slotPos)
                    eulerAngles = EulerAngles(yaw = yaw)
                }
                status.value = "靠近挂点 ✨ 松手即可磁吸挂上${spec.label}"
            } else {
                lastSnappedSlotIdx = -1
                snapPreviewEntity?.enabled = false
            }
        }
    }

    fun finishDrag(target: Entity) {
        if (!decorations.containsKey(target)) return
        snapPreviewEntity?.enabled = false
        val didMoveEnough = dragAccumulatedDist >= 0.018f
        dragAccumulatedDist = 0f
        lastSnappedSlotIdx = -1

        val spec = decorations[target] ?: return
        val position = target.components.get<TransformComponent>()?.position ?: return
        if (spec.isGroundItem) {
            scope.launch {
                val startY = position.y
                animateSmooth(0.26f) { p, _ ->
                    val y = startY * (1f - p * p)
                    target.components.get<TransformComponent>()?.setPosition(Vector3(position.x, y, position.z))
                }
                place(target, Vector3(position.x, 0f, position.z))
                audioSynth.playPlaceChime(scope)
                status.value = "${spec.label}已平稳落回地面 ✨"
            }
            return
        }

        val localPos = rootToTreeLocal(position)
        val match = if (didMoveEnough) findNearestFreeSlot(localPos, maxDist = 0.48f) else null
        if (match != null) {
            hangOnTree(target, explicitSlot = match, startRootPos = position)
        } else {
            scope.launch {
                val startY = position.y
                animateSmooth(0.30f) { p, _ ->
                    val y = startY * (1f - p * p)
                    target.components.get<TransformComponent>()?.setPosition(Vector3(position.x, y, position.z))
                }
                place(target, Vector3(position.x, 0f, position.z))
                status.value = "${spec.label}超出磁吸范围，已自然落回地面"
            }
        }
    }

    // ---- Snowman & Gift interactions ----
    fun greet() {
        snowmanState.value = SnowmanState.GREET
        audioSynth.playMagicIntro(scope)
        val welcomeMsg = "嗨！欢迎来到圣诞客厅～双手同时捏合就能呼出控制台，一起布置圣诞树吧！🎄✨"
        showBlessing(welcomeMsg)
        if (ttsReady) {
            tts?.speak(welcomeMsg, TextToSpeech.QUEUE_FLUSH, null, "xmas-welcome")
        }
        scope.launch {
            performAction(SnowmanAction.WAVE)
            if (false && snowmanHead != null) {
                // Zero-UI guidance: briefly glance toward the wooden storage tray
                actionMutex.withLock {
                    animateSmooth(1.45f) { _, env ->
                        setJointDelta("Head", pitch = 10f * env, yaw = -34f * env)
                    }
                    resetSnowmanJoints()
                }
            }
            snowmanState.value = SnowmanState.IDLE
        }
    }

    fun reactCurious(text: String) {
        if (actionMutex.isLocked) return
        snowmanState.value = SnowmanState.CURIOUS
        speakBlessing(text)
        scope.launch {
            performAction(SnowmanAction.NOD)
            snowmanState.value = SnowmanState.IDLE
        }
    }

    fun cheerForGift() {
        snowmanState.value = SnowmanState.CHEER
        speakBlessing("哇！拆开圣诞礼物啦，里面闪闪发光！🎁✨")
        scope.launch {
            performAction(SnowmanAction.SWAY)
            snowmanState.value = SnowmanState.IDLE
        }
    }

    fun unboxGift(target: Entity, isRed: Boolean) {
        audioSynth.playGiftUnboxChime(scope)
        status.value = if (isRed) "🎁 打开了红礼盒！暖金星光涌出 ✨" else "🎁 打开了金礼盒！圣诞惊喜点亮树灯 ✨"
        triggerTreeLightRipple()
        cheerForGift()

        val basePos = target.components.get<TransformComponent>()?.position ?: return
        val baseYaw = target.components.get<TransformComponent>()?.eulerAngles?.yaw ?: 0f

        // Burst of warm-gold star particles from the gift box
        val burst = Entity()
        place(burst, basePos + Vector3(0f, 0.28f, 0f))
        burst.components.set(
            ParticleComponent().apply {
                isEmitting = true
                isLoop = false
                emitterShape = ParticleEmitterShape(
                    type = ParticleEmitterShapeType.SPHERE,
                    size = Vector3(0.18f, 0.10f, 0.18f),
                    emissionLocation = ParticleEmissionLocation.VOLUME,
                    vertexCount = Int3(3, 2, 3),
                    emissionSpace = ParticleEmissionSpace.WORLD,
                    emissionDirection = Vector3(0f, 1f, 0f),
                    radialSpan = 360f,
                    torusInnerRadius = 0f,
                )
                birthRateFull = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.CONSTANT, 75f)
                mainSimulation.apply {
                    startColor = ParticleColorVaryingProperty(
                        ParticleVaryingPropertyType.RANDOM,
                        Color4(1.0f, 0.85f, 0.35f, 1f),
                        Color4(1.0f, 0.98f, 0.72f, 1f),
                    )
                    startSize = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 0.014f, 0.032f)
                    startSpeed = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 0.55f, 1.15f)
                    lifetime = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 0.9f, 1.5f)
                    isMotionEnabled = true
                    acceleration = Vector3(0f, -0.45f, 0f)
                    material.apply {
                        materialType = ParticleMaterialType.DEFAULT_UNLIT
                        blendingMode = ParticleBlendingMode.ADDITIVE
                        loadParticleTexture("stardust_gold.png")?.let { baseColorMap = it }
                    }
                }
            },
        )
        root.addChild(burst)
        spawnUnboxLightPillar(basePos)
        earnWishStar(2, "🎁 拆开圣诞惊喜礼盒")

        if (isRed) {
            val allPool = DECORATIONS.filter { !it.isGroundItem }
            val spec = allPool[(redGiftUnboxCount * 3) % allPool.size]
            redGiftUnboxCount++
            spawnUnboxingEasterEgg(spec, basePos, traySlotIndex = redGiftUnboxCount % 3)
        } else {
            val allPool = DECORATIONS.filter { !it.isGroundItem }
            val spec = allPool[(goldGiftUnboxCount * 3 + 1) % allPool.size]
            goldGiftUnboxCount++
            spawnUnboxingEasterEgg(spec, basePos, traySlotIndex = (goldGiftUnboxCount + 1) % 3)
        }

        unboxJob?.cancel()
        unboxJob = scope.launch {
            try {
                animateSmooth(1.25f) { p, env ->
                    val pop = sin(p * PI).toFloat()
                    val lidWobble = sin(p * 4f * PI).toFloat() * env
                    val sx = 1f + 0.08f * lidWobble
                    val sy = 1f + 0.16f * pop
                    target.components.get<TransformComponent>()?.apply {
                        setPosition(basePos + Vector3(0f, 0.11f * pop, 0f))
                        eulerAngles = EulerAngles(pitch = 9f * lidWobble, yaw = baseYaw + 12f * env, roll = 7f * lidWobble)
                        scaleVector = Vector3(sx, sy, sx)
                    }
                }
            } finally {
                target.components.get<TransformComponent>()?.apply {
                    setPosition(basePos)
                    eulerAngles = EulerAngles(yaw = baseYaw)
                    scaleVector = Vector3(1f, 1f, 1f)
                }
                delay(1600)
                burst.enabled = false
                burst.removeFromParent()
            }
        }
    }

    fun onOrnamentTapped(entity: Entity): Boolean {
        val rig = ornamentRigs.firstOrNull { it.entity == entity } ?: return false
        when (rig.kind) {
            "bells" -> {
                rig.vel += 42f
                audioSynth.playBellRing(scope)
                status.value = "🔔 金铃铛清脆作响，随风摆动！"
            }
            "bauble" -> {
                rig.vel += 36f
                audioSynth.playPlaceChime(scope)
                status.value = "✨ 红金彩球轻轻晃动起来"
            }
            "stocking" -> {
                rig.vel += 30f
                audioSynth.playPlaceChime(scope)
                status.value = "🧦 圣诞袜鼓鼓囊囊地弹了一下！"
            }
            "wreath" -> {
                rig.vel += 26f
                audioSynth.playTreeRustle(scope)
                status.value = "🌿 松枝花环沙沙轻颤"
            }
            "star" -> {
                triggerTreeLightRipple()
                audioSynth.playPlaceChime(scope)
                status.value = "⭐ 树顶星闪耀出温暖光芒！"
            }
        }
        return true
    }

    fun singFunnyJingleBells() {
        scope.launch {
            actionMutex.withLock {
                snowmanState.value = SnowmanState.SING_FUNNY
                actionLabel.value = "正在欢唱《Jingle Bells》"
                snowman.components.get<AccessibilityComponent>()?.value = "正在欢唱"
                showBlessing("叮叮当～叮叮当～铃儿响叮当！🎵")
                audioSynth.playFunnySingingJingleBells(scope)
                try {
                    if (snowmanTorso != null || snowmanHead != null) {
                        animateSmooth(16.0f) { p, env ->
                            val beat = sin(p * 32f * 2f * PI).toFloat() * env
                            val halfBeat = sin(p * 16f * 2f * PI).toFloat() * env
                            setJointDelta("Body", pitch = 3.0f * beat, roll = 5.5f * halfBeat)
                            setJointDelta("Head", pitch = 10f * beat, yaw = 10f * halfBeat, roll = 6f * halfBeat)
                            setJointDelta("Arm_L", pitch = -14f * env, roll = 28f * env + 18f * beat)
                            setJointDelta("Arm_R", pitch = -14f * env, roll = -28f * env - 18f * beat)
                        }
                    }
                    earnWishStar(3, "⛄ 雪人欢唱完《Jingle Bells》")
                } finally {
                    resetSnowmanJoints()
                    setSnowmanPose()
                    snowmanState.value = SnowmanState.IDLE
                    actionLabel.value = "刚唱完圣诞歌"
                    snowman.components.get<AccessibilityComponent>()?.value = "刚唱完圣诞歌"
                    earnWishStar(3, "⛄ 雪人欢唱完《Jingle Bells》")
                }
            }
        }
    }

    private fun spawnUnboxingEasterEgg(spec: DecorationSpec, fromPos: Vector3, traySlotIndex: Int) {
        scope.launch {
            val holder = Entity()
            val startPos = fromPos + Vector3(0f, 0.30f, 0f)
            val destPos = Vector3(fromPos.x + (traySlotIndex - 1) * 0.24f, 0.10f, fromPos.z + 0.42f)
            place(holder, startPos, scale = Vector3(0.4f, 0.4f, 0.4f))
            sceneStage.addChild(holder)
            loadModel(spec.asset)?.let(holder::addChild)

            val scaledBounds = spec.bounds * spec.scale
            val collisionShape = ShapeResource.createBox(scaledBounds)
                .offsetByTranslation(Vector3(0f, scaledBounds.y / 2f, 0f))
            holder.components.set(
                CollisionComponent(
                    collisionShape = listOf(collisionShape),
                    physicsMaterial = PhysicsMaterialResource(),
                ),
            )
            holder.components.set(InteractableComponent())
            holder.components.set(HoverEffectComponent())
            decorations[holder] = spec

            animateSmooth(0.75f) { p, _ ->
                val arcY = sin(p * PI).toFloat() * 0.35f
                val cur = Vector3(
                    startPos.x + (destPos.x - startPos.x) * p,
                    startPos.y + (destPos.y - startPos.y) * p + arcY,
                    startPos.z + (destPos.z - startPos.z) * p,
                )
                val sc = 0.4f + 0.6f * p
                place(holder, cur, EulerAngles(yaw = 360f * p), Vector3(sc, sc, sc))
            }
            place(holder, destPos)
            audioSynth.playPlaceChime(scope)
            status.value = "🎁 惊喜彩蛋！${spec.label}掉在礼盒前面了，抓起来挂到圣诞树上吧 ✨"
        }
    }

    fun performRandomPresentation() {
        snowmanState.value = SnowmanState.GREET
        performRandomBlessing()
        scope.launch {
            performAction(SnowmanAction.entries.random(Random.Default))
            snowmanState.value = SnowmanState.IDLE
        }
    }

    // ---- Lifecycle ----
    fun close() {
        if (ChristmasWorldHolder.activeWorld.value === this) {
            ChristmasWorldHolder.activeWorld.value = null
        }
        try {
            handProvider?.stop()
        } catch (_: Throwable) {
        }
        handProvider = null
        audioSynth.close()
        scope.coroutineContext[Job]?.cancel()
        snowEmitter?.enabled = false
        snowFarEmitter?.enabled = false
        miracleStardustEmitter?.enabled = false
        starEmitter?.enabled = false
        fairyLightJob?.cancel()
        fairyLightEntity?.enabled = false
        completedCelebrationJob?.cancel()
        treeRustleJob?.cancel()
        lightRippleJob?.cancel()
        lightsInstallJob?.cancel()
        lightsBreathJob?.cancel()
        miracleJob?.cancel()
        trayLidJob?.cancel()
        unboxJob?.cancel()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    // ---- private: blessing / TTS ----
    private fun performRandomBlessing() {
        speakBlessing(BLESSINGS.random(Random.Default))
    }

    private fun hangOnTree(
        target: Entity,
        explicitSlot: Pair<Int, Vector3>? = null,
        startRootPos: Vector3? = null,
    ) {
        val spec = decorations[target] ?: return
        if (hung.contains(target)) return
        val (idx, slot) = explicitSlot ?: run {
            val freeIdx = slots.indices.firstOrNull { !occupiedSlots.containsKey(it) } ?: (slotIndex++ % slots.size)
            freeIdx to slots[freeIdx]
        }
        val targetYaw = (atan2(slot.x, slot.z) * 180.0 / PI).toFloat()
        val localScale = spec.scale / TREE_SCALE
        val startLocal = startRootPos?.let(::rootToTreeLocal) ?: slot

        target.removeFromParent()
        (treeFoliage ?: tree).addChild(target)
        occupiedSlots[idx] = target
        hung.add(target)

        scope.launch {
            if (startRootPos != null) {
                animateSmooth(0.24f) { p, _ ->
                    val ease = 1f - (1f - p) * (1f - p)
                    val curPos = Vector3(
                        startLocal.x + (slot.x - startLocal.x) * ease,
                        startLocal.y + (slot.y - startLocal.y) * ease,
                        startLocal.z + (slot.z - startLocal.z) * ease,
                    )
                    val curScale = spec.scale + (localScale - spec.scale) * ease
                    place(target, curPos, EulerAngles(yaw = targetYaw * ease), Vector3(curScale, curScale, curScale))
                }
            }
            place(target, slot, EulerAngles(yaw = targetYaw), Vector3(localScale, localScale, localScale))
            ornamentRigs.add(
                OrnamentRig(
                    entity = target,
                    kind = spec.id,
                    basePos = slot,
                    baseScale = localScale,
                    vel = 32f,
                    phaseOffset = ornamentRigs.size * 0.85f,
                    lockBounceTime = 0.45f,
                ),
            )
            if (spec.id == "bells") audioSynth.playBellRing(scope) else audioSynth.playPlaceChime(scope)
            triggerTreeRustle()
        }

        val isNewId = hungIds.add(spec.id)
        crate.components.get<AccessibilityComponent>()?.value = "最近挂上：${spec.label}"
        status.value = "${spec.label}已磁吸挂到树上，可再次抓取调整位置 ✨"
        if (hung.size >= 3) {
            earnWishStar(1, "🎄 树上已挂满 ${hung.size} 件精美装饰")
        }

        if (isNewId) {
            val newProgress = hungIds.size
            progress.value = newProgress
            checkCompletion(newProgress)
        }
    }

    private fun checkCompletion(newProgress: Int) {
        if (newProgress >= DECORATION_COUNT && !isCompleted.value) {
            isCompleted.value = true
            triggerCompletionCelebration()
        }
    }

    private fun triggerCompletionCelebration() {
        showBlessing(COMPLETION_BLESSING)
        scope.launch {
            // tree celebration: 3 quick nodding pulses via additive roll/pitch on foliage
            val swayTarget = treeFoliage ?: tree
            val basePitchStart = swayTarget.components.get<TransformComponent>()?.eulerAngles?.pitch ?: 0f
            val baseRollStart = swayTarget.components.get<TransformComponent>()?.eulerAngles?.roll ?: 0f
            repeat(3) { index ->
                val sign = if (index % 2 == 0) 1f else -1f
                swayTarget.components.get<TransformComponent>()?.eulerAngles = EulerAngles(
                    pitch = basePitchStart + sign * 4.5f,
                    roll = baseRollStart + sign * 3f,
                )
                delay(180)
            }
        }
        scope.launch {
            // snowman mini jump
            repeat(3) { index ->
                val snow = snowman.components.get<TransformComponent>() ?: return@launch
                val y = if (index % 2 == 0) SNOWMAN_POSITION.y + 0.04f else SNOWMAN_POSITION.y
                snow.setPosition(SNOWMAN_POSITION + Vector3(0f, y - SNOWMAN_POSITION.y, 0f))
                delay(120)
            }
            setSnowmanPose()
        }
        scope.launch { performAction(SnowmanAction.SWAY) }
        speakBlessing(COMPLETION_BLESSING)
        startFairyLightBlink()
    }

    private fun startFairyLightBlink() {
        val light = fairyLightEntity ?: return
        light.enabled = true
        fairyLightJob?.cancel()
        fairyLightJob = scope.launch {
            val lc = light.components.get<PointLightComponent>() ?: return@launch
            while (isActive) {
                lc.intensity = 2.2f
                delay(520)
                lc.intensity = 0.3f
                delay(360)
            }
        }
    }

    private fun showBlessing(text: String) {
        blessing.value = text
        bubblePanel?.enabled = true
        bubblePanel?.components?.get<AccessibilityComponent>()?.value = text
    }

    private fun initTts() {
        val engine = TextToSpeech(appContext) { status ->
            if (status != TextToSpeech.SUCCESS) {
                ttsReady = false
                ttsStatus.value = "引擎初始化失败，仅文字"
                Log.w(TAG, "TextToSpeech init failed: $status")
                return@TextToSpeech
            }
            val language = tts?.setLanguage(java.util.Locale.CHINESE)
            ttsReady = language != TextToSpeech.LANG_MISSING_DATA &&
                language != TextToSpeech.LANG_NOT_SUPPORTED
            ttsStatus.value = when (language) {
                TextToSpeech.LANG_AVAILABLE,
                TextToSpeech.LANG_COUNTRY_AVAILABLE,
                TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE -> "中文语音就绪"
                TextToSpeech.LANG_MISSING_DATA -> "缺少中文语音数据，仅文字"
                TextToSpeech.LANG_NOT_SUPPORTED -> "不支持中文，仅文字"
                else -> "语音状态未知，仅文字"
            }
            Log.i(TAG, "TextToSpeech Chinese result=$language ready=$ttsReady")
        }
        tts = engine
        engine.setPitch(1.25f)
        engine.setSpeechRate(1.12f)
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                scope.launch(Dispatchers.Main.immediate) { ttsStatus.value = "正在播放中文语音" }
            }

            override fun onDone(utteranceId: String?) {
                scope.launch(Dispatchers.Main.immediate) { ttsStatus.value = "语音播放完成" }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                ttsReady = false
                scope.launch(Dispatchers.Main.immediate) { ttsStatus.value = "播放失败，仅文字" }
            }
        })
    }

    private fun speakBlessing(text: String) {
        showBlessing(text)
        if (!ttsReady) {
            audioSynth.playSnowmanVoiceChirp(scope)
            ttsStatus.value = "卡通音效代播"
            return
        }
        val result = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "xmas-${System.nanoTime()}")
        if (result == TextToSpeech.SUCCESS) {
            ttsStatus.value = "语音已提交"
        } else {
            audioSynth.playSnowmanVoiceChirp(scope)
            ttsStatus.value = "卡通音效代播"
        }
    }

    // ---- private: snowman anatomy ----
    private fun createEyelids() {
        val material = PhysicallyBasedMaterial.create().apply {
            setBaseColor(Color4(0.98f, 0.98f, 0.96f, 1f))
            setRoughness(0.65f)
        }
        val mesh = MeshResource.createSphere(0.024f)
        listOf(-0.052f, 0.052f).forEach { x ->
            val lid = Entity()
            place(
                lid,
                Vector3(x, 0.895f, 0.138f),
                scale = Vector3(1f, 0.90f, 0.30f),
            )
            lid.components.set(ModelComponent(mesh, material))
            lid.enabled = false
            snowman.addChild(lid)
            eyelids += lid
        }
    }

    private fun addWireSegment(
        parent: Entity,
        a: Vector3,
        b: Vector3,
        wireMat: PhysicallyBasedMaterial,
    ): Entity {
        val mid = Vector3((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f, (a.z + b.z) * 0.5f)
        val diff = b - a
        val len = sqrt(diff.x * diff.x + diff.y * diff.y + diff.z * diff.z).coerceAtLeast(0.01f)
        val pitch = (-kotlin.math.asin((diff.y / len).coerceIn(-1f, 1f)) * 180.0 / PI).toFloat()
        val yaw = (atan2(diff.x, diff.z) * 180.0 / PI).toFloat()
        val wire = Entity()
        place(wire, mid, EulerAngles(pitch = pitch, yaw = yaw))
        wire.components.set(ModelComponent(MeshResource.createBox(Vector3(0.0024f, 0.0024f, len), 0.001f), wireMat))
        wire.enabled = false
        parent.addChild(wire)
        return wire
    }

    private fun prepareSpiralFairyLights() {
        val parent = treeFoliage ?: tree
        val bulbMesh = MeshResource.createSphere(0.0085f)
        if (fairyPaletteMats.isEmpty()) {
            for (c in FAIRY_PALETTE) {
                fairyPaletteMats.add(UnlitMaterial.create().apply { setBaseColor(c) })
            }
        }
        val rng = Random(2026)
        val count = 48
        val turns = 5.0f
        for (i in 0 until count) {
            val t = i.toFloat() / (count - 1)
            val y = 0.28f + t * 1.28f + (rng.nextFloat() - 0.5f) * 0.025f
            val r = 0.54f * (1f - t * 0.78f) + (rng.nextFloat() - 0.5f) * 0.02f
            val angle = t * turns * 2f * PI.toFloat()
            val pos = Vector3(r * cos(angle), y, r * sin(angle))
            val scale = 0.88f + rng.nextFloat() * 0.28f
            val sharedMat = fairyPaletteMats[i % fairyPaletteMats.size]
            val bulb = Entity()
            place(bulb, pos, scale = Vector3(scale, scale, scale))
            bulb.components.set(ModelComponent(bulbMesh, sharedMat))
            bulb.enabled = false
            parent.addChild(bulb)

            fairyRigs.add(
                FairyBulbRig(
                    bulb = bulb,
                    bulbMat = sharedMat,
                    baseScale = scale,
                    baseColor = FAIRY_PALETTE[i % FAIRY_PALETTE.size],
                    warmColor = Color4(1.0f, 0.85f, 0.48f, 1f),
                    colorfulColor = FAIRY_PALETTE[i % FAIRY_PALETTE.size],
                    phase = rng.nextFloat() * 2f * PI.toFloat(),
                    speed = 2.2f + rng.nextFloat() * 2.0f,
                ),
            )
        }
        // Single warm tree ambient light (keeps dynamic lighting fast on mobile GPU)
        val amb = Entity()
        place(amb, Vector3(0f, 0.85f, 0.45f))
        amb.components.set(PointLightComponent(Color4(1.0f, 0.72f, 0.36f, 1f), 0f, 3.0f))
        amb.enabled = false
        parent.addChild(amb)
        treeAmbientLights.add(amb)
    }

    private fun spawnCameraTracker() {
        val tracker = Entity()
        tracker.components.set(
            AnchorComponent(
                AnchorTarget.createCameraTarget(),
                AnchorComponent.TrackingMode.CONTINUOUS,
            ),
        )
        root.addChild(tracker)
        cameraTracker = tracker
    }

    private fun spawnMiracleGreetingCard() {
        val tex = loadUiTexture("miracle_greeting_card.png")
        val mat = UnlitMaterial.create().apply {
            setBlendingMode(BlendingMode.FADE)
            setDepthWrite(false)
            setBaseColor(Color4(1f, 1f, 1f, 1f))
            setOpacity(0f)
            tex?.let(::setBaseColorTexture)
        }
        miracleCardMat = mat
        place(miracleCardEntity, Vector3(0f, 1.32f, 1.38f))
        miracleCardEntity.components.set(
            ModelComponent(MeshResource.createBox(Vector3(0.64f, 0.40f, 0.008f), 0.004f), mat),
        )
        miracleCardEntity.components.set(
            CollisionComponent(
                collisionShape = listOf(ShapeResource.createBox(Vector3(0.66f, 0.42f, 0.04f))),
                physicsMaterial = PhysicsMaterialResource(),
            ),
        )
        miracleCardEntity.components.set(InteractableComponent())
        miracleCardEntity.components.set(HoverEffectComponent())
        miracleCardEntity.enabled = false
        sceneStage.addChild(miracleCardEntity)
    }

    private fun spawnGuideRings() {
        val ringMesh = MeshResource.createTorus(0.032f, 0.004f)
        fun makeRingMat(): UnlitMaterial = UnlitMaterial.create().apply {
            setBlendingMode(BlendingMode.ADD)
            setDepthWrite(false)
            setBaseColor(Color4(1.0f, 0.84f, 0.36f, 1f))
            setOpacity(0.35f)
        }
        val tMat = makeRingMat()
        trayGuideMat = tMat
        val tRing = Entity()
        place(tRing, Vector3(0f, 0.058f, 0.132f))
        tRing.components.set(ModelComponent(ringMesh, tMat))
        tRing.enabled = !showcaseMode && !panelOpen.value
        storageTray.addChild(tRing)
        trayGuideRing = tRing

        val mMat = makeRingMat()
        musicGuideMat = mMat
        val mRing = Entity()
        place(mRing, Vector3(0f, 0.042f, 0f))
        mRing.components.set(ModelComponent(ringMesh, mMat))
        mRing.enabled = !showcaseMode && !lightsInstalled.value
        musicBoxSwitch.addChild(mRing)
        musicGuideRing = mRing

        // Minimalist transparent pinch & wave hint icons beside guide rings
        val iconMesh = MeshResource.createBox(Vector3(0.13f, 0.13f, 0.002f), 0.001f)
        loadUiTexture("icon_pinch_hint.png")?.let { tex ->
            val mat = UnlitMaterial.create().apply {
                setBlendingMode(BlendingMode.FADE)
                setDepthWrite(false)
                setBaseColor(Color4(1f, 1f, 1f, 1f))
                setOpacity(0.75f)
                setBaseColorTexture(tex)
            }
            trayHintMat = mat
            val icon = Entity()
            place(icon, Vector3(0f, 0.18f, 0.14f), EulerAngles(pitch = -12f))
            icon.components.set(ModelComponent(iconMesh, mat))
            icon.enabled = !showcaseMode && !panelOpen.value
            storageTray.addChild(icon)
            trayHintIcon = icon
        }
        loadUiTexture("icon_wave_hint.png")?.let { tex ->
            val mat = UnlitMaterial.create().apply {
                setBlendingMode(BlendingMode.FADE)
                setDepthWrite(false)
                setBaseColor(Color4(1f, 1f, 1f, 1f))
                setOpacity(0.72f)
                setBaseColorTexture(tex)
            }
            waveHintMat = mat
            val icon = Entity()
            place(icon, Vector3(0.16f, 0.15f, 0.02f), EulerAngles(pitch = -10f))
            icon.components.set(ModelComponent(iconMesh, mat))
            icon.enabled = !showcaseMode && !lightsInstalled.value
            musicBoxSwitch.addChild(icon)
            waveHintIcon = icon
        }
    }

    private fun startGuideRingLoop() {
        scope.launch {
            var t = 0f
            var lastNs = System.nanoTime()
            while (isActive) {
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = now
                t += dt
                val pulse = 0.5f + 0.5f * sin(t * 2.4f)
                val alpha = 0.18f + 0.38f * pulse
                val sc = 0.94f + 0.14f * pulse
                if (trayGuideRing?.selfEnabled == true) {
                    trayGuideMat?.setOpacity(alpha)
                    trayGuideRing?.components?.get<TransformComponent>()?.scaleVector = Vector3(sc, sc, sc)
                }
                if (musicGuideRing?.selfEnabled == true) {
                    musicGuideMat?.setOpacity(alpha)
                    musicGuideRing?.components?.get<TransformComponent>()?.scaleVector = Vector3(sc, sc, sc)
                }
                if (trayHintIcon?.selfEnabled == true) {
                    trayHintMat?.setOpacity(0.48f + 0.32f * pulse)
                    trayHintIcon?.components?.get<TransformComponent>()?.setPosition(Vector3(0f, 0.18f + 0.014f * pulse, 0.14f))
                }
                if (waveHintIcon?.selfEnabled == true) {
                    waveHintMat?.setOpacity(0.45f + 0.32f * pulse)
                    waveHintIcon?.components?.get<TransformComponent>()?.setPosition(Vector3(0.16f, 0.15f + 0.014f * pulse, 0.02f))
                }
                if (musicGuideRing?.selfEnabled != true && waveHintIcon?.selfEnabled != true) {
                    break
                }
                delay(80)
            }
        }
    }

    private fun spawnFloorGobo() {
        val tex = loadParticleTexture("floor_gobo_star.png") ?: return
        val mat = UnlitMaterial.create().apply {
            setBlendingMode(BlendingMode.ADD)
            setDepthWrite(false)
            setBaseColor(Color4(1.0f, 0.88f, 0.50f, 1f))
            setOpacity(0.14f)
            setBaseColorTexture(tex)
        }
        floorGoboMat = mat
        val ent = Entity()
        place(ent, Vector3(TREE_POSITION.x, 0.005f, TREE_POSITION.z))
        ent.components.set(ModelComponent(MeshResource.createCylinder(0.002f, 1.35f), mat))
        sceneStage.addChild(ent)
        floorGoboEntity = ent
    }

    private fun spawnMiracleGodRays() {
        val tex = loadParticleTexture("light_beam_soft.png")
        val group = Entity()
        place(group, TREE_TOP)
        val rayMesh = MeshResource.createCylinder(1.25f, 0.22f)
        listOf(-28f to 0f, 24f to 120f, -20f to 240f).forEach { (tilt, yaw) ->
            val rMat = UnlitMaterial.create().apply {
                setBlendingMode(BlendingMode.ADD)
                setDepthWrite(false)
                setBaseColor(Color4(1.0f, 0.90f, 0.55f, 1f))
                setOpacity(0f)
                tex?.let(::setBaseColorTexture)
            }
            val ray = Entity()
            place(
                ray,
                Vector3(0f, 0.42f, 0f),
                EulerAngles(pitch = tilt, yaw = yaw),
                Vector3(0.70f, 1.0f, 0.24f),
            )
            ray.components.set(ModelComponent(rayMesh, rMat))
            group.addChild(ray)
            miracleRayMats.add(rMat)
        }
        group.enabled = false
        tree.addChild(group)
        miracleGodRaysGroup = group
    }

    private fun spawnUnboxLightPillar(basePos: Vector3) {
        val tex = loadParticleTexture("light_beam_soft.png")
        val mat = UnlitMaterial.create().apply {
            setBlendingMode(BlendingMode.ADD)
            setDepthWrite(false)
            setBaseColor(Color4(1.0f, 0.88f, 0.48f, 1f))
            setOpacity(0f)
            tex?.let(::setBaseColorTexture)
        }
        val pillar = Entity()
        place(pillar, basePos + Vector3(0f, 0.48f, 0f))
        pillar.components.set(ModelComponent(MeshResource.createCylinder(0.85f, 0.16f), mat))
        root.addChild(pillar)
        scope.launch {
            try {
                animateSmooth(0.80f) { p, env ->
                    mat.setOpacity(0.52f * env)
                    val sy = 0.75f + 0.45f * p
                    pillar.components.get<TransformComponent>()?.scaleVector = Vector3(1f, sy, 1f)
                }
            } finally {
                pillar.removeFromParent()
            }
        }
    }

    private fun spawnSnapPreview() {
        val parent = treeFoliage ?: tree
        val previewMat = UnlitMaterial.create().apply {
            setBlendingMode(BlendingMode.FADE)
            setDepthWrite(false)
            setBaseColor(Color4(1.0f, 0.88f, 0.45f, 1f))
            setOpacity(0.48f)
        }
        val haloMat = UnlitMaterial.create().apply {
            setBlendingMode(BlendingMode.ADD)
            setDepthWrite(false)
            setBaseColor(Color4(1.0f, 0.90f, 0.48f, 1f))
            setOpacity(0.55f)
            loadParticleTexture("glow_halo.png")?.let(::setBaseColorTexture)
        }
        val preview = Entity()
        val core = Entity()
        core.components.set(ModelComponent(MeshResource.createSphere(0.042f), previewMat))
        preview.addChild(core)
        val halo = Entity()
        halo.components.set(ModelComponent(MeshResource.createSphere(0.088f), haloMat))
        preview.addChild(halo)
        val ring = Entity()
        place(ring, Vector3(0f, 0.055f, 0f))
        ring.components.set(ModelComponent(MeshResource.createTorus(0.018f, 0.003f), previewMat))
        preview.addChild(ring)
        preview.enabled = false
        parent.addChild(preview)
        snapPreviewEntity = preview
    }

    private fun spawnStorageTray() {
        val tray = storageTray
        place(tray, TRAY_POSITION)
        val woodMat = PhysicallyBasedMaterial.create().apply {
            setBaseColor(Color4(0.36f, 0.20f, 0.11f, 1f))
            setRoughness(0.55f)
        }
        val padMat = UnlitMaterial.create().apply {
            setBlendingMode(BlendingMode.FADE)
            setDepthWrite(false)
            setBaseColor(Color4(1.0f, 0.82f, 0.35f, 1f))
            setOpacity(0.45f)
        }
        val base = Entity()
        place(base, Vector3(0f, 0.025f, 0f))
        base.components.set(ModelComponent(MeshResource.createBox(Vector3(0.48f, 0.05f, 0.26f), 0.01f), woodMat))
        tray.addChild(base)

        // Hinged lid at back edge
        val lidPivot = Entity()
        place(lidPivot, Vector3(0f, 0.05f, -0.13f), EulerAngles(pitch = if (panelOpen.value) -102f else 0f))
        val lidMesh = Entity()
        place(lidMesh, Vector3(0f, 0.008f, 0.13f))
        lidMesh.components.set(ModelComponent(MeshResource.createBox(Vector3(0.48f, 0.016f, 0.26f), 0.008f), woodMat))
        lidPivot.addChild(lidMesh)
        tray.addChild(lidPivot)
        storageLid = lidPivot

        // 3 glowing slot pads inside tray with independent glow materials
        listOf(-0.14f, 0f, 0.14f).forEach { sx ->
            val pMat = UnlitMaterial.create().apply {
                setBlendingMode(BlendingMode.FADE)
                setDepthWrite(false)
                setBaseColor(Color4(1.0f, 0.82f, 0.35f, 1f))
                setOpacity(0.45f)
            }
            trayPadMats.add(pMat)
            val pad = Entity()
            place(pad, Vector3(sx, 0.053f, 0f))
            pad.components.set(ModelComponent(MeshResource.createCylinder(0.004f, 0.045f), pMat))
            pad.enabled = panelOpen.value
            tray.addChild(pad)
            traySlotPads.add(pad)
        }
        tray.components.set(
            CollisionComponent(
                collisionShape = listOf(ShapeResource.createBox(Vector3(0.52f, 0.16f, 0.30f)).offsetByTranslation(Vector3(0f, 0.08f, 0f))),
                physicsMaterial = PhysicsMaterialResource(),
            ),
        )
        tray.components.set(InteractableComponent())
        tray.components.set(HoverEffectComponent())
        sceneStage.addChild(tray)
    }

    private fun spawnTreeBaseDetails() {
        // Deep-red velvet tree skirt flat beneath the wooden cross stand
        val skirtMat = PhysicallyBasedMaterial.create().apply {
            setBaseColor(Color4(0.46f, 0.06f, 0.09f, 1f))
            setRoughness(0.88f)
        }
        val skirt = Entity()
        place(skirt, Vector3(0f, 0.004f, 0f))
        skirt.components.set(ModelComponent(MeshResource.createCylinder(0.004f, 0.44f), skirtMat))
        tree.addChild(skirt)

        // Small angled brass nameplate right in front of the stand
        val brassMat = PhysicallyBasedMaterial.create().apply {
            setBaseColor(Color4(0.88f, 0.70f, 0.28f, 1f))
            setMetallic(0.92f)
            setRoughness(0.22f)
        }
        val plaque = Entity()
        place(plaque, Vector3(0f, 0.022f, 0.42f), EulerAngles(pitch = -28f))
        plaque.components.set(ModelComponent(MeshResource.createBox(Vector3(0.16f, 0.040f, 0.008f), 0.003f), brassMat))
        tree.addChild(plaque)
    }

    private fun spawnFloorContactShadows() {
        val tex = loadParticleTexture("contact_shadow.png") ?: return
        fun addShadow(pos: Vector3, radiusX: Float, radiusZ: Float, opacity: Float) {
            val mat = UnlitMaterial.create().apply {
                setBlendingMode(BlendingMode.FADE)
                setDepthWrite(false)
                setBaseColor(Color4(1f, 1f, 1f, 1f))
                setOpacity(opacity)
                setBaseColorTexture(tex)
            }
            val ent = Entity()
            place(ent, Vector3(pos.x, 0.003f, pos.z), scale = Vector3(1f, 1f, radiusZ / radiusX))
            ent.components.set(ModelComponent(MeshResource.createCylinder(0.002f, radiusX), mat))
            sceneStage.addChild(ent)
        }
        addShadow(TREE_POSITION, 0.58f, 0.58f, 0.44f)
        addShadow(CRATE_POSITION, 0.27f, 0.27f, 0.45f)
        addShadow(GOLD_GIFT_POSITION, 0.23f, 0.23f, 0.45f)
    }

    private fun triggerTreeLightRipple() {
        lightRippleJob?.cancel()
        lightRippleJob = scope.launch {
            try {
                animateSmooth(1.8f) { p, env ->
                    val wavePos = p * 1.2f
                    fairyRigs.forEachIndexed { idx, rig ->
                        val t = idx.toFloat() / (fairyRigs.size - 1).coerceAtLeast(1)
                        val dist = kotlin.math.abs(t - wavePos)
                        val boost = ((1f - dist * 5f).coerceIn(0f, 1f)) * env
                        rig.bulbMat.setBaseColor(
                            Color4(
                                1.0f,
                                (rig.baseColor.green + (1f - rig.baseColor.green) * boost).coerceIn(0f, 1f),
                                (rig.baseColor.blue + (0.9f - rig.baseColor.blue) * boost).coerceIn(0f, 1f),
                                1f,
                            ),
                        )
                        val sc = rig.baseScale * (1f + 0.55f * boost)
                        rig.bulb.components.get<TransformComponent>()?.scaleVector = Vector3(sc, sc, sc)
                    }
                }
            } finally {
                fairyRigs.forEach { rig ->
                    rig.bulbMat.setBaseColor(rig.baseColor)
                    rig.bulb.components.get<TransformComponent>()?.scaleVector =
                        Vector3(rig.baseScale, rig.baseScale, rig.baseScale)
                }
            }
        }
    }

    private fun spawnShowcaseDecorations() {
        val parent = treeFoliage ?: tree
        val placements = listOf(
            Triple("star", "asset://models/handmade/star.glb", Vector3(0f, 1.63f, 0f) to 0.95f),
            Triple("bauble", "asset://models/handmade/bauble_red.glb", Vector3(-0.22f, 1.15f, 0.25f) to 1.15f),
            Triple("bauble", "asset://models/handmade/bauble_red.glb", Vector3(0.22f, 0.98f, 0.30f) to 1.15f),
            Triple("bauble", "asset://models/handmade/bauble_red.glb", Vector3(-0.11f, 1.36f, 0.14f) to 1.15f),
            Triple("bells", "asset://models/handmade/bells.glb", Vector3(0.17f, 1.24f, 0.20f) to 1.0f),
            Triple("wreath", "asset://models/handmade/wreath.glb", Vector3(0.0f, 0.94f, 0.44f) to 0.55f),
            Triple("stocking", "asset://models/handmade/stocking.glb", Vector3(-0.36f, 0.78f, 0.54f) to 0.68f),
        )
        scope.launch {
            placements.forEach { (kind, asset, posScale) ->
                val (pos, sc) = posScale
                loadModel(asset)?.let { model ->
                    place(model, pos, EulerAngles(), Vector3(sc, sc, sc))
                    model.components.set(
                        CollisionComponent(
                            collisionShape = listOf(ShapeResource.createBox(Vector3(0.18f, 0.22f, 0.18f))),
                            physicsMaterial = PhysicsMaterialResource(),
                        ),
                    )
                    model.components.set(InteractableComponent())
                    model.components.set(HoverEffectComponent())
                    parent.addChild(model)
                    if (kind == "star") starEntity = model
                    ornamentRigs.add(OrnamentRig(model, kind, pos, sc))
                }
            }
        }
    }

    private fun startOrnamentPhysicsLoop() {
        scope.launch {
            var animT = 0f
            var lastNs = System.nanoTime()
            while (isActive) {
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = now
                animT += dt

                // Damped pendulum & elastic feedback for ornaments
                for (rig in ornamentRigs) {
                    if (rig.kind == "star") {
                        val pulse = 1f + (if (musicBoxRunning.value) 0.07f else 0.025f) * sin(animT * 3.2f)
                        val sc = rig.baseScale * pulse
                        rig.entity.components.get<TransformComponent>()?.scaleVector = Vector3(sc, sc, sc)
                        continue
                    }
                    if (rig.lockBounceTime > 0f) {
                        rig.lockBounceTime = (rig.lockBounceTime - dt).coerceAtLeast(0f)
                        val elapsed = 0.45f - rig.lockBounceTime
                        val bounce = 1f + 0.18f * exp(-6f * elapsed) * sin(elapsed * 22f)
                        val sc = rig.baseScale * bounce
                        rig.entity.components.get<TransformComponent>()?.scaleVector = Vector3(sc, sc, sc)
                    }
                    if (treeYawSpeed > 0.5f) {
                        rig.vel += sin(animT * 2.5f + rig.phaseOffset) * 1.6f * dt
                    }
                    val acc = -28f * rig.angle - 3.6f * rig.vel
                    rig.vel += acc * dt
                    rig.angle += rig.vel * dt
                    if (kotlin.math.abs(rig.angle) > 0.02f || kotlin.math.abs(rig.vel) > 0.02f) {
                        if (rig.kind == "stocking") {
                            val puff = 1f + 0.12f * sin(rig.angle * 0.4f)
                            rig.entity.components.get<TransformComponent>()?.scaleVector =
                                Vector3(rig.baseScale * puff, rig.baseScale / puff, rig.baseScale * puff)
                            rig.entity.components.get<TransformComponent>()?.eulerAngles = EulerAngles(roll = rig.angle * 0.45f)
                        } else {
                            rig.entity.components.get<TransformComponent>()?.eulerAngles =
                                EulerAngles(pitch = rig.angle * 0.35f, roll = rig.angle)
                        }
                    } else if (rig.lockBounceTime <= 0f) {
                        val shimmer = 1f + 0.015f * sin(animT * 2.0f + rig.phaseOffset)
                        val sc = rig.baseScale * shimmer
                        rig.entity.components.get<TransformComponent>()?.scaleVector = Vector3(sc, sc, sc)
                    }
                }
                delay(if (ornamentRigs.isEmpty()) 140L else 45L)
            }
        }
    }

    private fun pickFreeRoamWaypoint(): Pair<Float, Float> {
        repeat(18) {
            val x = -1.65f + Random.nextFloat() * 3.15f
            val z = -1.35f + Random.nextFloat() * 2.80f
            val dTree = sqrt(x * x + z * z)
            val dSnow = sqrt((x - SNOWMAN_POSITION.x) * (x - SNOWMAN_POSITION.x) + (z - SNOWMAN_POSITION.z) * (z - SNOWMAN_POSITION.z))
            if (dTree in 1.18f..1.85f && dSnow > 0.72f) {
                return x to z
            }
        }
        return -1.35f to 0.75f
    }

    private fun spawnWonderlandCast() {
        scope.launch {
            val showGiftsNow = showcaseMode || magicStage.value >= 3
            val showCastNow = showcaseMode || magicStage.value >= 4
            val showDomeNow = showcaseMode || nightTownMode.value

            // 0. 360° Night Christmas Town sky dome (Act 5)
            loadModel(NIGHT_TOWN_DOME_ASSET)?.let { dome ->
                place(dome, Vector3.ZERO)
                dome.enabled = showDomeNow
                sceneStage.addChild(dome)
                nightTownDome = dome
            }

            // 1. Sculpted crimson velvet tree skirt + luxury 5-box gift clusters (Act 3)
            loadModel(TREE_SKIRT_ASSET)?.let { skirt ->
                place(skirt, Vector3(0f, 0.002f, 0f), scale = Vector3(1.12f, 1.12f, 1.12f))
                skirt.enabled = showGiftsNow
                sceneStage.addChild(skirt)
                treeSkirtEntity = skirt
            }
            loadModel(GIFT_CLUSTER_ASSET)?.let { clusterFront ->
                place(clusterFront, Vector3(0.44f, 0f, 0.34f), EulerAngles(yaw = -28f), Vector3(0.80f, 0.80f, 0.80f))
                clusterFront.enabled = showGiftsNow
                sceneStage.addChild(clusterFront)
                giftClusterEntities.add(clusterFront)
            }

            // 2. Single-mesh circular train track + Toy Train (Act 4)
            loadModel(TRAIN_TRACK_ASSET)?.let { track ->
                place(track, Vector3.ZERO)
                track.enabled = showCastNow
                sceneStage.addChild(track)
                trainTrackEntity = track
            }
            loadModel(TOY_TRAIN_ASSET)?.let { trModel ->
                val trainHolder = Entity()
                trainHolder.addChild(trModel)
                place(trainHolder, Vector3(0.90f, 0.010f, 0f))
                trainHolder.enabled = showCastNow
                sceneStage.addChild(trainHolder)
                toyTrainEntity = trainHolder
            }

            // 3. Articulated Free-roaming Reindeer, Elf & Gingerbread Runner (1 each for smooth 90Hz GPU budget)
            val deerSpecs = listOf(
                Triple(-1.42f to 0.45f, 0.54f, 0.0f to 0.95f),
            )
            for ((startXZ, spd, phScale) in deerSpecs) {
                loadModel(REINDEER_ASSET)?.let { dModel ->
                    val holder = Entity()
                    holder.addChild(dModel)
                    val wp = pickFreeRoamWaypoint()
                    place(holder, Vector3(startXZ.first, 0f, startXZ.second), scale = Vector3(phScale.second, phScale.second, phScale.second))
                    holder.enabled = showCastNow
                    sceneStage.addChild(holder)
                    if (showCastNow) playLoopedAnimation(holder, dModel, "reindeer")
                    reindeerRigs.add(
                        ReindeerRig(
                            root = holder,
                            model = dModel,
                            body = holder.findEntity("Reindeer_Body"),
                            head = holder.findEntity("Reindeer_Head"),
                            legFL = holder.findEntity("Reindeer_Leg_FL"),
                            legFR = holder.findEntity("Reindeer_Leg_FR"),
                            legBL = holder.findEntity("Reindeer_Leg_BL"),
                            legBR = holder.findEntity("Reindeer_Leg_BR"),
                            posX = startXZ.first,
                            posZ = startXZ.second,
                            targetX = wp.first,
                            targetZ = wp.second,
                            yawDeg = 0f,
                            pauseSec = 0f,
                            moveSpeed = spd,
                            phase = phScale.first,
                            scale = phScale.second,
                        ),
                    )
                }
            }

            val elfSpecs = listOf(
                Triple(-0.85f to 1.10f, 0.62f, 0.8f to 0.96f),
            )
            for ((startXZ, spd, phScale) in elfSpecs) {
                loadModel(ELF_ASSET)?.let { eModel ->
                    val holder = Entity()
                    holder.addChild(eModel)
                    val wp = pickFreeRoamWaypoint()
                    place(holder, Vector3(startXZ.first, 0f, startXZ.second), scale = Vector3(phScale.second, phScale.second, phScale.second))
                    holder.enabled = showCastNow
                    sceneStage.addChild(holder)
                    if (showCastNow) playLoopedAnimation(holder, eModel, "elf")
                    elfRigs.add(
                        ElfRig(
                            root = holder,
                            model = eModel,
                            torso = holder.findEntity("Elf_Torso"),
                            head = holder.findEntity("Elf_Head"),
                            armL = null,
                            armR = null,
                            legL = holder.findEntity("Elf_Leg_L"),
                            legR = holder.findEntity("Elf_Leg_R"),
                            posX = startXZ.first,
                            posZ = startXZ.second,
                            targetX = wp.first,
                            targetZ = wp.second,
                            yawDeg = 0f,
                            pauseSec = 0f,
                            moveSpeed = spd,
                            phase = phScale.first,
                            scale = phScale.second,
                        ),
                    )
                }
            }

            val gingerSpecs = listOf(
                Triple(0.15f to -1.28f, 0.65f, 1.9f to 0.92f),
            )
            for ((startXZ, spd, phScale) in gingerSpecs) {
                loadModel(GINGERBREAD_RUNNER_ASSET)?.let { gModel ->
                    val holder = Entity()
                    holder.addChild(gModel)
                    val wp = pickFreeRoamWaypoint()
                    place(holder, Vector3(startXZ.first, 0f, startXZ.second), scale = Vector3(phScale.second, phScale.second, phScale.second))
                    holder.enabled = showCastNow
                    sceneStage.addChild(holder)
                    if (showCastNow) playLoopedAnimation(holder, gModel, "gingerbread")
                    gingerbreadRigs.add(
                        ElfRig(
                            root = holder,
                            model = gModel,
                            torso = holder.findEntity("Ginger_Torso"),
                            head = null,
                            armL = holder.findEntity("Ginger_Arm_L"),
                            armR = holder.findEntity("Ginger_Arm_R"),
                            legL = holder.findEntity("Ginger_Leg_L"),
                            legR = holder.findEntity("Ginger_Leg_R"),
                            posX = startXZ.first,
                            posZ = startXZ.second,
                            targetX = wp.first,
                            targetZ = wp.second,
                            yawDeg = 0f,
                            pauseSec = 0f,
                            moveSpeed = spd,
                            phase = phScale.first,
                            scale = phScale.second,
                        ),
                    )
                }
            }
        }
    }

    private fun startMusicBoxLoop() {
        scope.launch {
            var animT = 0f
            var lastNs = System.nanoTime()
            var lastGoboOpacity = -1f
            val omega = (2.0 * PI / 4.2).toFloat()
            while (isActive) {
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = now
                animT += dt
                val targetSpeed = if (musicBoxRunning.value) 12f else 0f
                val accel = 18f * dt
                if (treeYawSpeed < targetSpeed) {
                    treeYawSpeed = (treeYawSpeed + accel).coerceAtMost(targetSpeed)
                } else if (treeYawSpeed > targetSpeed) {
                    treeYawSpeed = (treeYawSpeed - accel).coerceAtLeast(targetSpeed)
                }
                if (treeYawSpeed > 0.02f) {
                    treeYawDeg = (treeYawDeg + treeYawSpeed * dt) % 360f
                    tree.components.get<TransformComponent>()?.eulerAngles = EulerAngles(yaw = treeYawDeg)
                }
                val goboSpeed = if (musicBoxRunning.value) 14f else if (lightsInstalled.value) 6f else 0f
                if (goboSpeed > 0f) {
                    goboYawDeg = (goboYawDeg + goboSpeed * dt) % 360f
                    floorGoboEntity?.components?.get<TransformComponent>()?.eulerAngles = EulerAngles(yaw = goboYawDeg)
                }
                val targetGoboOpacity = if (lightsInstalled.value || musicBoxRunning.value) 0.24f else 0.12f
                if (targetGoboOpacity != lastGoboOpacity) {
                    lastGoboOpacity = targetGoboOpacity
                    floorGoboMat?.setOpacity(targetGoboOpacity)
                }
                if (miracleCardEntity.enabled && !miracleActive.value) {
                    val bobY = 1.32f + 0.020f * sin(animT * 1.8f)
                    miracleCardEntity.components.get<TransformComponent>()?.setPosition(Vector3(0f, bobY, 1.38f))
                }
                if (lightsInstalled.value && fairyColorGroups.isNotEmpty()) {
                    val step = (animT / 0.42f).toInt() % 6
                    fairyColorGroups.forEachIndexed { idx, grp ->
                        val lit = when (step) {
                            0 -> idx != 3
                            1 -> idx == 0 || idx == 2
                            2 -> idx != 1
                            3 -> idx == 1 || idx == 3
                            4 -> idx != 2
                            else -> idx != 0
                        }
                        grp.enabled = lit
                    }
                }

                // Snowman gentle breathing (works for both rigged & cohesive AI-sculpted snowman)
                if (!actionMutex.isLocked) {
                    if (snowmanTorso != null || snowmanHead != null) {
                        setJointDelta("Body", pitch = 1.6f * sin(animT * omega), roll = 2.4f * sin(animT * omega * 0.5f))
                        setJointDelta("Head", pitch = 1.8f * sin(animT * omega * 0.85f), yaw = 3.5f * sin(animT * omega * 0.45f))
                        setJointDelta("Arm_L", pitch = -3f * sin(animT * omega * 0.7f), roll = 4.5f * sin(animT * omega * 0.7f))
                        setJointDelta("Arm_R", pitch = 3f * sin(animT * omega * 0.7f), roll = -4.5f * sin(animT * omega * 0.7f))
                    } else {
                        val swayAmp = if (musicBoxRunning.value) 3.8f else 1.5f
                        val bobY = if (musicBoxRunning.value) 0.012f * kotlin.math.abs(sin(animT * 2.4f)) else 0f
                        snowman.components.get<TransformComponent>()?.apply {
                            setPosition(Vector3(SNOWMAN_POSITION.x, SNOWMAN_POSITION.y + bobY, SNOWMAN_POSITION.z))
                            eulerAngles = EulerAngles(
                                pitch = 1.2f * sin(animT * omega),
                                yaw = SNOWMAN_YAW,
                                roll = swayAmp * sin(animT * omega * 0.75f),
                            )
                        }
                    }
                }

                // Ornament & Bell pendulum sway (zero extra coroutines!)
                if (ornamentRigs.isNotEmpty()) {
                    val spinDrive = (treeYawSpeed / 12f).coerceIn(0f, 1.3f)
                    for (rig in ornamentRigs) {
                        val isBell = rig.kind == "bells"
                        val freq = if (isBell) 4.6f else 3.2f
                        val baseAmp = if (isBell) 2.2f else 1.0f
                        val activeAmp = if (isBell) 11.5f else 5.5f
                        val amp = baseAmp + activeAmp * spinDrive
                        val swayRoll = amp * sin(animT * freq + rig.phaseOffset)
                        val swayPitch = (amp * 0.42f) * cos(animT * (freq * 0.8f) + rig.phaseOffset)
                        rig.entity.components.get<TransformComponent>()?.eulerAngles = EulerAngles(
                            pitch = swayPitch,
                            yaw = rig.baseYaw,
                            roll = swayRoll,
                        )
                    }
                }

                // Free-roaming steering helper (waypoint + tree/snowman repulsion)
                fun stepRoam(
                    curX: Float,
                    curZ: Float,
                    tgtX: Float,
                    tgtZ: Float,
                    curYaw: Float,
                    pause: Float,
                    spd: Float,
                ): FloatArray {
                    if (pause > 0f) {
                        return floatArrayOf(curX, curZ, tgtX, tgtZ, curYaw, (pause - dt).coerceAtLeast(0f), 0f)
                    }
                    var dx = tgtX - curX
                    var dz = tgtZ - curZ
                    val dist = sqrt(dx * dx + dz * dz)
                    if (dist < 0.18f) {
                        val nw = pickFreeRoamWaypoint()
                        return floatArrayOf(curX, curZ, nw.first, nw.second, curYaw, 0.25f + Random.nextFloat() * 0.65f, 0f)
                    }
                    dx /= dist
                    dz /= dist
                    val dTree = sqrt(curX * curX + curZ * curZ).coerceAtLeast(0.01f)
                    if (dTree < 1.15f) {
                        val push = (1.15f - dTree) * 3.0f
                        dx += (curX / dTree) * push
                        dz += (curZ / dTree) * push
                    }
                    val sx = curX - SNOWMAN_POSITION.x
                    val sz = curZ - SNOWMAN_POSITION.z
                    val dSnow = sqrt(sx * sx + sz * sz).coerceAtLeast(0.01f)
                    if (dSnow < 0.72f) {
                        val push = (0.72f - dSnow) * 3.2f
                        dx += (sx / dSnow) * push
                        dz += (sz / dSnow) * push
                    }
                    val len = sqrt(dx * dx + dz * dz).coerceAtLeast(0.001f)
                    dx /= len
                    dz /= len
                    val nx = (curX + dx * spd * dt).coerceIn(-1.75f, 1.55f)
                    val nz = (curZ + dz * spd * dt).coerceIn(-1.45f, 1.55f)
                    val desiredYaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
                    val diff = (desiredYaw - curYaw + 540f) % 360f - 180f
                    val newYaw = curYaw + diff * (8f * dt).coerceAtMost(1f)
                    return floatArrayOf(nx, nz, tgtX, tgtZ, newYaw, 0f, 1f)
                }

                if (magicStage.value >= 4 || showcaseMode) {
                    toyTrainEntity?.let { train ->
                        val ang = animT * 0.56f
                        val tx = 0.90f * cos(ang)
                        val tz = 0.90f * sin(ang)
                        val tangentYaw = Math.toDegrees(atan2(-sin(ang).toDouble(), cos(ang).toDouble())).toFloat() + 180f
                        val chugY = 0.010f + 0.003f * kotlin.math.abs(sin(animT * 11f))
                        place(train, Vector3(tx, chugY, tz), EulerAngles(yaw = tangentYaw), Vector3(1.05f, 1.05f, 1.05f))
                    }

                    for (deer in reindeerRigs) {
                        val s = stepRoam(deer.posX, deer.posZ, deer.targetX, deer.targetZ, deer.yawDeg, deer.pauseSec, deer.moveSpeed)
                        deer.posX = s[0]; deer.posZ = s[1]; deer.targetX = s[2]; deer.targetZ = s[3]; deer.yawDeg = s[4]; deer.pauseSec = s[5]
                        place(deer.root, Vector3(deer.posX, 0f, deer.posZ), EulerAngles(yaw = deer.yawDeg), Vector3(deer.scale, deer.scale, deer.scale))
                    }

                    for (elf in elfRigs) {
                        val s = stepRoam(elf.posX, elf.posZ, elf.targetX, elf.targetZ, elf.yawDeg, elf.pauseSec, elf.moveSpeed)
                        elf.posX = s[0]; elf.posZ = s[1]; elf.targetX = s[2]; elf.targetZ = s[3]; elf.yawDeg = s[4]; elf.pauseSec = s[5]
                        place(elf.root, Vector3(elf.posX, 0f, elf.posZ), EulerAngles(yaw = elf.yawDeg), Vector3(elf.scale, elf.scale, elf.scale))
                    }

                    for (ginger in gingerbreadRigs) {
                        val s = stepRoam(ginger.posX, ginger.posZ, ginger.targetX, ginger.targetZ, ginger.yawDeg, ginger.pauseSec, ginger.moveSpeed)
                        ginger.posX = s[0]; ginger.posZ = s[1]; ginger.targetX = s[2]; ginger.targetZ = s[3]; ginger.yawDeg = s[4]; ginger.pauseSec = s[5]
                        place(ginger.root, Vector3(ginger.posX, 0f, ginger.posZ), EulerAngles(yaw = ginger.yawDeg), Vector3(ginger.scale, ginger.scale, ginger.scale))
                    }
                }

                delay(16)
            }
        }
    }

    // ---- private: ambient FX (pure dual-layer snow, no clouds, no ground accumulation) ----
    private fun spawnHandMagicTrails() {
        fun makeTrail(colorA: Color4, colorB: Color4): Entity {
            val trail = Entity()
            trail.components.set(
                ParticleComponent().apply {
                    isEmitting = false
                    isLoop = true
                    emitterShape = ParticleEmitterShape(
                        type = ParticleEmitterShapeType.BOX,
                        size = Vector3(0.008f, 0.008f, 0.008f),
                        emissionLocation = ParticleEmissionLocation.SURFACE,
                        vertexCount = Int3(1, 1, 1),
                        emissionSpace = ParticleEmissionSpace.WORLD,
                        emissionDirection = Vector3(0f, 0.08f, 0f),
                        radialSpan = 360f,
                        torusInnerRadius = 0f,
                    )
                    birthRateFull = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 55f, 70f)
                    mainSimulation.apply {
                        startColor = ParticleColorVaryingProperty(
                            ParticleVaryingPropertyType.RANDOM,
                            colorA,
                            colorB,
                        )
                        startSize = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 0.010f, 0.018f)
                        startSpeed = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 0.005f, 0.025f)
                        lifetime = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 0.60f, 0.90f)
                        isMotionEnabled = true
                        acceleration = Vector3(0f, -0.015f, 0f)
                        material.apply {
                            materialType = ParticleMaterialType.DEFAULT_UNLIT
                            blendingMode = ParticleBlendingMode.ADDITIVE
                            loadParticleTexture("stardust_gold.png")?.let { baseColorMap = it }
                        }
                    }
                },
            )
            root.addChild(trail)
            return trail
        }
        leftTipOrb = null
        leftHandTrail = makeTrail(
            Color4(0.68f, 0.92f, 1.0f, 0.95f),
            Color4(1.0f, 1.0f, 1.0f, 0.95f),
        )
        rightTipOrb = null
        rightHandTrail = makeTrail(
            Color4(1.0f, 0.84f, 0.35f, 0.95f),
            Color4(1.0f, 0.98f, 0.82f, 0.95f),
        )
    }

    private fun spawnSnow() {
        val near = Entity()
        near.components.get<TransformComponent>()?.apply {
            setPosition(Vector3(0f, 2.75f, -1.65f))
        }
        near.components.set(
            ParticleComponent().apply {
                isEmitting = weatherEnabled.value
                isLoop = true
                emitterShape = ParticleEmitterShape(
                    type = ParticleEmitterShapeType.BOX,
                    size = Vector3(3.8f, 0.25f, 3.4f),
                    emissionLocation = ParticleEmissionLocation.SURFACE,
                    vertexCount = Int3(5, 1, 5),
                    emissionSpace = ParticleEmissionSpace.WORLD,
                    emissionDirection = Vector3(0f, -1f, 0f),
                    radialSpan = 360f,
                    torusInnerRadius = 0f,
                )
                birthRateFull = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 10f, 14f)
                mainSimulation.apply {
                    startColor = ParticleColorVaryingProperty(ParticleVaryingPropertyType.CONSTANT, Color4(1f, 1f, 1f, 0.92f))
                    startSize = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 0.016f, 0.028f)
                    startSpeed = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 0.22f, 0.38f)
                    lifetime = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 2.4f, 3.2f)
                    isMotionEnabled = true
                    acceleration = Vector3(0.04f, -0.14f, 0.015f)
                    material.apply {
                        materialType = ParticleMaterialType.DEFAULT_UNLIT
                        blendingMode = ParticleBlendingMode.ALPHA
                        loadParticleTexture("snowflake_crystal.png")?.let { baseColorMap = it }
                    }
                }
            },
        )
        root.addChild(near)
        snowEmitter = near
    }

    private fun spawnMiracleStardust() {
        val emitter = Entity()
        emitter.components.get<TransformComponent>()?.apply {
            setPosition(Vector3(0.05f, 2.75f, 1.05f))
        }
        emitter.components.set(
            ParticleComponent().apply {
                isEmitting = false
                isLoop = true
                emitterShape = ParticleEmitterShape(
                    type = ParticleEmitterShapeType.BOX,
                    size = Vector3(3.4f, 0.2f, 2.4f),
                    emissionLocation = ParticleEmissionLocation.SURFACE,
                    vertexCount = Int3(5, 1, 5),
                    emissionSpace = ParticleEmissionSpace.WORLD,
                    emissionDirection = Vector3(0f, -1f, 0f),
                    radialSpan = 360f,
                    torusInnerRadius = 0f,
                )
                birthRateFull = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 10f, 14f)
                mainSimulation.apply {
                    startColor = ParticleColorVaryingProperty(
                        ParticleVaryingPropertyType.RANDOM,
                        Color4(1.0f, 0.86f, 0.36f, 0.95f),
                        Color4(1.0f, 0.98f, 0.78f, 0.90f),
                    )
                    startSize = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 0.016f, 0.032f)
                    startSpeed = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 0.22f, 0.45f)
                    lifetime = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 2.8f, 4.2f)
                    isMotionEnabled = true
                    acceleration = Vector3(0.02f, -0.06f, 0f)
                    material.apply {
                        materialType = ParticleMaterialType.DEFAULT_UNLIT
                        blendingMode = ParticleBlendingMode.ADDITIVE
                        loadParticleTexture("stardust_gold.png")?.let { baseColorMap = it }
                    }
                }
            },
        )
        root.addChild(emitter)
        miracleStardustEmitter = emitter
    }

    private fun spawnStars() {
        val emitter = Entity()
        emitter.components.get<TransformComponent>()?.apply {
            setPosition(Vector3(0f, 3.5f, -1f))
        }
        emitter.components.set(
            ParticleComponent().apply {
                isEmitting = true
                isLoop = true
                emitterShape = ParticleEmitterShape(
                    type = ParticleEmitterShapeType.SPHERE,
                    size = Vector3(3.2f, 3.2f, 3.2f),
                    emissionLocation = ParticleEmissionLocation.VOLUME,
                    vertexCount = Int3(2, 2, 2),
                    emissionSpace = ParticleEmissionSpace.WORLD,
                    emissionDirection = Vector3(0f, 1f, 0f),
                    radialSpan = 360f,
                    torusInnerRadius = 0f,
                )
                birthRateFull = ParticleFloatVaryingProperty(
                    type = ParticleVaryingPropertyType.CONSTANT,
                    value = 4f,
                )
                mainSimulation.apply {
                    startColor = ParticleColorVaryingProperty(
                        type = ParticleVaryingPropertyType.RANDOM,
                        value = Color4(1f, 0.92f, 0.72f, 1f),
                        range = Color4(1f, 0.99f, 0.85f, 1f),
                    )
                    startSize = ParticleFloatVaryingProperty(
                        ParticleVaryingPropertyType.RANDOM,
                        0.010f,
                        0.022f,
                    )
                    startSpeed = ParticleFloatVaryingProperty(
                        ParticleVaryingPropertyType.CONSTANT,
                        0.05f,
                    )
                    lifetime = ParticleFloatVaryingProperty(
                        ParticleVaryingPropertyType.RANDOM,
                        4f,
                        7f,
                    )
                    isMotionEnabled = true
                    acceleration = Vector3(0f, 0.02f, 0f)
                    material.apply {
                        materialType = ParticleMaterialType.DEFAULT_UNLIT
                        blendingMode = ParticleBlendingMode.ADDITIVE
                    }
                }
            },
        )
        root.addChild(emitter)
        starEmitter = emitter
    }

    private fun spawnFairyLight() {
        val lightEntity = Entity()
        place(lightEntity, TREE_TOP)
        lightEntity.components.set(
            PointLightComponent(
                color = Color4(1f, 0.88f, 0.55f, 1f),
                intensity = 0f, // off until completion
                attenuationRadius = 2.2f,
            ),
        )
        lightEntity.enabled = false
        tree.addChild(lightEntity)
        fairyLightEntity = lightEntity
    }

    // ---- private: tree touch-bounce + rustle SFX (still at rest) ----
    /** Elastic foliage bounce + soft rustle sound on tree touch or ornament hang. */
    fun triggerTreeRustle() {
        val tiers = treeFoliageTiers.ifEmpty { listOfNotNull(treeFoliage ?: tree) }
        audioSynth.playTreeRustle(scope)
        treeRustleJob?.cancel()
        treeRustleJob = scope.launch {
            var elapsed = 0f
            var lastNs = System.nanoTime()
            try {
                while (isActive && elapsed < 1.25f) {
                    val now = System.nanoTime()
                    val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    lastNs = now
                    elapsed += dt
                    val decay = exp(-3.1f * elapsed)
                    tiers.forEachIndexed { idx, tier ->
                        val phase = elapsed - idx * 0.10f
                        val amp = 0.55f + idx * 0.60f
                        tier.components.get<TransformComponent>()?.eulerAngles = EulerAngles(
                            pitch = amp * 0.65f * decay * sin(phase * 12f),
                            roll = amp * decay * sin(phase * 10.5f),
                        )
                    }
                    delay(33)
                }
            } finally {
                tiers.forEach { it.components.get<TransformComponent>()?.eulerAngles = EulerAngles(0f, 0f, 0f) }
            }
        }
    }

    /** Public gesture hook: wave hand to shake tree canopy, ring bells, and drop snow crystals. */
    fun triggerWaveShakeTree(directionX: Float = 1f) {
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastActionTapMs < 220L) return
        lastActionTapMs = nowMs
        waveHintIcon?.enabled = false
        val sign = if (directionX >= 0f) 1f else -1f
        val tiers = treeFoliageTiers.ifEmpty { listOfNotNull(treeFoliage ?: tree) }
        audioSynth.playBellRing(scope)
        audioSynth.playTreeRustle(scope)
        ornamentRigs.forEach { rig ->
            if (rig.kind != "star") rig.vel += 48f * sign
        }
        status.value = "👋 挥手震树！铃铛作响，松枝分段摇曳落雪 ✨"

        // Drop a short burst of crystal snowflakes from the canopy
        val dropBurst = Entity()
        place(dropBurst, TREE_POSITION + Vector3(0f, 1.35f, 0f))
        dropBurst.components.set(
            ParticleComponent().apply {
                isEmitting = true
                isLoop = false
                emitterShape = ParticleEmitterShape(
                    type = ParticleEmitterShapeType.SPHERE,
                    size = Vector3(0.75f, 0.35f, 0.75f),
                    emissionLocation = ParticleEmissionLocation.VOLUME,
                    vertexCount = Int3(4, 2, 4),
                    emissionSpace = ParticleEmissionSpace.WORLD,
                    emissionDirection = Vector3(0.15f * sign, -1f, 0f),
                    radialSpan = 360f,
                    torusInnerRadius = 0f,
                )
                birthRateFull = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.CONSTANT, 55f)
                mainSimulation.apply {
                    startColor = ParticleColorVaryingProperty(ParticleVaryingPropertyType.CONSTANT, Color4(1f, 1f, 1f, 0.95f))
                    startSize = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 0.012f, 0.024f)
                    startSpeed = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 0.25f, 0.55f)
                    lifetime = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 1.1f, 1.7f)
                    isMotionEnabled = true
                    acceleration = Vector3(0.08f * sign, -0.35f, 0f)
                    material.apply {
                        materialType = ParticleMaterialType.DEFAULT_UNLIT
                        blendingMode = ParticleBlendingMode.ALPHA
                        loadParticleTexture("snowflake_crystal.png")?.let { baseColorMap = it }
                    }
                }
            },
        )
        root.addChild(dropBurst)

        treeRustleJob?.cancel()
        treeRustleJob = scope.launch {
            var elapsed = 0f
            var lastNs = System.nanoTime()
            try {
                while (isActive && elapsed < 1.40f) {
                    val now = System.nanoTime()
                    val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    lastNs = now
                    elapsed += dt
                    val decay = exp(-2.7f * elapsed)
                    tiers.forEachIndexed { idx, tier ->
                        val phase = elapsed - idx * 0.12f
                        val amp = 1.0f + idx * 0.95f
                        tier.components.get<TransformComponent>()?.eulerAngles = EulerAngles(
                            pitch = amp * 0.55f * decay * sin(phase * 11.5f),
                            roll = amp * sign * decay * sin(phase * 10.0f),
                        )
                    }
                    delay(33)
                }
            } finally {
                tiers.forEach { it.components.get<TransformComponent>()?.eulerAngles = EulerAngles(0f, 0f, 0f) }
                delay(500)
                dropBurst.enabled = false
                dropBurst.removeFromParent()
            }
        }
    }

    /** Public gesture hook: raise hand to summon an ice-blue magic ripple and start pure snowfall. */
    fun triggerRaiseHandSnowMagic() {
        audioSynth.playPlaceChime(scope)
        setWeatherEnabled(true)
        status.value = "❄️ 魔法唤雪！冰晶波纹自树顶荡开，室内飘雪已开启 ✨"
        val ringMat = UnlitMaterial.create().apply {
            setBlendingMode(BlendingMode.ADD)
            setDepthWrite(false)
            setBaseColor(Color4(0.55f, 0.85f, 1.0f, 1f))
            setOpacity(0.65f)
        }
        val ring = Entity()
        place(ring, TREE_POSITION + Vector3(0f, 2.05f, 0f))
        ring.components.set(ModelComponent(MeshResource.createTorus(0.18f, 0.012f), ringMat))
        root.addChild(ring)
        scope.launch {
            try {
                animateSmooth(1.10f) { p, _ ->
                    val ease = 1f - (1f - p) * (1f - p)
                    val sc = 1.0f + 6.5f * ease
                    ring.components.get<TransformComponent>()?.scaleVector = Vector3(sc, sc, sc)
                    ringMat.setOpacity(0.65f * (1f - p))
                }
            } finally {
                ring.removeFromParent()
            }
        }
    }

    /** One-tap reset: returns scene to clean bare-tree initial state for repeated demos. */
    fun resetSceneToCleanState() {
        decorations.keys.toList().forEach { it.removeFromParent() }
        decorations.clear()
        hung.clear()
        hungIds.clear()
        occupiedSlots.clear()
        ornamentRigs.clear()
        redGiftUnboxCount = 0
        goldGiftUnboxCount = 0
        trayOpenedOnce = false

        if (lightsInstalled.value) uninstallFairyLights()
        if (musicBoxRunning.value) setMusicBoxRunning(false)
        if (weatherEnabled.value) setWeatherEnabled(false)
        if (panelOpen.value) setPanelOpen(false)

        miracleJob?.cancel()
        miracleActive.value = false
        miracleCardEntity.enabled = false
        miracleCardMat?.setOpacity(0f)
        miracleGodRaysGroup?.enabled = false
        miracleStardustEmitter?.components?.get<ParticleComponent>()?.isEmitting = false
        keyLightEntity?.components?.get<DirectionalLightComponent>()?.intensity = 1800f

        wishStars.value = List(5) { false }
        wishCount.value = 0
        progress.value = 0
        isCompleted.value = false
        photoMode.value = false
        propsPanel?.enabled = true
        bubblePanel?.enabled = true

        treeHeightOffset = 0f
        treeYawDeg = 0f
        treeYawSpeed = 0f
        place(tree, TREE_POSITION)

        musicGuideRing?.enabled = true
        waveHintIcon?.enabled = true
        snowmanState.value = SnowmanState.IDLE
        status.value = "🧹 已一键整理复位：客厅恢复素树初态，可重新开始布置 ✨"
    }

    fun adjustTreeHeight(deltaMeters: Float) {
        treeHeightOffset = (treeHeightOffset + deltaMeters).coerceIn(-0.18f, 0.22f)
        tree.components.get<TransformComponent>()?.setPosition(TREE_POSITION + Vector3(0f, treeHeightOffset, 0f))
        status.value = "🎄 圣诞树高度已微调（${"%+.2f".format(treeHeightOffset)}m）"
    }

    fun adjustTreeRotation(deltaYawDeg: Float) {
        treeYawDeg = (treeYawDeg + deltaYawDeg + 360f) % 360f
        tree.components.get<TransformComponent>()?.eulerAngles = EulerAngles(yaw = treeYawDeg)
        status.value = "🎄 圣诞树朝向已微调（${treeYawDeg.toInt()}°）"
    }

    // ---- private: snowman skeletal idle / pose / animation ----
    private fun spawnMenuOrb() {
        val coreMat = PhysicallyBasedMaterial.create().apply {
            setBaseColor(Color4(0.96f, 0.78f, 0.28f, 1f))
            setMetallic(0.85f)
            setRoughness(0.18f)
        }
        val ringMat = UnlitMaterial.create().apply {
            setBlendingMode(BlendingMode.ADD)
            setDepthWrite(false)
            setBaseColor(Color4(1.0f, 0.88f, 0.45f, 1f))
            setOpacity(0.55f)
        }
        val core = Entity()
        core.components.set(ModelComponent(MeshResource.createSphere(0.038f), coreMat))
        menuOrbEntity.addChild(core)
        val ring = Entity()
        ring.components.set(ModelComponent(MeshResource.createTorus(0.056f, 0.006f), ringMat))
        menuOrbEntity.addChild(ring)

        place(menuOrbEntity, Vector3(-0.42f, 0.88f, -1.35f))
        menuOrbEntity.components.set(
            CollisionComponent(
                collisionShape = listOf(ShapeResource.createBox(Vector3(0.18f, 0.18f, 0.18f))),
                physicsMaterial = PhysicsMaterialResource(),
            ),
        )
        menuOrbEntity.components.set(InteractableComponent())
        menuOrbEntity.components.set(HoverEffectComponent())
        root.addChild(menuOrbEntity)
    }

    private fun spawnPanelWindowChrome() {
        val barMat = UnlitMaterial.create().apply {
            setBlendingMode(BlendingMode.FADE)
            setBaseColor(Color4(0.94f, 0.95f, 0.98f, 1f))
            setOpacity(0.65f)
        }
        val barMesh = MeshResource.createBox(Vector3(0.16f, 0.008f, 0.006f), 0.004f)
        val barVisual = Entity()
        barVisual.components.set(ModelComponent(barMesh, barMat))
        panelDragBar.addChild(barVisual)
        place(panelDragBar, Vector3(0f, -0.15f, 0.005f))
        panelDragBar.components.set(
            CollisionComponent(
                collisionShape = listOf(ShapeResource.createBox(Vector3(0.22f, 0.055f, 0.055f))),
                physicsMaterial = PhysicsMaterialResource(),
            ),
        )
        panelDragBar.components.set(InteractableComponent())
        panelDragBar.components.set(HoverEffectComponent())
        propsAnchor.addChild(panelDragBar)

        val closeMat = UnlitMaterial.create().apply {
            setBlendingMode(BlendingMode.FADE)
            setBaseColor(Color4(0.82f, 0.32f, 0.32f, 1f))
            setOpacity(0.72f)
        }
        val closeVisual = Entity()
        closeVisual.components.set(ModelComponent(MeshResource.createSphere(0.009f), closeMat))
        panelCloseBtn.addChild(closeVisual)
        place(panelCloseBtn, Vector3(-0.13f, -0.15f, 0.005f))
        panelCloseBtn.components.set(
            CollisionComponent(
                collisionShape = listOf(ShapeResource.createBox(Vector3(0.055f, 0.055f, 0.055f))),
                physicsMaterial = PhysicsMaterialResource(),
            ),
        )
        panelCloseBtn.components.set(InteractableComponent())
        panelCloseBtn.components.set(HoverEffectComponent())
        propsAnchor.addChild(panelCloseBtn)
    }

    private fun spawnHandTrails() {
        fun makeTrail(texName: String, c1: Color4, c2: Color4, additive: Boolean): Entity {
            val e = Entity()
            e.components.set(
                ParticleComponent().apply {
                    isEmitting = false
                    isLoop = true
                    emitterShape = ParticleEmitterShape(
                        type = ParticleEmitterShapeType.SPHERE,
                        size = Vector3(0.015f, 0.015f, 0.015f),
                        emissionLocation = ParticleEmissionLocation.VOLUME,
                        vertexCount = Int3(2, 2, 2),
                        emissionSpace = ParticleEmissionSpace.WORLD,
                        emissionDirection = Vector3(0f, 1f, 0f),
                        radialSpan = 360f,
                        torusInnerRadius = 0f,
                    )
                    birthRateFull = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.CONSTANT, 16f)
                    mainSimulation.apply {
                        startColor = ParticleColorVaryingProperty(ParticleVaryingPropertyType.RANDOM, c1, c2)
                        startSize = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 0.007f, 0.015f)
                        startSpeed = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 0.03f, 0.10f)
                        lifetime = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.RANDOM, 0.45f, 0.75f)
                        isMotionEnabled = true
                        acceleration = Vector3(0f, -0.04f, 0f)
                        material.apply {
                            materialType = ParticleMaterialType.DEFAULT_UNLIT
                            blendingMode = if (additive) ParticleBlendingMode.ADDITIVE else ParticleBlendingMode.ALPHA
                            loadParticleTexture(texName)?.let { baseColorMap = it }
                        }
                    }
                },
            )
            root.addChild(e)
            return e
        }
        fun makeTipOrb(color: Color4): Entity {
            val mat = UnlitMaterial.create().apply {
                setBlendingMode(BlendingMode.ADD)
                setDepthWrite(false)
                setBaseColor(color)
                setOpacity(0.55f)
            }
            val orb = Entity()
            orb.components.set(ModelComponent(MeshResource.createSphere(0.0045f), mat))
            orb.enabled = false
            root.addChild(orb)
            return orb
        }
        leftHandTrail = makeTrail(
            "stardust_gold.png",
            Color4(1.0f, 0.86f, 0.35f, 0.95f),
            Color4(1.0f, 0.98f, 0.78f, 0.90f),
            additive = true,
        )
        rightHandTrail = makeTrail(
            "snowflake_crystal.png",
            Color4(0.85f, 0.95f, 1.0f, 0.95f),
            Color4(1.0f, 1.0f, 1.0f, 0.90f),
            additive = false,
        )
        leftTipOrb = makeTipOrb(Color4(1.0f, 0.86f, 0.35f, 1f))
        rightTipOrb = makeTipOrb(Color4(0.65f, 0.90f, 1.0f, 1f))
    }

    private fun startHandTrackingLoop() {
        var handTrackingReady = false
        var loopStartMs = System.currentTimeMillis()

        fun tryStartHandProvider(): Boolean {
            return try {
                val provider = HandTrackingProvider()
                val support = provider.supportState
                if (support != DataProvider.SupportState.SUPPORTED) {
                    handPermissionMissing.value = support == DataProvider.SupportState.WITHOUT_PERMISSION
                    handTrackingStatus.value = when (support) {
                        DataProvider.SupportState.WITHOUT_PERMISSION -> "⚠️ 请允许「手势追踪」权限以开启挥手魔法"
                        DataProvider.SupportState.NOT_IN_FULL_SPACE -> "⚠️ 当前非全空间模式，手势受限"
                        else -> "ℹ️ 手势状态：$support"
                    }
                    false
                } else {
                    val res = provider.start()
                    handProvider = provider
                    handPermissionMissing.value = false
                    loopStartMs = System.currentTimeMillis()
                    Log.i(TAG, "HandTracking support=$support start=$res state=${provider.state}")
                    handTrackingStatus.value = "✋ 手势追踪已开启（移动手指可见拖痕）"
                    true
                }
            } catch (t: Throwable) {
                Log.w(TAG, "HandTrackingProvider init retry: ${t.message}")
                false
            }
        }

        handTrackingReady = tryStartHandProvider()
        scope.launch {
            var prevLeft: Vector3? = null
            var prevRight: Vector3? = null
            var leftStartPos: Vector3? = null
            var rightStartPos: Vector3? = null
            var leftLastDirX = 0f
            var rightLastDirX = 0f
            var lastNs = System.nanoTime()
            while (isActive) {
                if (!handTrackingReady) {
                    handTrackingReady = tryStartHandProvider()
                    if (!handTrackingReady) {
                        delay(800L)
                        lastNs = System.nanoTime()
                        continue
                    }
                }
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.01f, 0.08f)
                lastNs = nowNs
                val data = try {
                    handProvider?.latestData
                } catch (_: Throwable) {
                    null
                }
                val camY = cameraTracker?.components?.get<TransformComponent>()?.position?.y
                    ?.takeIf { it > 0.2f } ?: 1.35f
                val nowMs = System.currentTimeMillis()

                fun processHand(pos: Vector3?, prev: Vector3?, trail: Entity?, orb: Entity?, isLeft: Boolean): Vector3? {
                    if (pos == null || (pos.x == 0f && pos.y == 0f && pos.z == 0f)) {
                        trail?.components?.get<ParticleComponent>()?.isEmitting = false
                        orb?.enabled = false
                        if (isLeft) { leftStartPos = null; leftLastDirX = 0f } else { rightStartPos = null; rightLastDirX = 0f }
                        return null
                    }
                    orb?.enabled = true
                    orb?.components?.get<TransformComponent>()?.setPosition(pos)
                    trail?.components?.get<TransformComponent>()?.setPosition(pos)
                    val p = prev ?: run {
                        if (isLeft) leftStartPos = pos else rightStartPos = pos
                        return pos
                    }
                    val dx = pos.x - p.x
                    val dy = pos.y - p.y
                    val dz = pos.z - p.z
                    val stepDist = sqrt(dx * dx + dy * dy + dz * dz)
                    if (stepDist > 0.30f) {
                        if (isLeft) { leftStartPos = pos; leftLastDirX = 0f } else { rightStartPos = pos; rightLastDirX = 0f }
                        return pos
                    }
                    val speed = stepDist / dt
                    trail?.components?.get<ParticleComponent>()?.isEmitting = speed > 0.035f

                    val lastDirX = if (isLeft) leftLastDirX else rightLastDirX
                    val reversed = (dx * lastDirX) < -0.002f
                    if (speed < 0.75f || reversed) {
                        if (isLeft) { leftStartPos = pos; leftLastDirX = dx } else { rightStartPos = pos; rightLastDirX = dx }
                    } else if (isLeft) {
                        if (leftStartPos == null) leftStartPos = pos
                        leftLastDirX = dx
                    } else {
                        if (rightStartPos == null) rightStartPos = pos
                        rightLastDirX = dx
                    }

                    val anchor = (if (isLeft) leftStartPos else rightStartPos) ?: pos
                    val netDx = pos.x - anchor.x
                    val netDy = pos.y - anchor.y
                    val vx = dx / dt
                    val vy = dy / dt
                    if (nowMs - loopStartMs >= 3500L) {
                        val isSkyWave = pos.y > camY + 0.28f &&
                            ((vy > 0.70f && netDy >= 0.32f) || (kotlin.math.abs(vx) > 1.50f && kotlin.math.abs(netDx) >= 0.45f))
                        val isSideWave = kotlin.math.abs(vx) > 1.85f && kotlin.math.abs(netDx) >= 0.52f
                        if ((isSkyWave || isSideWave) && magicStage.value < 5 && nowMs - lastHandShakeMs > 3200L) {
                            lastHandShakeMs = nowMs
                            leftStartPos = pos; rightStartPos = null
                            advanceMagicStage()
                            Log.i(TAG, "Wave triggered stage=${magicStage.value} netDx=$netDx netDy=$netDy vx=$vx vy=$vy")
                        } else if (isSkyWave && magicStage.value >= 5 && nowMs - lastSkyWaveMs > 3200L) {
                            lastSkyWaveMs = nowMs
                            leftStartPos = pos; rightStartPos = null
                            toggleNightTownMode()
                            Log.i(TAG, "Sky wave toggled nightTown=${nightTownMode.value} netDx=$netDx netDy=$netDy")
                        } else if (isSideWave && nowMs - lastHandShakeMs > 3200L) {
                            lastHandShakeMs = nowMs
                            leftStartPos = pos; rightStartPos = null
                            triggerWaveShakeTree(vx)
                        }
                    }
                    return pos
                }

                val leftTip = data?.left?.joint(HandJoint.Index.INDEX_TIP)?.position
                val rightTip = data?.right?.joint(HandJoint.Index.INDEX_TIP)?.position
                prevLeft = processHand(leftTip, prevLeft, leftHandTrail, leftTipOrb, true)
                prevRight = processHand(rightTip, prevRight, rightHandTrail, rightTipOrb, false)

                // Direct pinch-grab with right hand & both-hands-pinch to summon panel
                val leftThumb = data?.left?.joint(HandJoint.Index.THUMB_TIP)?.position
                val leftPinchDist = if (leftTip != null && leftThumb != null) {
                    val dx = leftTip.x - leftThumb.x
                    val dy = leftTip.y - leftThumb.y
                    val dz = leftTip.z - leftThumb.z
                    sqrt(dx * dx + dy * dy + dz * dz)
                } else 1f
                val isLeftPinching = (data?.leftPinch?.pinchValue ?: 0f) > 0.72f || leftPinchDist < 0.028f

                val rightThumb = data?.right?.joint(HandJoint.Index.THUMB_TIP)?.position
                val pinchDist = if (rightTip != null && rightThumb != null) {
                    val dx = rightTip.x - rightThumb.x
                    val dy = rightTip.y - rightThumb.y
                    val dz = rightTip.z - rightThumb.z
                    sqrt(dx * dx + dy * dy + dz * dz)
                } else 1f
                val isPinching = (data?.rightPinch?.pinchValue ?: 0f) > 0.72f || pinchDist < 0.028f
                if (isPinching && rightTip != null) {
                    val localStageTip = Vector3(
                        (rightTip.x - sceneOffset.x) / sceneScale,
                        (rightTip.y - sceneOffset.y) / sceneScale,
                        (rightTip.z - sceneOffset.z) / sceneScale,
                    )
                    if (handGrabbedTarget == null) {
                        val candidate = decorations.keys.firstOrNull { ent ->
                            if (hung.contains(ent)) return@firstOrNull false
                            val ep = ent.components.get<TransformComponent>()?.position ?: return@firstOrNull false
                            val ddx = ep.x - localStageTip.x
                            val ddy = ep.y - localStageTip.y
                            val ddz = ep.z - localStageTip.z
                            sqrt(ddx * ddx + ddy * ddy + ddz * ddz) < 0.34f
                        }
                        if (candidate != null) {
                            handGrabbedTarget = candidate
                            onDragStart(candidate)
                        }
                    } else {
                        val grabbed = handGrabbedTarget!!
                        grabbed.components.get<TransformComponent>()?.setPosition(localStageTip)
                        val match = findNearestFreeSlot(rootToTreeLocal(localStageTip), maxDist = 0.45f)
                        if (match != null) {
                            snapPreviewEntity?.enabled = true
                            snapPreviewEntity?.components?.get<TransformComponent>()?.setPosition(match.second)
                        } else {
                            snapPreviewEntity?.enabled = false
                        }
                    }
                } else if (handGrabbedTarget != null) {
                    val grabbed = handGrabbedTarget!!
                    handGrabbedTarget = null
                    finishDrag(grabbed)
                }
                delay(if (leftTip != null || rightTip != null) 40L else 80L)
            }
        }
    }

    private fun cacheSnowmanRestPose() {
        // Articulated child nodes (Snowman_Torso, Snowman_Head, Snowman_Arm_L, Snowman_Arm_R) start at Euler (0,0,0)
    }

    private fun startSnowmanIdle() {
        scope.launch {
            var animTime = 0f
            var lastNs = System.nanoTime()
            val omega = (2.0 * PI / 4.2).toFloat()
            while (isActive) {
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = now

                val snowmanHeadWorld = sceneOffset + SNOWMAN_POSITION + Vector3(0f, 0.92f, 0f)
                val camPos = cameraTracker?.components?.get<TransformComponent>()?.position
                if (camPos != null && (camPos.x != 0f || camPos.y != 0f || camPos.z != 0f)) {
                    audioSynth.updateListenerPosition(camPos)
                    val dx = camPos.x - snowmanHeadWorld.x
                    val dy = camPos.y - snowmanHeadWorld.y
                    val dz = camPos.z - snowmanHeadWorld.z
                    val horiz = sqrt(dx * dx + dz * dz).coerceAtLeast(0.05f)
                    val targetYaw = ((atan2(dx, dz) * 180.0 / PI).toFloat()).coerceIn(-38f, 38f)
                    val targetPitch = ((-atan2(dy, horiz) * 180.0 / PI).toFloat()).coerceIn(-18f, 18f)
                    val lerpAlpha = (dt * 4.5f).coerceIn(0f, 1f)
                    headLookYaw += (targetYaw - headLookYaw) * lerpAlpha
                    headLookPitch += (targetPitch - headLookPitch) * lerpAlpha

                    val dist = sqrt(dx * dx + dy * dy + dz * dz)
                    val nowMs = System.currentTimeMillis()
                    if (dist <= 0.85f &&
                        nowMs - lastProximityWhisperMs > 18_000L &&
                        !actionMutex.isLocked &&
                        !photoMode.value
                    ) {
                        lastProximityWhisperMs = nowMs
                        reactCurious("嘘～你靠得好近呀！拆开红金礼盒能拿到隐藏彩蛋挂件哦！🤫✨")
                    }
                }

                if (!actionMutex.isLocked) {
                    animTime += dt
                    setJointDelta("Body", pitch = 1.6f * sin(animTime * omega), roll = 2.4f * sin(animTime * omega * 0.5f))
                    setJointDelta(
                        "Head",
                        pitch = headLookPitch + 1.8f * sin(animTime * omega * 0.85f),
                        yaw = headLookYaw + 3.5f * sin(animTime * omega * 0.45f),
                        roll = 2.0f * sin(animTime * omega * 0.6f),
                    )
                    setJointDelta("Arm_L", pitch = -3f * sin(animTime * omega * 0.7f), roll = 4.5f * sin(animTime * omega * 0.7f))
                    setJointDelta("Arm_R", pitch = 3f * sin(animTime * omega * 0.7f), roll = -4.5f * sin(animTime * omega * 0.7f))
                }
                delay(50)
            }
        }
    }

    private fun setJointDelta(
        jointName: String,
        pitch: Float = 0f,
        yaw: Float = 0f,
        roll: Float = 0f,
    ) {
        val node = when (jointName) {
            "Body" -> snowmanTorso
            "Head" -> snowmanHead
            "Arm_L" -> snowmanArmL
            "Arm_R" -> snowmanArmR
            else -> null
        }
        node?.components?.get<TransformComponent>()?.eulerAngles = EulerAngles(pitch = pitch, yaw = yaw, roll = roll)
    }

    private fun resetSnowmanJoints() {
        listOf(snowmanTorso, snowmanHead, snowmanArmL, snowmanArmR).forEach { node ->
            node?.components?.get<TransformComponent>()?.eulerAngles = EulerAngles(0f, 0f, 0f)
        }
    }

    private suspend fun animateSmooth(durationSec: Float, onFrame: (progress: Float, env: Float) -> Unit) {
        var elapsed = 0f
        var lastNs = System.nanoTime()
        while (elapsed < durationSec) {
            val now = System.nanoTime()
            val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNs = now
            elapsed += dt
            val p = (elapsed / durationSec).coerceIn(0f, 1f)
            val env = sin(p * PI).toFloat()
            onFrame(p, env)
            delay(50)
        }
    }

    private suspend fun performAction(action: SnowmanAction) {
        actionMutex.withLock {
            val actionName = when (action) {
                SnowmanAction.WAVE -> "挥手"
                SnowmanAction.NOD -> "点头"
                SnowmanAction.SWAY -> "身体左右晃"
                SnowmanAction.BLINK -> "眨眼"
            }
            actionLabel.value = "正在$actionName"
            snowman.components.get<AccessibilityComponent>()?.value = "正在$actionName"
            try {
                when (action) {
                    SnowmanAction.WAVE -> {
                        animateSmooth(1.8f) { p, env ->
                            val wave = sin(p * 3.5f * 2f * PI).toFloat() * env
                            // Roll outward/upward away from torso so arms never clip
                            setJointDelta("Arm_R", pitch = -16f * env, roll = -32f * env - 14f * kotlin.math.abs(wave))
                            setJointDelta("Arm_L", pitch = -6f * env, roll = 10f * env)
                            setJointDelta("Head", yaw = 10f * wave, roll = 8f * env)
                            setJointDelta("Body", roll = 3.2f * env)
                        }
                    }
                    SnowmanAction.NOD -> {
                        animateSmooth(1.3f) { p, env ->
                            val nod = sin(p * 2f * 2f * PI).toFloat() * env
                            setJointDelta("Head", pitch = 16f * nod + 4f * env, roll = 4f * env)
                            setJointDelta("Body", pitch = 3.0f * nod)
                            setJointDelta("Arm_L", roll = 10f * env)
                            setJointDelta("Arm_R", roll = -10f * env)
                        }
                    }
                    SnowmanAction.SWAY -> {
                        animateSmooth(1.8f) { p, env ->
                            val sway = sin(p * 2.5f * 2f * PI).toFloat() * env
                            val bounce = kotlin.math.abs(sway)
                            setJointDelta("Body", pitch = -3f * env, roll = 4.5f * sway)
                            setJointDelta("Head", pitch = -6f * env, roll = -6f * sway)
                            setJointDelta("Arm_L", pitch = -16f * env, roll = 30f * env + 14f * bounce)
                            setJointDelta("Arm_R", pitch = -16f * env, roll = -30f * env - 14f * bounce)
                        }
                    }
                    SnowmanAction.BLINK -> {
                        repeat(2) {
                            eyelids.forEach { it.enabled = true }
                            delay(130)
                            eyelids.forEach { it.enabled = false }
                            delay(190)
                        }
                    }
                }
            } finally {
                eyelids.forEach { it.enabled = false }
                resetSnowmanJoints()
                setSnowmanPose()
            }
            actionLabel.value = "刚完成$actionName"
            snowman.components.get<AccessibilityComponent>()?.value = "刚完成$actionName"
        }
    }

    private fun setSnowmanPose(
        xOffset: Float = 0f,
        yOffset: Float = 0f,
        yaw: Float = 0f,
        pitch: Float = 0f,
        roll: Float = 0f,
        scaleY: Float = 1f,
    ) {
        val transform = snowman.components.get<TransformComponent>() ?: return
        transform.setPosition(SNOWMAN_POSITION + Vector3(xOffset, yOffset, 0f))
        transform.eulerAngles = EulerAngles(pitch = pitch, yaw = yaw, roll = roll)
        transform.scaleVector = Vector3(1f, scaleY, 1f)
    }

    private enum class SnowmanAction { WAVE, NOD, SWAY, BLINK }
}

internal suspend fun buildChristmasWorld(context: Context): ChristmasWorld {
    val root = Entity()
    place(root, Vector3.ZERO)

    val sceneStage = Entity()
    place(sceneStage, Vector3(0f, 0f, -2.05f))
    root.addChild(sceneStage)

    val tree = Entity()
    place(tree, TREE_POSITION, scale = Vector3(TREE_SCALE, TREE_SCALE, TREE_SCALE))
    sceneStage.addChild(tree)
    loadModel(TREE_ASSET)?.let(tree::addChild)
    val treeShape = ShapeResource.createBox(Vector3(1.10f, 1.55f, 1.10f))
        .offsetByTranslation(Vector3(0f, 0.85f, 0f))
    tree.components.set(
        CollisionComponent(
            collisionShape = listOf(treeShape),
            physicsMaterial = PhysicsMaterialResource(),
        ),
    )
    tree.components.set(InteractableComponent())

    // Physical music box toggle switch at front of tree base
    val musicBoxSwitch = Entity()
    place(musicBoxSwitch, Vector3(0f, 0.05f, 0.44f))
    val baseMat = PhysicallyBasedMaterial.create().apply {
        setBaseColor(Color4(0.85f, 0.65f, 0.22f, 1f))
        setMetallic(0.8f)
        setRoughness(0.25f)
    }
    val knobMat = PhysicallyBasedMaterial.create().apply {
        setBaseColor(Color4(0.82f, 0.12f, 0.14f, 1f))
        setRoughness(0.35f)
    }
    val switchBase = Entity()
    switchBase.components.set(ModelComponent(MeshResource.createCylinder(0.032f, 0.055f), baseMat))
    musicBoxSwitch.addChild(switchBase)
    val musicBoxKnob = Entity()
    place(musicBoxKnob, Vector3(0f, 0.036f, 0f))
    musicBoxKnob.components.set(ModelComponent(MeshResource.createCylinder(0.022f, 0.032f), knobMat))
    musicBoxSwitch.addChild(musicBoxKnob)
    musicBoxSwitch.components.set(
        CollisionComponent(
            collisionShape = listOf(ShapeResource.createBox(Vector3(0.14f, 0.10f, 0.14f))),
            physicsMaterial = PhysicsMaterialResource(),
        ),
    )
    musicBoxSwitch.components.set(InteractableComponent())
    musicBoxSwitch.components.set(HoverEffectComponent())
    tree.addChild(musicBoxSwitch)

    val snowman = Entity()
    place(snowman, SNOWMAN_POSITION, EulerAngles(yaw = SNOWMAN_YAW))
    sceneStage.addChild(snowman)
    loadModel(SNOWMAN_ASSET)?.let(snowman::addChild)
    val snowmanShape = ShapeResource.createBox(Vector3(1.35f, 1.20f, 0.70f))
        .offsetByTranslation(Vector3(0f, 0.60f, 0.02f))
    snowman.components.set(
        CollisionComponent(
            collisionShape = listOf(snowmanShape),
            physicsMaterial = PhysicsMaterialResource(),
        ),
    )
    snowman.components.set(InteractableComponent())

    // Independent clickable trigger on snowman's carrot nose
    val snowmanNose = Entity()
    place(snowmanNose, Vector3(0f, 0.855f, 0.21f))
    snowmanNose.components.set(
        CollisionComponent(
            collisionShape = listOf(ShapeResource.createBox(Vector3(0.14f, 0.14f, 0.18f))),
            physicsMaterial = PhysicsMaterialResource(),
        ),
    )
    snowmanNose.components.set(InteractableComponent())
    snowmanNose.components.set(HoverEffectComponent())
    snowman.addChild(snowmanNose)

    val crate = Entity()
    place(crate, CRATE_POSITION)
    crate.enabled = false
    sceneStage.addChild(crate)
    loadModel(GIFT_RED_ASSET)?.let(crate::addChild)
    val crateShape = ShapeResource.createBox(Vector3(0.36f, 0.40f, 0.36f))
        .offsetByTranslation(Vector3(0f, 0.20f, 0f))
    crate.components.set(
        CollisionComponent(
            collisionShape = listOf(crateShape),
            physicsMaterial = PhysicsMaterialResource(),
        ),
    )
    crate.components.set(InteractableComponent())

    val goldGift = Entity()
    place(goldGift, GOLD_GIFT_POSITION, EulerAngles(yaw = 22f))
    goldGift.enabled = false
    sceneStage.addChild(goldGift)
    loadModel(GIFT_GOLD_ASSET)?.let(goldGift::addChild)
    goldGift.components.set(
        CollisionComponent(
            collisionShape = listOf(ShapeResource.createBox(Vector3(0.29f, 0.34f, 0.29f)).offsetByTranslation(Vector3(0f, 0.17f, 0f))),
            physicsMaterial = PhysicsMaterialResource(),
        ),
    )
    goldGift.components.set(InteractableComponent())

    val propsAnchor = Entity()
    place(propsAnchor, Vector3(-0.20f, 0.92f, -0.78f), EulerAngles(yaw = 10f), Vector3(1.0f, 1.0f, 1.0f))
    root.addChild(propsAnchor)

    val bubbleAnchor = Entity()
    place(bubbleAnchor, BUBBLE_POSITION)
    root.addChild(bubbleAnchor)

    val (keyLight, treeCoreLight) = buildLighting(root)
    return ChristmasWorld(
        context,
        root,
        sceneStage,
        tree,
        crate,
        goldGift,
        snowman,
        musicBoxSwitch,
        snowmanNose,
        musicBoxKnob,
        propsAnchor,
        bubbleAnchor,
        keyLight,
        treeCoreLight,
    )
}

private suspend fun loadModel(asset: String): Entity? = try {
    Entity.loadSuspend(asset)
} catch (_: Exception) {
    null
}

private fun buildLighting(scene: Entity): Pair<Entity, Entity> {
    val keyLight = directionalLight(
        scene,
        EulerAngles(pitch = -36f, yaw = -24f),
        Color4(1.0f, 0.92f, 0.82f, 1f),
        1520f,
    )
    val treeCore = Entity()
    treeCore.enabled = false
    return keyLight to treeCore
}

private fun directionalLight(
    parent: Entity,
    rotation: EulerAngles,
    color: Color4,
    intensity: Float,
): Entity {
    val entity = Entity()
    place(entity, Vector3.ZERO, rotation)
    entity.components.set(DirectionalLightComponent(color, intensity))
    parent.addChild(entity)
    return entity
}

private fun pointLight(
    parent: Entity,
    position: Vector3,
    color: Color4,
    intensity: Float,
    radius: Float,
): Entity {
    val entity = Entity()
    place(entity, position)
    entity.components.set(PointLightComponent(color, intensity, radius))
    parent.addChild(entity)
    return entity
}

private fun place(
    entity: Entity,
    position: Vector3,
    rotation: EulerAngles = EulerAngles(),
    scale: Vector3 = Vector3(1f, 1f, 1f),
) {
    entity.components.get<TransformComponent>()?.apply {
        setPosition(position)
        eulerAngles = rotation
        scaleVector = scale
    }
}
