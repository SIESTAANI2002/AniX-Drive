package com.animesh.anix.drive.data.remote

import com.animesh.anix.drive.data.remote.model.TokenResponseDto
import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

interface OAuthApiService {

    @FormUrlEncoded
    @POST("token")
    suspend fun refreshToken(
        @Field("client_id") clientId: String,
        @Field("refresh_token") refreshToken: String,
        @Field("grant_type") grantType: String = "refresh_token",
        @Field("client_secret") clientSecret: String? = null
    ): Response<TokenResponseDto>

    @FormUrlEncoded
    @POST("token")
    suspend fun exchangeAuthCode(
        @Field("code") authCode: String,
        @Field("client_id") clientId: String,
        @Field("grant_type") grantType: String = "authorization_code",
        @Field("redirect_uri") redirectUri: String = "",
        @Field("client_secret") clientSecret: String? = null,
        @Field("code_verifier") codeVerifier: String? = null
    ): Response<TokenResponseDto>
}
