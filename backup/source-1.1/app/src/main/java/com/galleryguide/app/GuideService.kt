package com.galleryguide.app

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

const val GALLERY_PACKAGE = "com.sec.android.gallery3d"

private const val CHECK_INTERVAL_MS = 500L
private const val SESSION_LIMIT_MS = 10 * 60 * 1000L
private const val MAX_NODES = 800

/**
 * 삼성 갤러리 화면에서 눌러야 할 곳을 표시하는 접근성 서비스.
 * - '실제로 해보기'를 누른 동안에만 화면을 확인합니다.
 * - 화면의 글자와 누른 탭 이름은 안내에만 쓰고, 저장하거나 기록하거나 보내지 않습니다.
 * - 대신 눌러 주지 않습니다. 누르는 것은 항상 사용자입니다.
 */
class GuideService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var overlay: GuideOverlay? = null
    private var voice: Voice? = null
    private var memory = GuideMemory()
    private var startedAt = 0L

    private val check = object : Runnable {
        override fun run() {
            if (overlay == null) return
            if (SystemClock.elapsedRealtime() - startedAt > SESSION_LIMIT_MS) {
                finishGuide()
                return
            }
            refresh()
            handler.postDelayed(this, CHECK_INTERVAL_MS)
        }
    }

    override fun onServiceConnected() {
        instance = this
        if (requested) beginGuide()
    }

    /** 안내 중에 아래 탭을 누른 것을 알아차려, 안내를 바로 다음 단계로 바꿉니다. */
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (overlay == null || event?.eventType != AccessibilityEvent.TYPE_VIEW_CLICKED) return
        if (event.packageName?.toString() != GALLERY_PACKAGE) return
        // 화면이 바뀌는 중에는 누른 요소(source)를 받지 못할 수 있습니다. 그때는 이름만으로 판단합니다.
        val source = event.source
        val area = source?.let { node ->
            val bounds = Rect().also(node::getBoundsInScreen)
            Area(bounds.left, bounds.top, bounds.right, bounds.bottom)
        }
        val clicked = ScreenItem(
            text = event.text.joinToString(" ").trim(),
            description = event.contentDescription?.toString().orEmpty(),
        )
        // 탭의 이름은 누른 요소 자체나 그 안의 글자에 있습니다.
        val named = listOf(clicked) + source?.let { read(it) }.orEmpty()
        val screen = screenArea()
        val tab = named.firstNotNullOfOrNull { tappedTab(it.copy(area = area ?: Area.UNKNOWN), screen) } ?: return
        memory = memory.copy(tappedTab = tab)
    }

    /** 화면에 나와 있는 키보드의 위치. 글자는 읽지 않고 위치만 확인합니다. */
    private fun keyboardArea(): Area? {
        val keyboard = windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD } ?: return null
        val bounds = Rect().also(keyboard::getBoundsInScreen)
        if (bounds.isEmpty) return null
        return Area(bounds.left, bounds.top, bounds.right, bounds.bottom)
    }

    private fun screenArea(): Area {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        getSystemService(WindowManager::class.java).defaultDisplay.getRealMetrics(metrics)
        return Area(0, 0, metrics.widthPixels, metrics.heightPixels)
    }

    override fun onInterrupt() {
        voice?.stop()
    }

    override fun onDestroy() {
        finishGuide()
        if (instance === this) instance = null
        super.onDestroy()
    }

    private fun beginGuide() {
        finishGuide()
        requested = true
        memory = GuideMemory.start(requestedRoute)
        startedAt = SystemClock.elapsedRealtime()
        val speaker = Voice(this)
        voice = speaker
        overlay = GuideOverlay(
            this, speaker,
            onRestart = { restartWith(memory.route) },
            onDone = {
                memory = memory.copy(finished = true)
                refresh()
            },
            onNext = ::restartWith,
            onClose = ::finishGuide,
        )
        handler.postDelayed(check, CHECK_INTERVAL_MS)
    }

    /** 설명창을 새로 띄우고 고른 방법으로 처음부터 안내합니다. */
    private fun restartWith(route: Route) {
        memory = GuideMemory.start(route)
        startedAt = SystemClock.elapsedRealtime()
        overlay?.hide()
        refresh()
    }

    private fun finishGuide() {
        requested = false
        handler.removeCallbacks(check)
        overlay?.hide()
        overlay = null
        voice?.shutdown()
        voice = null
    }

    private fun refresh() {
        val current = overlay ?: return
        val root = rootInActiveWindow
        // 갤러리가 아닌 화면에서는 아무것도 읽지 않고 설명창을 숨깁니다.
        if (root == null || root.packageName?.toString() != GALLERY_PACKAGE) {
            current.hide()
            return
        }
        val screen = screenArea()
        val analysis = analyzeGallery(read(root), memory, screen, keyboardArea())
        memory = analysis.memory
        current.show(analysis.result)
    }

    private fun read(root: AccessibilityNodeInfo): List<ScreenItem> {
        val items = mutableListOf<ScreenItem>()
        var visited = 0
        fun visit(node: AccessibilityNodeInfo, parentSelected: Boolean) {
            if (++visited > MAX_NODES) return
            // 탭은 바깥 요소에만 '선택됨' 표시가 있을 수 있어 안쪽 글자에도 이어 줍니다.
            val selected = parentSelected || node.isSelected
            if (node.isVisibleToUser) {
                val bounds = Rect().also(node::getBoundsInScreen)
                val item = ScreenItem(
                    text = node.text?.toString().orEmpty(),
                    description = node.contentDescription?.toString().orEmpty(),
                    area = Area(bounds.left, bounds.top, bounds.right, bounds.bottom),
                    selected = selected,
                    editable = node.isEditable,
                )
                if (item.editable || item.labels.isNotEmpty()) items += item
            }
            for (index in 0 until node.childCount) {
                node.getChild(index)?.let { visit(it, selected) }
            }
        }
        visit(root, false)
        return items
    }

    companion object {
        private var instance: GuideService? = null
        private var requested = false
        private var requestedRoute = Route.NEW_ALBUM

        fun isEnabled(context: Context): Boolean {
            val wanted = ComponentName(context, GuideService::class.java)
            return Settings.Secure
                .getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                .orEmpty()
                .split(':')
                .any { ComponentName.unflattenFromString(it) == wanted }
        }

        /** 안내를 시작합니다. 서비스가 아직 연결 전이면 연결되는 즉시 시작합니다. */
        fun start(route: Route) {
            requestedRoute = route
            requested = true
            instance?.beginGuide()
        }

        fun stop() {
            requested = false
            instance?.finishGuide()
        }
    }
}
