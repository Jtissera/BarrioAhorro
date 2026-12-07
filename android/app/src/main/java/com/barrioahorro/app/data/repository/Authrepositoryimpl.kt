package com.barrioahorro.app.data.repository

import com.barrioahorro.app.data.local.datastore.AuthTokenDataStore
import com.barrioahorro.app.data.local.datastore.ClientLocationDataStore
import com.barrioahorro.app.data.remote.api.AuthApiService
import com.barrioahorro.app.data.remote.dto.AuthResponseDto
import com.barrioahorro.app.data.remote.dto.LoginRequestDto
import com.barrioahorro.app.data.remote.dto.RegisterRequestDto
import com.barrioahorro.app.domain.model.AuthError
import com.barrioahorro.app.domain.model.AuthSession
import com.barrioahorro.app.domain.model.SessionRefreshResult
import com.barrioahorro.app.domain.model.UserType
import com.barrioahorro.app.domain.repository.IAuthRepository
import com.barrioahorro.app.domain.repository.Result
import org.json.JSONObject
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject

private const val HTTP_UNAUTHORIZED = 401
private const val HTTP_CONFLICT = 409

class AuthRepositoryImpl @Inject constructor(
    private val authApiService: AuthApiService,
    private val authTokenDataStore: AuthTokenDataStore,
    private val clientLocationDataStore: ClientLocationDataStore,
) : IAuthRepository {

    override suspend fun register(
        email: String,
        password: String,
        userType: UserType,
    ): Result<AuthSession, AuthError> {
        val request = RegisterRequestDto(email, password, userType.name)
        return runCatching { authApiService.register(request) }
            .fold(
                onSuccess = { response -> response.toSessionResult() },
                onFailure = { it.toAuthResult() },
            )
    }

    override suspend fun login(email: String, password: String): Result<AuthSession, AuthError> {
        val request = LoginRequestDto(email, password)
        return runCatching { authApiService.login(request) }
            .fold(
                onSuccess = { response -> response.toSessionResult() },
                onFailure = { it.toAuthResult() },
            )
    }

    override suspend fun hasActiveSession(): Boolean =
        authTokenDataStore.currentToken() != null


    override suspend fun logout() {
        authTokenDataStore.clearSession()
        clientLocationDataStore.clear()
    }

    private suspend fun Response<AuthResponseDto>.toSessionResult(): Result<AuthSession, AuthError> {
        val body = body()
        if (!isSuccessful || body == null) {
            return Result.Failure(mapHttpError(code(), errorBody()?.string()))
        }

        authTokenDataStore.saveSession(body.accessToken, body.tipoUsuario)

        return Result.Success(
            AuthSession(
                userId = body.userId,
                email = body.email,
                userType = UserType.valueOf(body.tipoUsuario),
                accessToken = body.accessToken,
            ),
        )
    }

    private fun mapHttpError(httpCode: Int, errorBody: String?): AuthError {
        // El backend responde { "error": "mensaje claro" }: se muestra tal cual en los 4xx.
        val serverMessage = runCatching { JSONObject(errorBody.orEmpty()).optString("error") }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
        return when {
            httpCode == HTTP_UNAUTHORIZED -> AuthError.InvalidCredentials
            httpCode == HTTP_CONFLICT -> AuthError.EmailAlreadyExists
            httpCode in 400..499 -> AuthError.Unknown(message = serverMessage ?: "Revisá los datos e intentá de nuevo.")
            else -> AuthError.Unknown(message = MSG_SERVER_PROBLEM)
        }
    }

    private fun Throwable.toAuthResult(): Result<AuthSession, AuthError> =
        Result.Failure(
            when (this) {
                is IOException -> AuthError.NoConnection
                else -> AuthError.Unknown(message = MSG_UNEXPECTED)
            },
        )

    override suspend fun refreshSession(): SessionRefreshResult =
        runCatching { authApiService.refresh() }.fold(
            onSuccess = { response ->
                val body = response.body()
                when {
                    response.isSuccessful && body != null -> {
                        authTokenDataStore.saveSession(body.accessToken, body.tipoUsuario)
                        SessionRefreshResult.REFRESHED
                    }
                    response.code() == 401 || response.code() == 403 -> SessionRefreshResult.REJECTED
                    else -> SessionRefreshResult.UNREACHABLE
                }
            },
            onFailure = { SessionRefreshResult.UNREACHABLE },
        )
}