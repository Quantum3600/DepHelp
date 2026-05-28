package com.github.quantum3600.dephelp.services

import com.intellij.util.io.HttpRequests
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class SearchResultItem(val coordinate: String, val latestVersion: String)

object RepositoryService {
    fun searchMavenCentral(keyword: String): List<SearchResultItem> {
        if (keyword.isBlank()) return emptyList()
        return try {
            val encodedQuery = URLEncoder.encode(keyword, StandardCharsets.UTF_8.name())
            val url = "https://search.maven.org/solrsearch/select?q=$encodedQuery&rows=20&wt=json"
            val responseText = HttpRequests.request(url).readString()
            val json = Json.parseToJsonElement(responseText).jsonObject
            val docs = json["response"]?.jsonObject?.get("docs")?.jsonArray
            val results = mutableListOf<SearchResultItem>()
            docs?.forEach { doc ->
                val id = doc.jsonObject["id"]?.jsonPrimitive?.content
                val latestVersion = doc.jsonObject["latestVersion"]?.jsonPrimitive?.content
                if (id != null && latestVersion != null) {
                    results.add(SearchResultItem(id, latestVersion))
                }
            }
            results
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun fetchVersionsFromMavenCentral(coordinate: String): List<String> {
        val parts = coordinate.split(":")
        if (parts.size < 2) return emptyList()

        return try {
            val query = "g:\"${parts[0]}\" AND a:\"${parts[1]}\""
            val encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
            val url = "https://search.maven.org/solrsearch/select?q=$encodedQuery&core=gav&rows=50&wt=json"

            val responseText = HttpRequests.request(url).readString()
            val json = Json.parseToJsonElement(responseText).jsonObject
            val docs = json["response"]?.jsonObject?.get("docs")?.jsonArray

            val versions = mutableListOf<String>()
            docs?.forEach { doc ->
                val version = doc.jsonObject["v"]?.jsonPrimitive?.content
                if (version != null) {
                    versions.add(version)
                }
            }
            versions
        } catch (e: Exception) {
            emptyList()
        }
    }
}
