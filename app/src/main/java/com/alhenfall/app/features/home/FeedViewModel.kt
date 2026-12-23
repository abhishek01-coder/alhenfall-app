package com.alhenfall.app.features.home

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alhenfall.app.data.supabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable data class Author(val username: String)
@Serializable data class Post(
    val id: String, val body: String, val author: Author,
    @SerialName("like_count") val likes: Int, @SerialName("comment_count") val comments: Int,
    @SerialName("published_at") val publishedAt: String,
)
@Serializable data class Like(@SerialName("post_id") val postId: String)

class FeedViewModel : ViewModel() {
    var posts by mutableStateOf(emptyList<Post>()); private set
    var liked by mutableStateOf(emptySet<String>()); private set
    var busy by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    private var draftId = UUID.randomUUID().toString()
    private val me get() = supabase.auth.currentUserOrNull()!!.id

    fun load() = work { fetch() }

    private suspend fun fetch() {
        posts = supabase.postgrest.from("posts")
            .select(Columns.raw("id,body,like_count,comment_count,published_at,author:profiles!posts_author_id_fkey(username)")) {
                filter { eq("status", "published") }
                order("published_at", Order.DESCENDING)
                limit(30)
            }.decodeList<Post>()
        liked = supabase.postgrest.from("likes").select(Columns.raw("post_id"))
            .decodeList<Like>().map { it.postId }.toSet()
    }

    fun toggleLike(id: String) = work {
        val table = supabase.postgrest.from("likes")
        if (id in liked) table.delete { filter { eq("post_id", id); eq("user_id", me) } }
        else table.insert(buildJsonObject { put("post_id", id); put("user_id", me) })
        fetch()
    }

    // The same draft id is reused on retry, so a post is never duplicated.
    fun publish(text: String, done: () -> Unit) = work {
        val table = supabase.postgrest.from("posts")
        val exists = table.select(Columns.raw("id")) { filter { eq("id", draftId) } }.data != "[]"
        if (!exists) table.insert(buildJsonObject { put("id", draftId); put("author_id", me); put("body", text) })
        else table.update(buildJsonObject { put("body", text) }) { filter { eq("id", draftId) } }
        supabase.postgrest.rpc("publish_post", buildJsonObject { put("p", draftId) })
        draftId = UUID.randomUUID().toString()
        done()
    }

    private fun work(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        viewModelScope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = e.message?.take(160) ?: "Something went wrong." }
            busy = false
        }
    }
}
