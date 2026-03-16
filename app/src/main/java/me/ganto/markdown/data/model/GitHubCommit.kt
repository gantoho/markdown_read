package me.ganto.markdown.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GitHubCommit(
    val sha: String,
    val commit: CommitInfo,
    val author: CommitUser? = null,
    val files: List<GitHubFileChange>? = null
)

@Serializable
data class CommitInfo(
    val author: CommitAuthor,
    val message: String
)

@Serializable
data class CommitAuthor(
    val name: String,
    val date: String
)

@Serializable
data class CommitUser(
    @SerialName("avatar_url") val avatarUrl: String? = null
)

@Serializable
data class GitHubFileChange(
    val filename: String,
    val status: String,
    val additions: Int,
    val deletions: Int,
    val patch: String? = null
)
