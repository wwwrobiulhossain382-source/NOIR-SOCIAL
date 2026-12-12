package com.example.data.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

interface NoirBackendApiService {
    @GET("health")
    suspend fun checkHealth(): Response<BackendHealthResponse>

    @POST("oauth/exchange")
    suspend fun exchangeOAuthCode(
        @Header("Authorization") firebaseBearerToken: String,
        @Body request: BackendOAuthExchangeRequest
    ): Response<BackendOAuthExchangeResponse>

    @POST("oauth/refresh")
    suspend fun refreshPlatformToken(
        @Header("Authorization") firebaseBearerToken: String,
        @Body request: BackendPlatformActionRequest
    ): Response<BackendActionResponse>

    @POST("oauth/revoke")
    suspend fun revokePlatformToken(
        @Header("Authorization") firebaseBearerToken: String,
        @Body request: BackendPlatformActionRequest
    ): Response<BackendActionResponse>

    @POST("api/sync")
    suspend fun triggerAccountSync(
        @Header("Authorization") firebaseBearerToken: String,
        @Body request: BackendPlatformActionRequest
    ): Response<BackendActionResponse>

    @POST("api/publish")
    suspend fun executePublish(
        @Header("Authorization") firebaseBearerToken: String,
        @Body request: BackendPlatformActionRequest
    ): Response<BackendActionResponse>

    @POST("api/schedule")
    suspend fun registerScheduledPublish(
        @Header("Authorization") firebaseBearerToken: String,
        @Body request: BackendPlatformActionRequest
    ): Response<BackendActionResponse>

    @POST("api/comment-reply")
    suspend fun sendCommentReply(
        @Header("Authorization") firebaseBearerToken: String,
        @Body request: BackendPlatformActionRequest
    ): Response<BackendActionResponse>

    @POST("api/message-send")
    suspend fun sendDirectMessage(
        @Header("Authorization") firebaseBearerToken: String,
        @Body request: BackendPlatformActionRequest
    ): Response<BackendActionResponse>
}
