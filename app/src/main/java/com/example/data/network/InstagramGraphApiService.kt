package com.example.data.network

import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface InstagramGraphApiService {
    @GET("v21.0/me")
    suspend fun getMe(
        @Query("access_token") accessToken: String,
        @Query("fields") fields: String = "id,user_id,username,name,account_type,profile_picture_url,biography,followers_count,follows_count,media_count"
    ): Response<IgMeResponse>

    @GET("v21.0/me/media")
    suspend fun getMyMedia(
        @Query("access_token") accessToken: String,
        @Query("fields") fields: String = "id,caption,media_type,media_url,thumbnail_url,permalink,timestamp,like_count,comments_count",
        @Query("limit") limit: Int = 25
    ): Response<IgMediaListResponse>

    @GET("v21.0/{mediaId}/comments")
    suspend fun getMediaComments(
        @Path("mediaId") mediaId: String,
        @Query("access_token") accessToken: String,
        @Query("fields") fields: String = "id,text,username,timestamp,like_count"
    ): Response<IgCommentsResponse>

    @FormUrlEncoded
    @POST("v21.0/{commentId}/replies")
    suspend fun replyToComment(
        @Path("commentId") commentId: String,
        @Field("access_token") accessToken: String,
        @Field("message") message: String
    ): Response<IgReplyResponse>

    @GET("v21.0/me/insights")
    suspend fun getAccountInsights(
        @Query("access_token") accessToken: String,
        @Query("metric") metric: String = "reach,views,profile_views,accounts_engaged",
        @Query("period") period: String = "day"
    ): Response<IgInsightsResponse>

    @GET("v21.0/me/conversations")
    suspend fun getConversations(
        @Header("Authorization") bearerToken: String,
        @Query("platform") platform: String = "instagram"
    ): Response<IgConversationsResponse>

    @FormUrlEncoded
    @POST("v21.0/{igUserId}/media")
    suspend fun createMediaContainer(
        @Path("igUserId") igUserId: String,
        @Field("access_token") accessToken: String,
        @Field("media_type") mediaType: String?,
        @Field("image_url") imageUrl: String?,
        @Field("video_url") videoUrl: String?,
        @Field("caption") caption: String
    ): Response<IgContainerResponse>

    @FormUrlEncoded
    @POST("v21.0/{igUserId}/media_publish")
    suspend fun publishMediaContainer(
        @Path("igUserId") igUserId: String,
        @Field("access_token") accessToken: String,
        @Field("creation_id") creationId: String
    ): Response<IgContainerResponse>

    @GET("v21.0/{containerId}")
    suspend fun getContainerStatus(
        @Path("containerId") containerId: String,
        @Query("access_token") accessToken: String,
        @Query("fields") fields: String = "id,status_code"
    ): Response<IgContainerResponse>
}
