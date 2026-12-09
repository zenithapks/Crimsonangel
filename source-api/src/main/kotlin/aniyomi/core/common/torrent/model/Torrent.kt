package aniyomi.core.common.torrent.model

data class TorrentFileModel(
    val path: String = "",
    val id: Int = 0,
    val length: Long = 0L,
)

data class Torrent(
    val title: String = "",
    val hash: String = "",
    val torrentSize: Long = 0L,
    val trackers: List<String> = emptyList(),
    val fileStats: List<TorrentFileModel>? = null,
)
