package com.er.forever.core.network

import com.er.forever.core.network.dto.AnniversaryDto
import com.er.forever.core.network.dto.AnnouncementDto
import com.er.forever.core.network.dto.AppVersionDto
import com.er.forever.core.network.dto.AuthResponse
import com.er.forever.core.network.dto.BucketItemDto
import com.er.forever.core.network.dto.ChangePasswordResponse
import com.er.forever.core.network.dto.ChangePasswordWithCodeRequest
import com.er.forever.core.network.dto.CompleteBucketItemRequest
import com.er.forever.core.network.dto.CreateBucketItemRequest
import com.er.forever.core.network.dto.ExportBackupRequest
import com.er.forever.core.network.dto.ImportBackupResponse
import com.er.forever.core.network.dto.ChoreLogDto
import com.er.forever.core.network.dto.ChoreTemplateDto
import com.er.forever.core.network.dto.ConfirmChoreRequest
import com.er.forever.core.network.dto.ConfirmChoreResponse
import com.er.forever.core.network.dto.CoupleMeResponse
import com.er.forever.core.network.dto.CouponActionRequest
import com.er.forever.core.network.dto.CouponDto
import com.er.forever.core.network.dto.CouponStatusResponse
import com.er.forever.core.network.dto.CreateChoreLogRequest
import com.er.forever.core.network.dto.CreateChoreTemplateRequest
import com.er.forever.core.network.dto.CreateDiaryCommentRequest
import com.er.forever.core.network.dto.CreateDiaryReactionRequest
import com.er.forever.core.network.dto.CreateDiaryRequest
import com.er.forever.core.network.dto.CreateRewardRequest
import com.er.forever.core.network.dto.CreateTodoRequest
import com.er.forever.core.network.dto.DiaryCommentDto
import com.er.forever.core.network.dto.DiaryDto
import com.er.forever.core.network.dto.DiaryReactionDto
import com.er.forever.core.network.dto.UpdateDiaryRequest
import com.er.forever.core.network.dto.FulfillCouponRequest
import com.er.forever.core.network.dto.InviteResponse
import com.er.forever.core.network.dto.JoinCoupleRequest
import com.er.forever.core.network.dto.LoginRequest
import com.er.forever.core.network.dto.MoodDto
import com.er.forever.core.network.dto.PairBotRequest
import com.er.forever.core.network.dto.PbListResponse
import com.er.forever.core.network.dto.PinDto
import com.er.forever.core.network.dto.PointsLedgerDto
import com.er.forever.core.network.dto.RecentActivityResponse
import com.er.forever.core.network.dto.RedeemRewardRequest
import com.er.forever.core.network.dto.RedeemRewardResponse
import com.er.forever.core.network.dto.RegisterPushRequest
import com.er.forever.core.network.dto.RegisterPushResponse
import com.er.forever.core.network.dto.RegisterRequest
import com.er.forever.core.network.dto.RegisterWithCodeRequest
import com.er.forever.core.network.dto.ReportLocationRequest
import com.er.forever.core.network.dto.RewardDto
import com.er.forever.core.network.dto.SaveAnniversaryRequest
import com.er.forever.core.network.dto.SendEmailCodeRequest
import com.er.forever.core.network.dto.SimpleOkResponse
import com.er.forever.core.network.dto.TestPushResponse
import com.er.forever.core.network.dto.UnbindCoupleResponse
import com.er.forever.core.network.dto.SavePinRequest
import com.er.forever.core.network.dto.TodoDto
import com.er.forever.core.network.dto.UpdateAnniversaryOrderRequest
import com.er.forever.core.network.dto.UpdateBotRequest
import com.er.forever.core.network.dto.UpdateBotResponse
import com.er.forever.core.network.dto.UpdateBucketItemRequest
import com.er.forever.core.network.dto.UpdateCustomTagsRequest
import com.er.forever.core.network.dto.UpdateCustomTagsResponse
import com.er.forever.core.network.dto.UpdateHomeTitleRequest
import com.er.forever.core.network.dto.UpdateHomeTitleResponse
import com.er.forever.core.network.dto.UpdateProfileRequest
import com.er.forever.core.network.dto.UpdateStartDateRequest
import com.er.forever.core.network.dto.UpdateStartDateResponse
import com.er.forever.core.network.dto.UpdateTodoDoneRequest
import com.er.forever.core.network.dto.UpdateTodoRequest
import com.er.forever.core.network.dto.UploadSignRequest
import com.er.forever.core.network.dto.WithdrawChoreRequest
import com.er.forever.core.network.dto.WithdrawChoreResponse
import com.er.forever.core.network.dto.UploadSignResponse
import com.er.forever.core.network.dto.UpsertMoodRequest
import com.er.forever.core.network.dto.UseCouponRequest
import com.er.forever.core.network.dto.UserDto
import com.er.forever.core.network.dto.UserLocationDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface PocketBaseApi {

    @POST("api/collections/users/records")
    suspend fun register(@Body body: RegisterRequest): UserDto

    @POST("api/auth/send-code")
    suspend fun sendEmailCode(@Body body: SendEmailCodeRequest): SimpleOkResponse

    @POST("api/auth/register-with-code")
    suspend fun registerWithCode(@Body body: RegisterWithCodeRequest): SimpleOkResponse

    @POST("api/auth/change-password-with-code")
    suspend fun changePasswordWithCode(@Body body: ChangePasswordWithCodeRequest): ChangePasswordResponse

    @POST("api/collections/users/auth-with-password")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("api/collections/users/auth-refresh")
    suspend fun refreshAuth(): AuthResponse

    @PATCH("api/collections/users/records/{id}")
    suspend fun updateUserProfile(
        @Path("id") id: String,
        @Body body: UpdateProfileRequest
    ): UserDto

    @Multipart
    @PATCH("api/collections/users/records/{id}")
    suspend fun uploadUserAvatar(
        @Path("id") id: String,
        @Part avatar: MultipartBody.Part
    ): UserDto

    @POST("api/couple/invite")
    suspend fun createInvite(): InviteResponse

    @POST("api/couple/join")
    suspend fun joinCouple(@Body body: JoinCoupleRequest): CoupleMeResponse

    @POST("api/couple/unbind")
    suspend fun unbindCouple(): UnbindCoupleResponse

    @POST("api/couple/pair-bot")
    suspend fun pairBot(@Body body: PairBotRequest): CoupleMeResponse

    @POST("api/couple/update-bot")
    suspend fun updateBot(@Body body: UpdateBotRequest): UpdateBotResponse

    @GET("api/couple/me")
    suspend fun getCoupleMe(): CoupleMeResponse

    @POST("api/presence/heartbeat")
    suspend fun sendPresenceHeartbeat(): SimpleOkResponse

    @GET("api/collections/announcements/records")
    suspend fun listAnnouncements(
        @Query("perPage") perPage: Int = 50,
        @Query("sort") sort: String = "-pinned,-created",
        @Query("filter") filter: String = "published=true"
    ): PbListResponse<AnnouncementDto>

    @POST("api/couple/start-date")
    suspend fun updateStartDate(@Body body: UpdateStartDateRequest): UpdateStartDateResponse

    @POST("api/couple/home-title")
    suspend fun updateHomeTitle(@Body body: UpdateHomeTitleRequest): UpdateHomeTitleResponse

    @POST("api/couple/custom-tags")
    suspend fun updateCustomTags(@Body body: UpdateCustomTagsRequest): UpdateCustomTagsResponse

    @GET("api/collections/anniversaries/records")
    suspend fun listAnniversaries(
        @Query("perPage") perPage: Int = 200,
        @Query("sort") sort: String = "date"
    ): PbListResponse<AnniversaryDto>

    @POST("api/collections/anniversaries/records")
    suspend fun createAnniversary(@Body body: SaveAnniversaryRequest): AnniversaryDto

    @PATCH("api/collections/anniversaries/records/{id}")
    suspend fun updateAnniversary(
        @Path("id") id: String,
        @Body body: SaveAnniversaryRequest
    ): AnniversaryDto

    @PATCH("api/collections/anniversaries/records/{id}")
    suspend fun updateAnniversaryOrder(
        @Path("id") id: String,
        @Body body: UpdateAnniversaryOrderRequest
    ): AnniversaryDto

    @DELETE("api/collections/anniversaries/records/{id}")
    suspend fun deleteAnniversary(@Path("id") id: String): Response<Unit>

    @GET("api/collections/moods/records")
    suspend fun listMoods(
        @Query("filter") filter: String? = null,
        @Query("perPage") perPage: Int = 500,
        @Query("sort") sort: String = "-date"
    ): PbListResponse<MoodDto>

    @POST("api/collections/moods/records")
    suspend fun createMood(@Body body: UpsertMoodRequest): MoodDto

    @PATCH("api/collections/moods/records/{id}")
    suspend fun updateMood(
        @Path("id") id: String,
        @Body body: UpsertMoodRequest
    ): MoodDto

    @POST("api/upload/sign")
    suspend fun signUpload(@Body body: UploadSignRequest): UploadSignResponse

    @GET("api/collections/diaries/records")
    suspend fun listDiaries(
        @Query("perPage") perPage: Int = 200,
        @Query("sort") sort: String = "-pinned,-diary_date,-created"
    ): PbListResponse<DiaryDto>

    @POST("api/collections/diaries/records")
    suspend fun createDiary(@Body body: CreateDiaryRequest): DiaryDto

    @PATCH("api/collections/diaries/records/{id}")
    suspend fun updateDiary(@Path("id") id: String, @Body body: UpdateDiaryRequest): DiaryDto

    @DELETE("api/collections/diaries/records/{id}")
    suspend fun deleteDiary(@Path("id") id: String): Response<Unit>

    @GET("api/collections/diary_comments/records")
    suspend fun listDiaryComments(
        @Query("perPage") perPage: Int = 500,
        @Query("sort") sort: String = "created"
    ): PbListResponse<DiaryCommentDto>

    @POST("api/collections/diary_comments/records")
    suspend fun createDiaryComment(@Body body: CreateDiaryCommentRequest): DiaryCommentDto

    @DELETE("api/collections/diary_comments/records/{id}")
    suspend fun deleteDiaryComment(@Path("id") id: String): Response<Unit>

    @GET("api/collections/diary_reactions/records")
    suspend fun listDiaryReactions(
        @Query("perPage") perPage: Int = 500
    ): PbListResponse<DiaryReactionDto>

    @POST("api/collections/diary_reactions/records")
    suspend fun createDiaryReaction(@Body body: CreateDiaryReactionRequest): DiaryReactionDto

    @DELETE("api/collections/diary_reactions/records/{id}")
    suspend fun deleteDiaryReaction(@Path("id") id: String): Response<Unit>

    // v0.4 家模块
    @GET("api/collections/todos/records")
    suspend fun listTodos(
        @Query("perPage") perPage: Int = 200,
        @Query("sort") sort: String = "done,-created"
    ): PbListResponse<TodoDto>

    @POST("api/collections/todos/records")
    suspend fun createTodo(@Body body: CreateTodoRequest): TodoDto

    @PATCH("api/collections/todos/records/{id}")
    suspend fun updateTodoDone(
        @Path("id") id: String,
        @Body body: UpdateTodoDoneRequest
    ): TodoDto

    @PATCH("api/collections/todos/records/{id}")
    suspend fun updateTodo(
        @Path("id") id: String,
        @Body body: UpdateTodoRequest
    ): TodoDto

    @DELETE("api/collections/todos/records/{id}")
    suspend fun deleteTodo(@Path("id") id: String): Response<Unit>

    @GET("api/collections/chore_templates/records")
    suspend fun listChoreTemplates(
        @Query("perPage") perPage: Int = 100,
        @Query("sort") sort: String = "points"
    ): PbListResponse<ChoreTemplateDto>

    @POST("api/collections/chore_templates/records")
    suspend fun createChoreTemplate(@Body body: CreateChoreTemplateRequest): ChoreTemplateDto

    @DELETE("api/collections/chore_templates/records/{id}")
    suspend fun deleteChoreTemplate(@Path("id") id: String): Response<Unit>

    @GET("api/collections/chore_logs/records")
    suspend fun listChoreLogs(
        @Query("perPage") perPage: Int = 200,
        @Query("sort") sort: String = "-created"
    ): PbListResponse<ChoreLogDto>

    @POST("api/collections/chore_logs/records")
    suspend fun createChoreLog(@Body body: CreateChoreLogRequest): ChoreLogDto

    @POST("api/chore/confirm")
    suspend fun confirmChore(@Body body: ConfirmChoreRequest): ConfirmChoreResponse

    @POST("api/chore/withdraw")
    suspend fun withdrawChoreLog(@Body body: WithdrawChoreRequest): WithdrawChoreResponse

    @GET("api/collections/points_ledger/records")
    suspend fun listPointsLedger(
        @Query("perPage") perPage: Int = 300,
        @Query("sort") sort: String = "-created"
    ): PbListResponse<PointsLedgerDto>

    @GET("api/collections/rewards/records")
    suspend fun listRewards(
        @Query("perPage") perPage: Int = 100,
        @Query("sort") sort: String = "cost"
    ): PbListResponse<RewardDto>

    @POST("api/collections/rewards/records")
    suspend fun createReward(@Body body: CreateRewardRequest): RewardDto

    @DELETE("api/collections/rewards/records/{id}")
    suspend fun deleteReward(@Path("id") id: String): Response<Unit>

    @POST("api/reward/redeem")
    suspend fun redeemReward(@Body body: RedeemRewardRequest): RedeemRewardResponse

    @GET("api/collections/coupons/records")
    suspend fun listCoupons(
        @Query("perPage") perPage: Int = 200,
        @Query("sort") sort: String = "-created"
    ): PbListResponse<CouponDto>

    @POST("api/coupon/use")
    suspend fun useCoupon(@Body body: UseCouponRequest): CouponStatusResponse

    @POST("api/coupon/cancel")
    suspend fun cancelCouponUse(@Body body: CouponActionRequest): CouponStatusResponse

    @POST("api/coupon/fulfill")
    suspend fun fulfillCoupon(@Body body: FulfillCouponRequest): CouponStatusResponse

    // v0.5 美食/旅行地图
    @GET("api/collections/pins/records")
    suspend fun listPins(
        @Query("perPage") perPage: Int = 300,
        @Query("sort") sort: String = "-visited_at,-created"
    ): PbListResponse<PinDto>

    @POST("api/collections/pins/records")
    suspend fun createPin(@Body body: SavePinRequest): PinDto

    @PATCH("api/collections/pins/records/{id}")
    suspend fun updatePin(
        @Path("id") id: String,
        @Body body: SavePinRequest
    ): PinDto

    @DELETE("api/collections/pins/records/{id}")
    suspend fun deletePin(@Path("id") id: String): Response<Unit>

    @GET("api/collections/user_locations/records")
    suspend fun listUserLocations(
        @Query("perPage") perPage: Int = 10
    ): PbListResponse<UserLocationDto>

    @POST("api/location/report")
    suspend fun reportLocation(@Body body: ReportLocationRequest): UserLocationDto

    // v0.6 推送、最近动态与应用更新
    @POST("api/push/register")
    suspend fun registerPushDevice(@Body body: RegisterPushRequest): RegisterPushResponse

    @POST("api/push/test")
    suspend fun sendTestPush(): TestPushResponse

    @GET("api/activity/recent")
    suspend fun getRecentActivities(): RecentActivityResponse

    @GET("api/collections/app_versions/records")
    suspend fun listAppVersions(
        @Query("sort") sort: String = "-version_code",
        @Query("perPage") perPage: Int = 1
    ): PbListResponse<AppVersionDto>

    @POST("api/backup/export")
    suspend fun exportBackup(@Body body: ExportBackupRequest): ResponseBody

    @POST("api/backup/import")
    suspend fun importBackup(@Body body: RequestBody): ImportBackupResponse

    // 恋爱清单（目标与成就）
    @GET("api/collections/bucket_items/records")
    suspend fun listBucketItems(
        @Query("perPage") perPage: Int = 300,
        @Query("sort") sort: String = "done,-done_at,-created"
    ): PbListResponse<BucketItemDto>

    @POST("api/collections/bucket_items/records")
    suspend fun createBucketItem(@Body body: CreateBucketItemRequest): BucketItemDto

    @PATCH("api/collections/bucket_items/records/{id}")
    suspend fun updateBucketItem(
        @Path("id") id: String,
        @Body body: UpdateBucketItemRequest
    ): BucketItemDto

    @PATCH("api/collections/bucket_items/records/{id}")
    suspend fun completeBucketItem(
        @Path("id") id: String,
        @Body body: CompleteBucketItemRequest
    ): BucketItemDto

    @DELETE("api/collections/bucket_items/records/{id}")
    suspend fun deleteBucketItem(@Path("id") id: String): Response<Unit>
}
