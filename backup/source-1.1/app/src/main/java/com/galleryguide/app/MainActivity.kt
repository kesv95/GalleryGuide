package com.galleryguide.app

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel

/** 화면이 다시 만들어져도 진행 상황을 유지합니다. */
class AppViewModel : ViewModel() {
    /** 연습 중이 아니면 null */
    var practice by mutableStateOf<PracticeState?>(null)

    /** 무엇을 할지(새 앨범/있는 앨범) 묻는 중이면 그 목적, 아니면 null */
    var asking by mutableStateOf<Purpose?>(null)

    /** '실제로 해보기'에서 고른 방법 */
    var realRoute by mutableStateOf(Route.NEW_ALBUM)

    /** '실제로 해보기' 설정 화면을 보고 있는지 */
    var showSetup by mutableStateOf(false)

    /** 설정 그림을 따라 하는 중이면 그 상태, 아니면 null */
    var setupWalk by mutableStateOf<SetupState?>(null)

    /** 진짜 설정 화면을 열어 본 적이 있는지 */
    var triedSettings by mutableStateOf(false)

    /** 연습을 한 번이라도 끝냈는지 */
    var practiceDone by mutableStateOf(false)

    /** 접근성 서비스가 켜져 있는지 */
    var guideEnabled by mutableStateOf(false)
}

class MainActivity : ComponentActivity() {
    private val model: AppViewModel by viewModels()
    private lateinit var voice: Voice
    private val prefs by lazy { getSharedPreferences("settings", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 밝은 배경에서 상단 시계와 배터리 표시가 보이도록 설정합니다.
        val bars = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        voice = Voice(this)
        model.practiceDone = prefs.getBoolean(KEY_PRACTICE_DONE, false)
        setContent {
            App(
                model, voice,
                onPracticeDone = ::savePracticeDone,
                onRealRoute = ::tryForReal,
                onStartGuide = ::openGallery,
                onOpenAccessibility = {
                    model.triedSettings = true
                    open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                },
                onOpenAppInfo = {
                    open(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", packageName, null),
                        ),
                    )
                },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        // 앱으로 돌아오면 갤러리 안내를 끝냅니다.
        GuideService.stop()
        voice.reload()
        model.guideEnabled = GuideService.isEnabled(this)
    }

    override fun onStop() {
        super.onStop()
        voice.stop()
    }

    override fun onDestroy() {
        voice.shutdown()
        super.onDestroy()
    }

    private fun savePracticeDone() {
        model.practiceDone = true
        prefs.edit().putBoolean(KEY_PRACTICE_DONE, true).apply()
    }

    private fun tryForReal(route: Route) {
        voice.stop()
        model.realRoute = route
        model.asking = null
        if (GuideService.isEnabled(this)) {
            openGallery()
        } else {
            model.setupWalk = null
            model.triedSettings = false
            model.showSetup = true
        }
    }

    private fun openGallery() {
        val gallery = packageManager.getLaunchIntentForPackage(GALLERY_PACKAGE)
        if (gallery == null) {
            Toast.makeText(this, "삼성 갤러리를 찾을 수 없어요.", Toast.LENGTH_LONG).show()
            return
        }
        voice.stop()
        model.showSetup = false
        model.setupWalk = null
        GuideService.start(model.realRoute)
        startActivity(gallery.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun open(intent: Intent) {
        runCatching { startActivity(intent) }
            .onFailure { Toast.makeText(this, "설정 화면을 열 수 없어요.", Toast.LENGTH_LONG).show() }
    }

    private companion object {
        const val KEY_PRACTICE_DONE = "practice_done"
    }
}

@Composable
private fun App(
    model: AppViewModel,
    voice: Voice,
    onPracticeDone: () -> Unit,
    onRealRoute: (Route) -> Unit,
    onStartGuide: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit,
) {
    MaterialTheme(colorScheme = lightColorScheme(primary = Navy)) {
        Surface(Modifier.fillMaxSize(), color = Color.White) {
            Box(Modifier.safeDrawingPadding().imePadding()) {
                val state = model.practice
                val asking = model.asking
                // 연습을 그만두고 '무엇을 할지' 묻는 화면으로 갑니다.
                val ask = { purpose: Purpose ->
                    voice.stop()
                    model.practice = null
                    model.asking = purpose
                }
                when {
                    state != null -> {
                        val actions = PracticeActions(
                            update = { change -> model.practice = model.practice?.let(change) },
                            back = { model.practice = model.practice?.back() },
                            exit = {
                                voice.stop()
                                model.practice = null
                            },
                            restart = { ask(Purpose.PRACTICE) },
                            repeatVoice = { model.practice?.let { voice.speak(it.message) } },
                            tryForReal = { ask(Purpose.REAL) },
                        )
                        BackHandler { actions.back() }
                        // 단계가 바뀌거나 잘못 눌렀을 때 안내를 읽어 줍니다.
                        LaunchedEffect(state.step, state.hintCount) {
                            if (state.step == Step.DONE) onPracticeDone()
                            voice.speak(state.message)
                        }
                        PracticeScreen(state, voice, actions)
                    }
                    asking != null -> {
                        BackHandler { model.asking = null }
                        LaunchedEffect(asking) { voice.speak(asking.question) }
                        RouteScreen(
                            asking, voice,
                            onChoose = { route ->
                                voice.stop()
                                if (asking == Purpose.PRACTICE) {
                                    model.asking = null
                                    model.practice = PracticeState.start(route)
                                } else {
                                    onRealRoute(route)
                                }
                            },
                            onBack = {
                                voice.stop()
                                model.asking = null
                            },
                        )
                    }
                    model.showSetup -> {
                        val setupActions = SetupActions(
                            setWalk = { next ->
                                if (next == null) voice.stop()
                                model.setupWalk = next
                            },
                            openAccessibility = onOpenAccessibility,
                            openAppInfo = onOpenAppInfo,
                            openGallery = onStartGuide,
                            exit = {
                                voice.stop()
                                model.setupWalk = null
                                model.showSetup = false
                            },
                        )
                        // 휴대폰의 뒤로 가기는 따라 하기에서는 한 단계 뒤로 갑니다.
                        BackHandler {
                            val walk = model.setupWalk
                            if (walk != null && !model.guideEnabled) {
                                setupActions.setWalk(walk.back())
                            } else {
                                setupActions.exit()
                            }
                        }
                        SetupScreen(model.guideEnabled, model.setupWalk, model.triedSettings, voice, setupActions)
                    }
                    else -> HomeScreen(
                        voice,
                        practiceDone = model.practiceDone,
                        onStartPractice = { ask(Purpose.PRACTICE) },
                        onReal = { ask(Purpose.REAL) },
                    )
                }
            }
        }
    }
}
