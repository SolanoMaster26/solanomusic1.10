package com.music.solanomusic.data.spotify

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SpotifyLibraryTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun playlistsIncludeFolderLeaves() {
        val root = json.parseToJsonElement(
            """
            {"data":{"me":{"libraryV3":{"totalCount":1,"items":[
              {"item":{"__typename":"PlaylistResponseWrapper","_uri":"spotify:playlist:abc","data":{
                "__typename":"Playlist","name":"Road","ownerV2":{"data":{"name":"Amit"}},
                "images":{"items":[{"sources":[{"url":"https://i.scdn.co/x"}]}]}
              }}}
            ]}}}}
            """.trimIndent(),
        ).jsonObject
        val (items, total) = parsePlaylistPage(root)
        assertEquals(1, total)
        assertEquals("abc", items.single().id)
        assertEquals("Road", items.single().name)
        assertEquals("Amit", items.single().owner)
        assertEquals("https://i.scdn.co/x", items.single().imageUrl)
    }

    @Test
    fun homeKeepsPlaylistsAndDropsEverythingElse() {
        val root = json.parseToJsonElement(
            """
            {"data":{"home":{"sectionContainer":{"sections":{"items":[
              {"data":{"title":{"transformedLabel":"Made For You"}},"sectionItems":{"items":[
                {"content":{"__typename":"PlaylistResponseWrapper","data":{
                  "uri":"spotify:playlist:mix1","name":"Daily Mix 1",
                  "ownerV2":{"data":{"name":"Spotify"}},
                  "images":{"items":[{"sources":[{"url":"https://i.scdn.co/mix1"}]}]}}}},
                {"content":{"__typename":"AlbumResponseWrapper","data":{"uri":"spotify:album:a1","name":"Album"}}}
              ]}},
              {"data":{"title":{"transformedLabel":"Albums only"}},"sectionItems":{"items":[
                {"content":{"__typename":"AlbumResponseWrapper","data":{"uri":"spotify:album:a2","name":"Album 2"}}}
              ]}},
              {"data":{},"sectionItems":{"items":[
                {"content":{"__typename":"PlaylistResponseWrapper","data":{"uri":"spotify:playlist:x","name":"No title"}}}
              ]}}
            ]}}}}}
            """.trimIndent(),
        ).jsonObject
        val sections = parseHomePage(root)
        assertEquals(1, sections.size)
        assertEquals("Made For You", sections.single().title)
        val playlist = sections.single().playlists.single()
        assertEquals("mix1", playlist.id)
        assertEquals("Daily Mix 1", playlist.name)
        assertEquals("Spotify", playlist.owner)
        assertEquals("https://i.scdn.co/mix1", playlist.imageUrl)
    }

    @Test
    fun tracksReadTitleArtistAndDuration() {
        val root = json.parseToJsonElement(
            """
            {"data":{"playlistV2":{"content":{"totalCount":1,"items":[
              {"itemV2":{"data":{
                "name":"Song","uri":"spotify:track:t1",
                "artists":{"items":[{"uri":"spotify:artist:a","profile":{"name":"Artist"}}]},
                "albumOfTrack":{"name":"Album","coverArt":{"sources":[{"url":"https://img"}]}},
                "duration":{"totalMilliseconds":180000}
              }}}
            ]}}}}
            """.trimIndent(),
        ).jsonObject
        val track = parseTrackPage(root).first.single()
        assertEquals("t1", track.id)
        assertEquals("Song", track.title)
        assertEquals("Artist", track.artist)
        assertEquals("Album", track.album)
        assertEquals(180000, track.durationMs)
        assertEquals("https://img", track.imageUrl)
    }

    @Test
    fun playlistIdsComeFromLinksAndUris() {
        val id = "37i9dQZF1DXcBWIGoYBM5M"
        assertEquals(id, SpotifyImporter.extractPlaylistId("https://open.spotify.com/playlist/$id"))
        assertEquals(id, SpotifyImporter.extractPlaylistId("  https://open.spotify.com/playlist/$id?si=abc123  "))
        assertEquals(id, SpotifyImporter.extractPlaylistId("https://open.spotify.com/intl-id/playlist/$id"))
        assertEquals(id, SpotifyImporter.extractPlaylistId("spotify:playlist:$id"))
        assertNull(SpotifyImporter.extractPlaylistId("https://open.spotify.com/album/$id"))
        assertNull(SpotifyImporter.extractPlaylistId("https://notspotify.com/playlist/$id"))
        assertNull(SpotifyImporter.extractPlaylistId("ftp://open.spotify.com/playlist/$id"))
        assertNull(SpotifyImporter.extractPlaylistId("https://open.spotify.com/playlist/short"))
        assertNull(SpotifyImporter.extractPlaylistId(""))
    }
}
