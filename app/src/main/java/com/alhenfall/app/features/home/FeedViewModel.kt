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
    @SerialName("author_id") val authorId: String,
    @SerialName("like_count") val likes: Int, @SerialName("comment_count") val comments: Int,
    @SerialName("published_at") val publishedAt: String,
)
@Serializable data class Like(@SerialName("post_id") val postId: String)

@Serializable data class Follow(@SerialName("followee_id") val id: String)
@Serializable data class Profile(
    val username: String, val bio: String,
    @SerialName("display_name") val name: String,
    @SerialName("follower_count") val followers: Int,
    @SerialName("following_count") val following: Int,
    @SerialName("post_count") val postCount: Int,
)

class FeedViewModel : ViewModel() {
    var posts by mutableStateOf(emptyList<Post>()); private set
    var liked by mutableStateOf(emptySet<String>()); private set
    var busy by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    private var draftId = UUID.randomUUID().toString()
    val me get() = supabase.auth.currentUserOrNull()?.id.orEmpty()
    var followed by mutableStateOf(emptySet<String>()); private set
    var profile by mutableStateOf<Profile?>(null); private set
    var mine by mutableStateOf(emptyList<Post>()); private set

    fun load() = work { fetch() }

    private suspend fun fetch() {
        posts = supabase.postgrest.from("posts")
            .select(Columns.raw("id,author_id,body,like_count,comment_count,published_at,author:profiles!posts_author_id_fkey(username)")) {
                filter { eq("status", "published") }
                order("published_at", Order.DESCENDING)
                limit(30)
            }.decodeList<Post>()
        liked = supabase.postgrest.from("likes").select(Columns.raw("post_id"))
            .decodeList<Like>().map { it.postId }.toSet()
        followed = supabase.postgrest.from("follows")
            .select(Columns.raw("followee_id")) { filter { eq("follower_id", me) } }
            .decodeList<Follow>().map { it.id }.toSet()
        profile = supabase.postgrest.from("profiles")
            .select { filter { eq("id", me) } }.decodeSingle<Profile>()
        mine = supabase.postgrest.from("posts")
            .select(Columns.raw("id,author_id,body,like_count,comment_count,published_at,author:profiles!posts_author_id_fkey(username)")) {
                filter { eq("author_id", me); eq("status", "published") }
                order("published_at", Order.DESCENDING)
            }.decodeList<Post>()
    }

    fun toggleLike(id: String) = work {
        val table = supabase.postgrest.from("likes")
        if (id in liked) table.delete { filter { eq("post_id", id); eq("user_id", me) } }
        else table.insert(buildJsonObject { put("post_id", id); put("user_id", me) })
        fetch()
    }

    fun toggleFollow(id: String) = work {
        val table = supabase.postgrest.from("follows")
        if (id in followed) table.delete { filter { eq("follower_id", me); eq("followee_id", id) } }
        else table.insert(buildJsonObject { put("follower_id", me); put("followee_id", id) })
        fetch()
    }

    fun saveProfile(name: String, bio: String) = work {
        supabase.postgrest.from("profiles")
            .update(buildJsonObject { put("display_name", name); put("bio", bio) }) { filter { eq("id", me) } }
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
