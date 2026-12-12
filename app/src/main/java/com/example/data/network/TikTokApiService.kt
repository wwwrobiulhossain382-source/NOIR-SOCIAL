package com.example.data.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

interface TikTokApiService {
    @GET("v2/user/info/")
    suspend fun getUserInfo(
        @Header("Authorization") bearerToken: String,
        @Query("fields") fields: String = "open_id,union_id,avatar_url,display_name,bio_description,profile_deep_link,is_verified,follower_count,following_count,likes_count,video_count"
    ): Response<TikTokUserInfoResponse>

    @POST("v2/video/list/")
    suspend fun listVideos(
        @Header("Authorization") bearerToken: String,
        @Query("fields") fields: String = "id,title,video_description,duration,cover_image_url,share_url,embed_link,create_time,like_count,comment_count,share_count,view_count",
        @Body body: TikTokVideoListRequest = TikTokVideoListRequest()
    ): Response<TikTokVideoListResponse>

    @POST("v2/post/publish/creator_info/query/")
    suspend fun queryCreatorInfo(
        @Header("Authorization") bearerToken: String
    ): Response<TikTokCreatorInfoResponse>

    @POST("v2/post/publish/video/init/")
    suspend fun initVideoPublish(
        @Header("Authorization") bearerToken: String,
        @Body body: TikTokVideoPublishInitRequest
    ): Response<TikTokPublishInitResponse>

    @POST("v2/post/publish/status/fetch/")
    suspend fun fetchPublishStatus(
        @Header("Authorization") bearerToken: String,
        @Body body: TikTokPublishStatusRequest
    ): Response<TikTokPublishStatusResponse>
}
