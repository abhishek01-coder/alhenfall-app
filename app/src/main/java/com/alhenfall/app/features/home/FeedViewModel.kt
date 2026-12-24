package com.alhenfall.app.features.home

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alhenfall.app.data.supabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*

@Serializable data class Author(val username: String)
@Serializable data class Post(
    val id: String, val title: String, val body: String, val community: String, val images: List<String>,
    val author: Author, @SerialName("author_id") val authorId: String,
    @SerialName("like_count") val likes: Int, @SerialName("comment_count") val comments: Int,
    @SerialName("published_at") val publishedAt: String,
)
@Serializable data class Comment(
    val id: String, val body: String, val author: Author, @SerialName("author_id") val authorId: String,
    @SerialName("post_id") val postId: String, @SerialName("parent_id") val parentId: String? = null,
)
@Serializable data class Notice(val type: String, val actor: Author, @SerialName("created_at") val at: String)
@Serializable data class Ref(@SerialName("post_id") val id: String)
@Serializable data class Follow(@SerialName("followee_id") val id: String)
@Serializable data class Day(val day: String)
@Serializable data class Profile(
    val username: String, val bio: String, @SerialName("display_name") val name: String,
    @SerialName("follower_count") val followers: Int, @SerialName("following_count") val following: Int,
    @SerialName("post_count") val postCount: Int,
)

val Communities = listOf("General", "Adventure", "Sci-Fi", "Action", "Art")
fun imageUrl(path: String) = supabase.storage.from("post-images").publicUrl(path)

private const val POST = "id,title,body,community,images,author_id,like_count,comment_count,published_at,author:profiles!posts_author_id_fkey(username)"
private const val COMMENT = "id,body,author_id,post_id,parent_id,author:profiles!comments_author_id_fkey(username)"

class FeedViewModel : ViewModel() {
    var posts by mutableStateOf(emptyList<Post>()); private set
    var mine by mutableStateOf(emptyList<Post>()); private set
    var favorites by mutableStateOf(emptyList<Post>()); private set
    var myComments by mutableStateOf(emptyList<Comment>()); private set
    var comments by mutableStateOf(emptyList<Comment>()); private set
    var notices by mutableStateOf(emptyList<Notice>()); private set
    var liked by mutableStateOf(emptySet<String>()); private set
    var saved by mutableStateOf(emptySet<String>()); private set
    var followed by mutableStateOf(emptySet<String>()); private set
    var profile by mutableStateOf<Profile?>(null); private set
    var checkIns by mutableStateOf(emptyList<Day>()); private set
    var busy by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var info by mutableStateOf<String?>(null); private set
    private var limit = 20L
    private var query = ""
    private var draftId = UUID.randomUUID().toString()
    val me get() = supabase.auth.currentUserOrNull()?.id.orEmpty()
    private fun db(table: String) = supabase.postgrest.from(table)

    fun load() = work { fetch() }
    fun more() = work { limit += 20; fetch() }
    fun search(text: String) = work { query = text.filterNot { it in ",()%" }; fetch() }

    private suspend fun posts(author: String? = null, ids: List<String>? = null, text: String = "") =
        db("posts").select(Columns.raw(POST)) {
            filter {
                eq("status", "published")
                if (author != null) eq("author_id", author)
                if (ids != null) isIn("id", ids)
                if (text.isNotBlank()) or { ilike("title", "%$text%"); ilike("body", "%$text%") }
            }
            order("published_at", Order.DESCENDING)
            limit(limit)
        }.decodeList<Post>()

    private suspend fun fetch() {
        posts = posts(text = query)
        mine = posts(author = me)
        liked = db("likes").select(Columns.raw("post_id")).decodeList<Ref>().map { it.id }.toSet()
        saved = db("bookmarks").select(Columns.raw("post_id")).decodeList<Ref>().map { it.id }.toSet()
        favorites = if (saved.isEmpty()) emptyList() else posts(ids = saved.toList())
        followed = db("follows").select(Columns.raw("followee_id")) { filter { eq("follower_id", me) } }
            .decodeList<Follow>().map { it.id }.toSet()
        profile = db("profiles").select { filter { eq("id", me) } }.decodeSingle<Profile>()
        myComments = db("comments").select(Columns.raw(COMMENT)) {
            filter { eq("author_id", me); exact("deleted_at", null) }
            order("created_at", Order.DESCENDING); limit(50)
        }.decodeList<Comment>()
        notices = db("notifications")
            .select(Columns.raw("type,created_at,actor:profiles!notifications_actor_id_fkey(username)")) {
                order("created_at", Order.DESCENDING); limit(50)
            }.decodeList<Notice>()
        checkIns = db("check_ins").select(Columns.raw("day")) { order("day", Order.DESCENDING); limit(30) }.decodeList<Day>()
    }

    private fun pair(a: String, av: String, b: String, bv: String) = buildJsonObject { put(a, av); put(b, bv) }

    private fun toggle(table: String, userCol: String, col: String, id: String, on: Boolean) = work {
        if (on) db(table).delete { filter { eq(userCol, me); eq(col, id) } }
        else db(table).insert(pair(userCol, me, col, id))
        fetch()
    }
    fun like(id: String) = toggle("likes", "user_id", "post_id", id, id in liked)
    fun save(id: String) = toggle("bookmarks", "user_id", "post_id", id, id in saved)
    fun follow(id: String) = toggle("follows", "follower_id", "followee_id", id, id in followed)

    fun block(id: String) = work { db("blocks").insert(pair("blocker_id", me, "blocked_id", id)); fetch() }
    fun report(id: String) = work { db("reports").insert(pair("reporter_id", me, "post_id", id)); info = "Report sent." }
    fun delete(id: String) = work { supabase.postgrest.rpc("delete_post", buildJsonObject { put("p", id) }); fetch() }
    fun checkIn() = work { db("check_ins").insert(buildJsonObject { put("user_id", me) }); fetch() }

    private suspend fun fetchComments(post: String) {
        comments = db("comments").select(Columns.raw(COMMENT)) {
            filter { eq("post_id", post); exact("deleted_at", null) }
            order("created_at", Order.ASCENDING); limit(200)
        }.decodeList<Comment>()
    }
    fun openComments(post: String) { comments = emptyList(); work { fetchComments(post) } }
    fun comment(post: String, text: String, parent: String?, done: () -> Unit) = work {
        db("comments").insert(buildJsonObject {
            put("post_id", post); put("author_id", me); put("body", text); parent?.let { put("parent_id", it) }
        })
        done(); fetchComments(post); fetch()
    }
    fun deleteComment(c: Comment) = work {
        supabase.postgrest.rpc("delete_comment", buildJsonObject { put("c", c.id) })
        fetchComments(c.postId); fetch()
    }

    fun saveProfile(username: String, name: String, bio: String) = work {
        db("profiles").update(buildJsonObject { put("username", username); put("display_name", name); put("bio", bio) }) {
            filter { eq("id", me) }
        }
        fetch()
    }

    // Retries reuse the draft id, so a post is never duplicated.
    fun publish(title: String, body: String, community: String, images: suspend () -> List<ByteArray>, done: () -> Unit) = work {
        val paths = images().mapIndexed { i, bytes ->
            "$me/$draftId/$i.jpg".also { supabase.storage.from("post-images").upload(it, bytes) { upsert = true } }
        }
        val row = buildJsonObject {
            put("title", title); put("body", body); put("community", community)
            putJsonArray("images") { paths.forEach { add(it) } }
        }
        val exists = db("posts").select(Columns.raw("id")) { filter { eq("id", draftId) } }.data != "[]"
        if (exists) db("posts").update(row) { filter { eq("id", draftId) } }
        else db("posts").insert(JsonObject(row + mapOf("id" to JsonPrimitive(draftId), "author_id" to JsonPrimitive(me))))
        supabase.postgrest.rpc("publish_post", buildJsonObject { put("p", draftId) })
        draftId = UUID.randomUUID().toString()
        done()
    }

    private fun work(block: suspend () -> Unit) {
        if (busy) return
        busy = true; error = null; info = null
        viewModelScope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = e.message?.take(160) ?: "Something went wrong." }
            busy = false
        }
    }
}
