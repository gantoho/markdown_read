package me.ganto.markdown.data.model

import kotlinx.serialization.Serializable

@Serializable
data class GitHubTree(
    val sha: String,
    val url: String,
    val tree: List<GitHubTreeItem>,
    val truncated: Boolean
)

@Serializable
data class GitHubTreeItem(
    val path: String,
    val mode: String,
    val type: String,
    val sha: String,
    val size: Int? = null,
    val url: String
)
