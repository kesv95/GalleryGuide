package com.galleryguide.app

/*
 * 접근성 설정을 따라 해보는 단계와 안내 문구.
 * 메뉴 이름은 삼성 휴대폰을 기준으로 한 것이며, 버전에 따라 다를 수 있어 실제 화면을 확인해 고쳐야 합니다.
 */

enum class SetupStep(val message: String) {
    INSTALLED_APPS("빨간 테두리의\n'설치된 앱'을 눌러 주세요."),
    CHOOSE_APP("빨간 테두리의\n'갤러리 길잡이'를 눌러 주세요."),
    TURN_ON("빨간 테두리의 스위치를\n눌러서 켜 주세요."),
    ALLOW("'전체 제어' 창이 나오면\n'허용'을 눌러 주세요."),

    CLOSE_NOTICE("'제한된 설정' 창이 나오면\n'확인'을 눌러 주세요."),
    APP_MENU("앱 정보에서 오른쪽 위\n점 세 개(⋮)를 눌러 주세요."),
    ALLOW_RESTRICTED("'제한된 설정 허용'을\n눌러 주세요."),
}

/**
 * @param readyMessage 그림으로 다 따라 해본 뒤의 안내
 * @param summary 진짜 설정에서 누를 순서
 */
enum class SetupPath(
    val steps: List<SetupStep>,
    val readyMessage: String,
    val summary: List<String>,
) {
    ENABLE(
        listOf(SetupStep.INSTALLED_APPS, SetupStep.CHOOSE_APP, SetupStep.TURN_ON, SetupStep.ALLOW),
        "잘하셨어요!\n이제 진짜 설정에서\n똑같이 눌러 주세요.",
        listOf("'설치된 앱' 누르기", "'갤러리 길잡이' 누르기", "스위치 눌러 켜기", "'허용' 누르기"),
    ),

    /** 직접 설치한 앱이 '제한된 설정'으로 막힐 때 */
    RESTRICTED(
        listOf(SetupStep.CLOSE_NOTICE, SetupStep.APP_MENU, SetupStep.ALLOW_RESTRICTED),
        "잘하셨어요!\n이제 진짜 앱 정보에서\n똑같이 눌러 주세요.",
        listOf("오른쪽 위 점 세 개(⋮) 누르기", "'제한된 설정 허용' 누르기", "비밀번호나 지문을 물으면 확인하기"),
    ),
}

const val SETUP_WRONG_TAP_MESSAGE = "괜찮아요.\n빨간 테두리가 있는 곳을\n눌러 주세요."
const val SETUP_DONE_MESSAGE = "설정이 끝났어요!\n'갤러리 열기'를 눌러 주세요."

data class SetupState(
    val path: SetupPath = SetupPath.ENABLE,
    val index: Int = 0,
    val hint: String? = null,
    val hintCount: Int = 0,
) {
    /** 그림에서 지금 누를 단계. 다 따라 했으면 null */
    val step: SetupStep? get() = path.steps.getOrNull(index)

    val message: String get() = hint ?: step?.message ?: path.readyMessage

    /** [target] 단계의 단추를 눌렀을 때 */
    fun tap(target: SetupStep) = if (step == target) copy(index = index + 1, hint = null) else wrongTap()

    fun wrongTap() = if (step == null) this else copy(hint = SETUP_WRONG_TAP_MESSAGE, hintCount = hintCount + 1)

    /** 한 단계 뒤로. 첫 단계에서는 null(처음 설명으로) */
    fun back(): SetupState? = if (index == 0) null else copy(index = index - 1, hint = null)
}
