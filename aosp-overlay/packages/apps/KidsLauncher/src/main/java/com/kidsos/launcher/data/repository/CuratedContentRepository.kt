package com.kidsos.launcher.data.repository

import android.content.Context
import org.json.JSONArray

data class VideoLesson(
    val id: String,
    val title: String,
    val subject: String,
    val durationMinutes: Int,
    val ageGroup: String,
    val summary: String,
    val keyFacts: List<String>,
    val quizQuestion: String,
    val quizOptions: List<String>,
    val quizAnswerIndex: Int
)

data class MiniGameItem(
    val id: String,
    val title: String,
    val category: String,
    val difficulty: String,
    val description: String,
    val mode: String
)

data class LibraryBook(
    val id: String,
    val title: String,
    val author: String,
    val category: String,
    val readingMinutes: Int,
    val pages: List<String>
)

class CuratedContentRepository(private val context: Context) {

    fun loadVideos(): List<VideoLesson> {
        val arr = readAssetArray("content/videos.json")
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val factsArr = o.getJSONArray("keyFacts")
            val optsArr = o.getJSONArray("quizOptions")
            VideoLesson(
                id = o.getString("id"),
                title = o.getString("title"),
                subject = o.getString("subject"),
                durationMinutes = o.getInt("durationMinutes"),
                ageGroup = o.getString("ageGroup"),
                summary = o.getString("summary"),
                keyFacts = List(factsArr.length()) { idx -> factsArr.getString(idx) },
                quizQuestion = o.getString("quizQuestion"),
                quizOptions = List(optsArr.length()) { idx -> optsArr.getString(idx) },
                quizAnswerIndex = o.getInt("quizAnswerIndex")
            )
        }
    }

    fun loadGames(): List<MiniGameItem> {
        val arr = readAssetArray("content/games.json")
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            MiniGameItem(
                id = o.getString("id"),
                title = o.getString("title"),
                category = o.getString("category"),
                difficulty = o.getString("difficulty"),
                description = o.getString("description"),
                mode = o.getString("mode")
            )
        }
    }

    fun loadLibraryBooks(): List<LibraryBook> {
        val arr = readAssetArray("content/library.json")
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val pagesArr = o.getJSONArray("pages")
            LibraryBook(
                id = o.getString("id"),
                title = o.getString("title"),
                author = o.getString("author"),
                category = o.getString("category"),
                readingMinutes = o.getInt("readingMinutes"),
                pages = List(pagesArr.length()) { idx -> pagesArr.getString(idx) }
            )
        }
    }

    private fun readAssetArray(assetPath: String): JSONArray {
        val text = context.assets.open(assetPath).bufferedReader().use { it.readText() }
        return JSONArray(text)
    }
}
