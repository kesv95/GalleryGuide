package com.galleryguide.app

/** 음성인식 결과를 앨범 이름으로 다듬습니다. 쓸 수 있는 글자가 없으면 null */
fun spokenAlbumName(candidates: List<String>?): String? =
    candidates.orEmpty()
        .map { it.trim().trimEnd('.', ',', '!', '?', '。').replace(Regex("\\s+"), " ").trim() }
        .firstOrNull { it.isNotEmpty() }
        ?.take(MAX_NAME_LENGTH)
        ?.trim()
