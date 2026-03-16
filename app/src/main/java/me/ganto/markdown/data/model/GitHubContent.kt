package me.ganto.markdown.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GitHubContent(
    val name: String,
    val path: String,
    val sha: String,
    val size: Int,
    val url: String,
    @SerialName("html_url") val htmlUrl: String,
    @SerialName("git_url") val gitUrl: String,
    @SerialName("download_url") val downloadUrl: String? = null,
    val type: String,
    @SerialName("_links") val links: GitHubLinks
)

@Serializable
data class GitHubLinks(
    val self: String,
    val git: String,
    val html: String
)
