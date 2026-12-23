package xyz.teamgravity.coresdkandroid.serialization

import kotlinx.serialization.json.Json

/**
 * JSON format that skips unknown keys instead of throwing.
 */
val CoreJson: Json = Json { ignoreUnknownKeys = true }