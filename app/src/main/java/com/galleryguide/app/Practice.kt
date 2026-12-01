package com.galleryguide.app

/*
 * 사진을 골라 앨범에 넣는 연습의 단계와 안내 문구.
 * 사진을 먼저 둘러보고 고른 다음, 마지막에 있는 앨범에 넣을지 새 앨범을 만들지 정합니다.
 * (화면 모양과 일부 메뉴 이름은 실제 화면을 확인하기 전의 임시 구성입니다.)
 */

enum class Step(val guide: String) {
    SELECT_PHOTOS("사진을 둘러보고\n넣고 싶은 사진 하나를\n길게 눌러 주세요."),
    CHOOSE_TRANSFER("'앨범으로 복사'나\n'앨범으로 이동' 중에서\n하나를 눌러 주세요."),
    CHOOSE_TARGET("있는 앨범을 누르거나\n새로 만들려면 위의\n더하기(＋)를 눌러 주세요."),

    // 새 앨범을 만드는 경우에만 지나갑니다.
    CHOOSE_KIND("만들 항목에서\n'앨범'을 눌러 주세요."),
    ENTER_NAME("앨범 이름을 정해 주세요.\n'추가'를 누르면\n사진이 바로 들어가요."),

    DONE("참 잘하셨어요!\n앨범에 사진을 넣었어요."),
}

/** 사진을 앨범에 넣는 방법 */
enum class Transfer(val label: String, val explanation: String, val result: String) {
    COPY("앨범으로 복사", "원래 사진도 남아요", "사진을 복사했어요.\n원래 사진도 그대로 있어요."),
    MOVE("앨범으로 이동", "고른 앨범으로 옮겨요", "사진을 옮겼어요.\n원래 앨범에서는 빠졌어요."),
}

const val MORE_GUIDE = "더 넣을 사진을 눌러요.\n다 골랐으면 아래\n'더보기'를 눌러 주세요."
const val WRONG_TAP_MESSAGE = "괜찮아요. 테두리가 있는 곳을 눌러 주세요."
const val EMPTY_NAME_MESSAGE = "앨범 이름을 먼저 정해 주세요."
const val NO_PHOTO_MESSAGE = "먼저 사진 하나를\n길게 눌러 주세요."
const val LONG_PRESS_MESSAGE = "처음 사진은\n손가락을 떼지 말고\n길게 눌러 주세요."
const val MAX_NAME_LENGTH = 20

private val existingSteps =
    listOf(Step.SELECT_PHOTOS, Step.CHOOSE_TRANSFER, Step.CHOOSE_TARGET, Step.DONE)

data class PracticeState(
    val step: Step = Step.SELECT_PHOTOS,
    val albumName: String = "",
    val selected: Set<Int> = emptySet(),
    val transfer: Transfer? = null,
    /** 새 앨범을 만드는 중인지 */
    val creating: Boolean = false,
    /** 잘못 눌렀을 때 보여 줄 도움말 */
    val hint: String? = null,
    /** 같은 도움말이 반복되어도 다시 읽어 주기 위한 번호 */
    val hintCount: Int = 0,
) {
    val steps: List<Step> get() = if (creating) Step.entries else existingSteps

    val message: String
        get() = hint ?: if (step == Step.SELECT_PHOTOS && selected.isNotEmpty()) MORE_GUIDE else step.guide

    private fun go(next: Step) = copy(step = next, hint = null)
    private fun warn(text: String) = copy(hint = text, hintCount = hintCount + 1)

    fun wrongTap() = if (step == Step.DONE) this else warn(WRONG_TAP_MESSAGE)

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

    /** 있는 앨범을 고르면 바로 끝납니다. */
    fun chooseTarget(name: String) =
        if (step == Step.CHOOSE_TARGET) copy(albumName = name).go(Step.DONE) else wrongTap()

    /** 새 앨범을 만들기 시작합니다. */
    fun pressPlus() =
        if (step == Step.CHOOSE_TARGET) go(Step.CHOOSE_KIND).copy(creating = true) else wrongTap()

    fun chooseAlbumKind() = if (step == Step.CHOOSE_KIND) go(Step.ENTER_NAME) else wrongTap()

    fun typeName(name: String) =
        if (step == Step.ENTER_NAME) copy(albumName = name.take(MAX_NAME_LENGTH), hint = null) else this

    /** 이름을 정하면 고른 사진이 바로 새 앨범에 들어갑니다. */
    fun confirmName() = when {
        step != Step.ENTER_NAME -> wrongTap()
        albumName.isBlank() -> warn(EMPTY_NAME_MESSAGE)
        else -> copy(albumName = albumName.trim()).go(Step.DONE)
    }

    /** 한 단계 뒤로. 첫 단계에서는 null(연습 화면 나가기). */
    fun back(): PracticeState? {
        val previous = steps.getOrNull(steps.indexOf(step) - 1) ?: return null
        val beforeAlbum = previous <= Step.CHOOSE_TARGET
        return copy(
            step = previous,
            // 앨범 선택까지 돌아가면 새로 만들기를 취소합니다.
            creating = creating && !beforeAlbum,
            albumName = if (beforeAlbum) "" else albumName,
            transfer = if (previous <= Step.CHOOSE_TRANSFER) null else transfer,
            hint = null,
        )
    }
}
