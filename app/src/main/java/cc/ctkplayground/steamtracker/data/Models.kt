@file:OptIn(ExperimentalSerializationApi::class)

package cc.ctkplayground.steamtracker.data

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.protobuf.ProtoNumber
import kotlinx.serialization.protobuf.ProtoPacked
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@Serializable
data class UserConfig(
    @ProtoNumber(1) val locale: String = "en",
    @ProtoNumber(2) val theme: String = "system",
)

@Serializable
data class AuthUser(
    @ProtoNumber(1) val id: Int = 0,
    @ProtoNumber(2) val username: String = "",
    @ProtoNumber(3) val steamId: String? = null,
    @ProtoNumber(4) val personaName: String = "",
    @ProtoNumber(5) val avatarUrl: String = "",
    @ProtoNumber(6) val config: UserConfig = UserConfig(),
    @ProtoNumber(7) val role: String = "user",
    /** App keys this user can open (every app for admins). */
    @ProtoNumber(8) val apps: List<String> = emptyList(),
    /** App keys requested and waiting for an admin. */
    @ProtoNumber(9) val pendingApps: List<String> = emptyList(),
)

/** App keys behind per-user access (see the API's platform/access/apps.ts). */
object AppKeys {
    const val Games = "games"
    const val Ebooks = "ebooks"
    const val Gunpla = "gunpla"
}

fun AuthUser.canUse(app: String): Boolean = role == "admin" || app in apps

fun AuthUser.isPending(app: String): Boolean = !canUse(app) && app in pendingApps

@Serializable
data class AccessRequestBody(
    val app: String,
)

@Serializable
data class AccessRequest(
    @ProtoNumber(1) val id: Int = 0,
    @ProtoNumber(5) val app: String = "",
    @ProtoNumber(6) val status: String = "pending",
)

@Serializable
data class AccessRequestResponse(
    @ProtoNumber(1) val request: AccessRequest = AccessRequest(),
)

@Serializable
data class AuthSession(
    @ProtoNumber(1) val token: String = "",
    @ProtoNumber(2) val user: AuthUser = AuthUser(),
)

@Serializable
data class AuthUserResponse(
    @ProtoNumber(1) val user: AuthUser = AuthUser(),
)

@Serializable
data class AuthCredentials(
    val username: String,
    val password: String,
    val locale: String? = null,
)

@Serializable
data class UpdateConfigBody(
    val locale: String? = null,
    val theme: String? = null,
)

@Serializable
data class ConfigResponse(
    @ProtoNumber(1) val config: UserConfig = UserConfig(),
)

@Serializable
data class SteamIdBody(
    val steamId: String,
)

@Serializable
data class ErrorBody(
    val error: String? = null,
    val detail: String? = null,
    val code: String? = null,
)

@Serializable
data class TrackedGame(
    @ProtoNumber(1) val id: Int = 0,
    @ProtoNumber(2) val userId: Int = 0,
    @ProtoNumber(3) val appId: Int = 0,
    @ProtoNumber(4) val name: String = "",
    @ProtoNumber(5) val headerImage: String = "",
    @ProtoNumber(6) val playtimeMinutes: Int = 0,
    @ProtoNumber(7) val lastPlayedAt: String? = null,
    @ProtoNumber(8) val achievementsUnlocked: Int = 0,
    @ProtoNumber(9) val achievementsTotal: Int = 0,
    @ProtoNumber(10) @Serializable(with = FlexibleNumberSerializer::class) val completionPercent: JsonElement = JsonPrimitive("0"),
    @ProtoNumber(11) val syncedAt: String? = null,
    @ProtoNumber(13) val createdAt: String? = null,
) {
    val completion: Double
        get() = when (completionPercent) {
            is JsonPrimitive -> completionPercent.doubleOrNull
                ?: completionPercent.content.toDoubleOrNull()
                ?: 0.0
            else -> 0.0
        }
}

@Serializable
data class GamesResponse(
    @ProtoNumber(1) val games: List<TrackedGame> = emptyList(),
)

@Serializable
data class SyncJob(
    @ProtoNumber(1) val status: String = "",
    @ProtoNumber(2) val error: String = "",
    @ProtoNumber(3) val done: Int = 0,
    @ProtoNumber(4) val total: Int = 0,
    @ProtoNumber(5) val games: List<TrackedGame>? = null,
)

@Serializable
data class SyncJobResponse(
    @ProtoNumber(1) val job: SyncJob = SyncJob(),
)

@Serializable
data class GameResponse(
    @ProtoNumber(1) val game: TrackedGame = TrackedGame(),
)

@Serializable
data class AddGameBody(
    val appId: Int,
)

@Serializable
data class OwnedGameSearchResult(
    @ProtoNumber(1) val appId: Int = 0,
    @ProtoNumber(2) val name: String = "",
    @ProtoNumber(3) val playtimeMinutes: Int = 0,
    @ProtoNumber(4) val lastPlayedAt: String? = null,
    @ProtoNumber(5) val imgIconUrl: String = "",
)

@Serializable
data class SearchGamesResponse(
    @ProtoNumber(1) val results: List<OwnedGameSearchResult> = emptyList(),
)

@Serializable
data class DashboardSummary(
    @ProtoNumber(1) val trackedCount: Int = 0,
    @ProtoNumber(2) val achievementsUnlocked: Int = 0,
    @ProtoNumber(3) val achievementsTotal: Int = 0,
    @ProtoNumber(4) val completionPercent: Double = 0.0,
    @ProtoNumber(5) val recentlyPlayed: List<TrackedGame> = emptyList(),
    @ProtoNumber(6) val nearComplete: List<TrackedGame> = emptyList(),
    @ProtoNumber(7) val games: List<TrackedGame> = emptyList(),
)

@Serializable
data class AchievementItem(
    @ProtoNumber(1) val apiName: String = "",
    @ProtoNumber(2) val displayName: String = "",
    @ProtoNumber(3) val description: String = "",
    @ProtoNumber(4) val iconUrl: String = "",
    @ProtoNumber(5) val iconGrayUrl: String = "",
    @ProtoNumber(6) val hidden: Boolean = false,
    @ProtoNumber(7) val globalPercent: Double? = null,
    @ProtoNumber(8) val unlocked: Boolean = false,
    @ProtoNumber(9) val unlockTime: String? = null,
    @ProtoNumber(10) val manualOverride: Boolean = false,
    @ProtoNumber(11) val icon: String = "",
)

@Serializable
data class AchievementsResponse(
    @ProtoNumber(1) val appId: Int = 0,
    @ProtoNumber(2) val rareThreshold: Double = 10.0,
    @ProtoNumber(3) val achievements: List<AchievementItem> = emptyList(),
)

fun AchievementItem.displayIcon(): String =
    if (unlocked) {
        icon.ifBlank { iconUrl }
    } else {
        iconGrayUrl.ifBlank { icon.ifBlank { iconUrl } }
    }

@Serializable
data class Ebook(
    @ProtoNumber(1) val id: Int = 0,
    @ProtoNumber(2) val userId: Int = 0,
    @ProtoNumber(3) val folderId: Int? = null,
    @ProtoNumber(4) val title: String = "",
    @ProtoNumber(5) val originalFilename: String = "",
    @ProtoNumber(6) val mimeType: String = "",
    @ProtoNumber(7) val kind: String = "pdf",
    @ProtoNumber(8) val fileSizeBytes: Long = 0,
    @ProtoNumber(9) val pageCount: Int = 0,
    @ProtoNumber(10) val currentPage: Int = 1,
    @ProtoNumber(11) val percentComplete: Double = 0.0,
    @ProtoNumber(12) val isRead: Boolean = false,
    @ProtoNumber(13) val lastReadAt: String? = null,
    @ProtoNumber(14) val createdAt: String? = null,
) {
    val isAlbum: Boolean get() = kind == "album"
}

@Serializable
data class EbookPatchBody(
    val isRead: Boolean? = null,
    val title: String? = null,
    val folderId: Int? = null,
)

@Serializable
data class EbooksResponse(
    @ProtoNumber(1) val ebooks: List<Ebook> = emptyList(),
    @ProtoNumber(2) val total: Int = 0,
    @ProtoNumber(3) val page: Int = 0,
    @ProtoNumber(4) val pageSize: Int = 0,
    @ProtoNumber(5) val totalPages: Int = 0,
)

@Serializable
data class EbookIdsResponse(
    @ProtoNumber(1) @ProtoPacked val ids: List<Int> = emptyList(),
)

@Serializable
data class EbookResponse(
    @ProtoNumber(1) val ebook: Ebook = Ebook(),
)

@Serializable
data class EbookFolder(
    @ProtoNumber(1) val id: Int = 0,
    @ProtoNumber(2) val userId: Int = 0,
    @ProtoNumber(3) val name: String = "",
    @ProtoNumber(4) val sortOrder: Int = 0,
    @ProtoNumber(5) val ebookCount: Int = 0,
    @ProtoNumber(6) val createdAt: String? = null,
)

@Serializable
data class EbookFoldersResponse(
    @ProtoNumber(1) val folders: List<EbookFolder> = emptyList(),
    @ProtoNumber(2) val totalCount: Int = 0,
    @ProtoNumber(3) val unfiledCount: Int = 0,
)

@Serializable
data class EbookImage(
    @ProtoNumber(1) val id: Int = 0,
    @ProtoNumber(2) val sortOrder: Int = 0,
    @ProtoNumber(3) val originalFilename: String = "",
    @ProtoNumber(4) val mimeType: String = "",
    @ProtoNumber(5) val fileSizeBytes: Long = 0,
)

@Serializable
data class EbookImagesResponse(
    @ProtoNumber(1) val images: List<EbookImage> = emptyList(),
)

@Serializable
data class EbookProgressBody(
    val currentPage: Int,
    val pageCount: Int? = null,
)

@Serializable
data class GunplaRunner(
    @ProtoNumber(1) val id: Int = 0,
    @ProtoNumber(2) val kitId: Int = 0,
    @ProtoNumber(3) val code: String = "",
    @ProtoNumber(4) val colors: String = "",
    @ProtoNumber(5) val plateCount: Int = 1,
    @ProtoNumber(6) val pieceCountEstimate: Int = 0,
    @ProtoNumber(7) val partCount: Int = 0,
    @ProtoNumber(8) val linkedCount: Int = 0,
    @ProtoNumber(9) val sortOrder: Int = 0,
    @ProtoNumber(10) val createdAt: String? = null,
)

@Serializable
data class GunplaPart(
    @ProtoNumber(1) val id: Int = 0,
    @ProtoNumber(2) val kitId: Int = 0,
    @ProtoNumber(3) val runnerId: Int = 0,
    @ProtoNumber(4) @ProtoPacked val sectionIds: List<Int> = emptyList(),
    @ProtoNumber(5) val sectionNames: List<String> = emptyList(),
    @ProtoNumber(6) val partNumber: String = "",
    @ProtoNumber(7) val runnerCode: String = "",
    @ProtoNumber(8) val runnerColors: String = "",
    @ProtoNumber(9) val label: String = "",
    @ProtoNumber(10) val isCut: Boolean = false,
    @ProtoNumber(11) val cutAt: String? = null,
    @ProtoNumber(12) val createdAt: String? = null,
    /** Physical plate (1…runner plateCount); a ×2 runner has A-5 (1) and A-5 (2). */
    @ProtoNumber(13) val plateIndex: Int = 1,
)

@Serializable
data class GunplaSection(
    @ProtoNumber(1) val id: Int = 0,
    @ProtoNumber(2) val kitId: Int = 0,
    @ProtoNumber(3) val name: String = "",
    @ProtoNumber(4) val sortOrder: Int = 0,
    @ProtoNumber(5) val createdAt: String? = null,
    @ProtoNumber(6) val partCount: Int = 0,
    @ProtoNumber(7) val cutCount: Int = 0,
    @ProtoNumber(8) val isComplete: Boolean = false,
    @ProtoNumber(9) val runnerCodes: List<String> = emptyList(),
    @ProtoNumber(10) val parts: List<GunplaPart> = emptyList(),
)

@Serializable
data class GunplaKitSummary(
    @ProtoNumber(1) val id: Int = 0,
    @ProtoNumber(2) val userId: Int = 0,
    @ProtoNumber(3) val name: String = "",
    @ProtoNumber(4) val notes: String = "",
    @ProtoNumber(5) val createdAt: String? = null,
    @ProtoNumber(6) val updatedAt: String? = null,
    @ProtoNumber(7) val partCount: Int = 0,
    @ProtoNumber(8) val cutCount: Int = 0,
    @ProtoNumber(9) val sectionCount: Int = 0,
    @ProtoNumber(10) val completeSectionCount: Int = 0,
    @ProtoNumber(11) val status: String = GunplaKitStatus.NOT_STARTED,
)

@Serializable
data class GunplaKitDetail(
    @ProtoNumber(1) val id: Int = 0,
    @ProtoNumber(2) val userId: Int = 0,
    @ProtoNumber(3) val name: String = "",
    @ProtoNumber(4) val notes: String = "",
    @ProtoNumber(5) val createdAt: String? = null,
    @ProtoNumber(6) val updatedAt: String? = null,
    @ProtoNumber(7) val partCount: Int = 0,
    @ProtoNumber(8) val cutCount: Int = 0,
    @ProtoNumber(9) val sectionCount: Int = 0,
    @ProtoNumber(10) val completeSectionCount: Int = 0,
    @ProtoNumber(11) val runners: List<GunplaRunner> = emptyList(),
    @ProtoNumber(12) val sections: List<GunplaSection> = emptyList(),
    @ProtoNumber(13) val parts: List<GunplaPart> = emptyList(),
    @ProtoNumber(14) val status: String = GunplaKitStatus.NOT_STARTED,
)

/** Build status of a kit, as stored by the API. */
object GunplaKitStatus {
    const val NOT_STARTED = "not_started"
    const val BUILDING = "building"
    const val BUILT = "built"
    val all = listOf(NOT_STARTED, BUILDING, BUILT)
}

@Serializable
data class GunplaKitPatchBody(
    val status: String? = null,
)

@Serializable
data class GunplaKitsResponse(
    @ProtoNumber(1) val kits: List<GunplaKitSummary> = emptyList(),
)

@Serializable
data class GunplaKitResponse(
    @ProtoNumber(1) val kit: GunplaKitDetail = GunplaKitDetail(),
)

@Serializable
data class GunplaKitCreateBody(
    val name: String,
    val notes: String? = null,
    val seedDefaultSections: Boolean = true,
    val sectionNames: List<String>? = null,
)

/** A color the account saved for reuse on runners (name plus "#RRGGBB"). */
/** A saved color. useCount is how many runners use it and is only set by the list and update routes. */
@Serializable
data class GunplaSavedColor(
    @ProtoNumber(1) val id: Int = 0,
    @ProtoNumber(2) val name: String = "",
    @ProtoNumber(3) val hex: String = "",
    @ProtoNumber(4) val createdAt: String = "",
    @ProtoNumber(5) val updatedAt: String = "",
    @ProtoNumber(6) val useCount: Int = 0,
)

@Serializable
data class GunplaPresetUsage(
    @ProtoNumber(1) val id: String = "",
    @ProtoNumber(2) val count: Int = 0,
)

@Serializable
data class GunplaSavedColorsResponse(
    @ProtoNumber(1) val colors: List<GunplaSavedColor> = emptyList(),
    @ProtoNumber(2) val presetUsage: List<GunplaPresetUsage> = emptyList(),
)

@Serializable
data class GunplaSavedColorResponse(
    @ProtoNumber(1) val color: GunplaSavedColor = GunplaSavedColor(),
)

@Serializable
data class GunplaSavedColorCreateBody(
    val name: String,
    val hex: String,
)

@Serializable
data class GunplaSavedColorPatchBody(
    val name: String? = null,
    val hex: String? = null,
)

@Serializable
data class GunplaRunnerCreateBody(
    val code: String,
    val colors: String? = null,
    val plateCount: Int? = null,
    val pieceCountEstimate: Int? = null,
)

@Serializable
data class GunplaRunnerPatchBody(
    val code: String? = null,
    val colors: String? = null,
    val plateCount: Int? = null,
    val pieceCountEstimate: Int? = null,
)

@Serializable
data class GunplaRunnerCreateResponse(
    @ProtoNumber(1) val runner: GunplaRunner = GunplaRunner(),
    @ProtoNumber(2) val kit: GunplaKitDetail = GunplaKitDetail(),
)

@Serializable
data class GunplaSectionCreateBody(
    val name: String,
)

@Serializable
data class GunplaSectionDuplicateBody(
    val name: String? = null,
)

@Serializable
data class GunplaSectionMutationResponse(
    @ProtoNumber(1) val kit: GunplaKitDetail = GunplaKitDetail(),
    @ProtoNumber(2) val sectionId: Int? = null,
)

@Serializable
data class GunplaSectionOrderBody(
    val sectionIds: List<Int>,
)

@Serializable
data class GunplaLinkEmptyBody(
    val runnerId: Int,
)

@Serializable
data class GunplaPartPatchBody(
    val partNumber: String? = null,
    val linkSectionId: Int? = null,
    val unlinkSectionId: Int? = null,
)

@Serializable
data class GunplaCutBody(
    val isCut: Boolean,
)
