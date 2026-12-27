package com.sonic.booster.pro.player

data class MusicQueue(
    val tracks: List<MusicTrack> = emptyList(),
    val currentIndex: Int = -1
) {
    val currentTrack: MusicTrack?
        get() = tracks.getOrNull(currentIndex)

    val isEmpty: Boolean
        get() = tracks.isEmpty()

    val hasNext: Boolean
        get() = currentIndex in 0 until tracks.lastIndex

    val hasPrevious: Boolean
        get() = currentIndex > 0

    fun withAdded(track: MusicTrack): MusicQueue {
        if (tracks.any { it.uri == track.uri }) return this
        val nextTracks = tracks + track
        val nextIdx = if (currentIndex < 0) 0 else currentIndex
        return MusicQueue(nextTracks, nextIdx)
    }

    fun withRemovedAt(index: Int): MusicQueue {
        if (index !in tracks.indices) return this
        val nextTracks = tracks.toMutableList().apply { removeAt(index) }
        val nextIndex = when {
            nextTracks.isEmpty() -> -1
            index < currentIndex -> currentIndex - 1
            index == currentIndex -> currentIndex.coerceAtMost(nextTracks.lastIndex)
            else -> currentIndex
        }
        return MusicQueue(nextTracks, nextIndex)
    }

    fun moved(from: Int, to: Int): MusicQueue {
        if (from !in tracks.indices || to !in tracks.indices || from == to) return this
        val nextTracks = tracks.toMutableList()
        val movedItem = nextTracks.removeAt(from)
        nextTracks.add(to, movedItem)
        val nextIndex = when {
            currentIndex == from -> to
            from < currentIndex && to >= currentIndex -> currentIndex - 1
            from > currentIndex && to <= currentIndex -> currentIndex + 1
            else -> currentIndex
        }
        return MusicQueue(nextTracks, nextIndex)
    }
}
