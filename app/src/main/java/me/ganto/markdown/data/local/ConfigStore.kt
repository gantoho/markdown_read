package me.ganto.markdown.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class ConfigStore(private val context: Context) {
    companion object {
        val OWNER_KEY = stringPreferencesKey("github_owner")
        val REPO_KEY = stringPreferencesKey("github_repo")
        val TOKEN_KEY = stringPreferencesKey("github_token")
        val BRANCH_KEY = stringPreferencesKey("github_branch")
    }

    val configFlow: Flow<GitHubConfig> = context.dataStore.data.map { preferences ->
        GitHubConfig(
            owner = preferences[OWNER_KEY] ?: "",
            repo = preferences[REPO_KEY] ?: "",
            token = preferences[TOKEN_KEY] ?: "",
            branch = preferences[BRANCH_KEY] ?: ""
        )
    }

    suspend fun saveConfig(config: GitHubConfig) {
        context.dataStore.edit { preferences ->
            preferences[OWNER_KEY] = config.owner
            preferences[REPO_KEY] = config.repo
            preferences[TOKEN_KEY] = config.token
            preferences[BRANCH_KEY] = config.branch
        }
    }
}

data class GitHubConfig(
    val owner: String,
    val repo: String,
    val token: String = "",
    val branch: String = ""
)
