package aniyomi.core.common.torrent

import aniyomi.core.common.torrent.model.Torrent
import java.io.InputStream

class DisabledTorrServerException : Exception("Torrent server is disabled")

interface TorrentServerApi {
    fun addTorrent(
        link: String,
        title: String,
        poster: String,
        data: String,
        save: Boolean,
    ): Torrent
}

object TorrentHelpers {
    fun parseTorrentDetailsFromTorrentFileContent(stream: InputStream): Torrent {
        throw DisabledTorrServerException()
    }
}
