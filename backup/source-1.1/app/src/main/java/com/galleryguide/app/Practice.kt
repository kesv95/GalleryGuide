package com.galleryguide.app

/*
 * 앨범 만들기 연습의 단계와 안내 문구.
 * 실제 삼성 갤러리 화면에 맞춰 고칠 때는 주로 이 파일을 수정합니다.
 * (화면 모양과 일부 메뉴 이름은 실제 화면을 확인하기 전의 임시 구성입니다.)
 */

enum class Step(val guide: String) {
    OPEN_ALBUM_TAB("화면 아래에 있는\n'앨범'을 눌러 주세요."),
    PRESS_PLUS("화면 위에 있는\n더하기(＋) 단추를 눌러 주세요."),
    CHOOSE_ALBUM("'만들 항목 선택'에서\n'앨범'을 눌러 주세요."),
    ENTER_NAME("앨범 이름을 정해 주세요.\n정한 다음 '추가'를 눌러 주세요."),
    OPEN_PHOTO_TAB("아래 빨간 테두리의\n'사진'을 눌러 주세요."),

    // 새 앨범: 사진을 누른 뒤 '완료'
    PICK_AND_DONE("넣을 사진을 눌러 고른 뒤\n오른쪽 위 '완료'를 눌러 주세요."),
    CONFIRM_TRANSFER("'복사'나 '이동' 중에서\n하나를 눌러 주세요."),

    // 있는 앨범: 길게 누른 뒤 '더보기'
    SELECT_PHOTOS("사진 하나를 길게 누르고\n더 넣을 사진도 누른 다음\n아래 '더보기'를 눌러 주세요."),
    CHOOSE_TRANSFER("'앨범으로 복사'나\n'앨범으로 이동' 중에서\n하나를 눌러 주세요."),
    CHOOSE_TARGET("넣고 싶은 앨범을\n눌러 주세요."),

    DONE("참 잘하셨어요!\n앨범에 사진을 넣었어요."),
}

/** 처음에 고르는 두 갈래 */
enum class Route(val label: String) {
    NEW_ALBUM("새 앨범 만들기"),
    EXISTING_ALBUM("있는 앨범에 넣기"),
}

/** 사진을 앨범에 넣는 방법 */
enum class Transfer(val label: String, val explanation: String, val result: String) {
    COPY("앨범으로 복사", "원래 사진도 남아요", "사진을 복사했어요.\n원래 사진도 그대로 있어요."),
    MOVE("앨범으로 이동", "고른 앨범으로 옮겨요", "사진을 옮겼어요.\n원래 앨범에서는 빠졌어요."),
}

const val WRONG_TAP_MESSAGE = "괜찮아요. 테두리가 있는 곳을 눌러 주세요."
const val EMPTY_NAME_MESSAGE = "앨범 이름을 먼저 정해 주세요."
const val PICK_FIRST_MESSAGE = "먼저 넣을 사진을\n눌러 주세요."
const val NO_PHOTO_MESSAGE = "먼저 사진 하나를\n길게 눌러 주세요."
const val LONG_PRESS_MESSAGE = "처음 사진은\n손가락을 떼지 말고\n길게 눌러 주세요."
const val MAX_NAME_LENGTH = 20

private val newAlbumSteps = listOf(
    Step.OPEN_ALBUM_TAB, Step.PRESS_PLUS, Step.CHOOSE_ALBUM, Step.ENTER_NAME, Step.OPEN_PHOTO_TAB,
    Step.PICK_AND_DONE, Step.CONFIRM_TRANSFER, Step.DONE,
)

/** '있는 앨범에 넣기'는 앨범을 만들지 않고 사진 고르기부터 합니다. */
private val existingAlbumSteps =
    listOf(Step.SELECT_PHOTOS, Step.CHOOSE_TRANSFER, Step.CHOOSE_TARGET, Step.DONE)

data class PracticeState(
    val step: Step = Step.OPEN_ALBUM_TAB,
    val route: Route = Route.NEW_ALBUM,
    val albumName: String = "",
    val selected: Set<Int> = emptySet(),
    val transfer: Transfer? = null,
    /** 잘못 눌렀을 때 보여 줄 도움말 */
    val hint: String? = null,
    /** 같은 도움말이 반복되어도 다시 읽어 주기 위한 번호 */
    val hintCount: Int = 0,
) {
    val steps: List<Step> get() = if (route == Route.NEW_ALBUM) newAlbumSteps else existingAlbumSteps

    val message: String get() = hint ?: step.guide

    private fun go(next: Step) = copy(step = next, hint = null)
    private fun warn(text: String) = copy(hint = text, hintCount = hintCount + 1)

    /** [target] 단계의 단추를 눌렀을 때. 지금 단계가 아니면 아무 일도 하지 않습니다. */
    private fun advance(target: Step, next: Step) = if (step == target) go(next) else wrongTap()

    fun wrongTap() = if (step == Step.DONE) this else warn(WRONG_TAP_MESSAGE)

    fun openAlbumTab() = advance(Step.OPEN_ALBUM_TAB, Step.PRESS_PLUS)
    fun pressPlus() = advance(Step.PRESS_PLUS, Step.CHOOSE_ALBUM)
    fun chooseAlbum() = advance(Step.CHOOSE_ALBUM, Step.ENTER_NAME)
    fun openPhotoTab() = advance(Step.OPEN_PHOTO_TAB, Step.PICK_AND_DONE)

    /** 새 앨범에 넣을 때는 짧게 눌러 고릅니다. */
    fun pickPhoto(id: Int) = if (step == Step.PICK_AND_DONE) toggle(id) else wrongTap()

    fun pressDone() = when {
        step != Step.PICK_AND_DONE -> wrongTap()
        selected.isEmpty() -> warn(PICK_FIRST_MESSAGE)
        else -> go(Step.CONFIRM_TRANSFER)
    }

    fun confirmTransfer(choice: Transfer) =
        if (step == Step.CONFIRM_TRANSFER) go(Step.DONE).copy(transfer = choice) else wrongTap()

    /** 있는 앨범 중 아무 앨범이나 고를 수 있습니다. */
    fun chooseTarget(name: String) =
        if (step == Step.CHOOSE_TARGET) copy(albumName = name).go(Step.DONE) else wrongTap()

    fun typeName(name: String) =
        if (step == Step.ENTER_NAME) copy(albumName = name.take(MAX_NAME_LENGTH), hint = null) else this

    fun confirmName() = when {
        step != Step.ENTER_NAME -> wrongTap()
        albumName.isBlank() -> warn(EMPTY_NAME_MESSAGE)
        else -> copy(albumName = albumName.trim()).go(Step.OPEN_PHOTO_TAB)
    }

    private fun toggle(id: Int) =
        copy(selected = if (id in selected) selected - id else selected + id, hint = null)

    /** 사진을 짧게 눌렀을 때. 실제 갤러리처럼 첫 사진은 길게 눌러야 고를 수 있습니다. */
    fun tapPhoto(id: Int) = when {
        step != Step.SELECT_PHOTOS -> wrongTap()
        selected.isEmpty() -> warn(LONG_PRESS_MESSAGE)
        else -> toggle(id)
    }

    fun longPressPhoto(id: Int) = if (step == Step.SELECT_PHOTOS) toggle(id) else wrongTap()

    /** 사진을 고른 뒤 아래의 '더보기'를 눌렀을 때 */
    fun pressMore() = when {
        step != Step.SELECT_PHOTOS -> wrongTap()
        selected.isEmpty() -> warn(NO_PHOTO_MESSAGE)
        else -> go(Step.CHOOSE_TRANSFER)
    }

    fun chooseTransfer(choice: Transfer) =
        if (step == Step.CHOOSE_TRANSFER) go(Step.CHOOSE_TARGET).copy(transfer = choice) else wrongTap()

    /** 한 단계 뒤로. 첫 단계에서는 null(연습 화면 나가기). */
    fun back(): PracticeState? {
        val previous = steps.getOrNull(steps.indexOf(step) - 1) ?: return null
        return copy(
            step = previous,
            // 고르기보다 앞 단계로 돌아가면 고른 것을 지웁니다.
            selected = if (previous <= Step.OPEN_PHOTO_TAB) emptySet() else selected,
            // 앨범 고르기로 돌아갈 때만 복사/이동 선택을 남깁니다.
            transfer = if (previous == Step.CHOOSE_TARGET) transfer else null,
            hint = null,
        )
    }

    companion object {
        fun start(route: Route) = PracticeState(
            step = if (route == Route.NEW_ALBUM) newAlbumSteps.first() else existingAlbumSteps.first(),
            route = route,
        )
    }
}
