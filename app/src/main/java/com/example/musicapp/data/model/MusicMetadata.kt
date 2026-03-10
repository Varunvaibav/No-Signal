package com.example.musicapp.data.model

import com.google.gson.annotations.SerializedName

// Last.fm API Response Models

data class LastFmArtistResponse(
    val artist: ArtistInfo?
)

data class ArtistInfo(
    val name: String,
    val tags: TagsWrapper?,
    val similar: SimilarWrapper?
)

data class TagsWrapper(
    val tag: List<Tag>?
)

data class Tag(
    val name: String,
    val count: Int? = 0
)

data class SimilarWrapper(
    val artist: List<SimilarArtist>?
)

data class SimilarArtist(
    val name: String,
    val match: String? = "0"
)

// Track Info
data class LastFmTrackResponse(
    val track: TrackInfo?
)

data class TrackInfo(
    val name: String,
    val artist: TrackArtist?,
    @SerializedName("toptags") val topTags: TagsWrapper?
)

data class TrackArtist(
    val name: String
)
