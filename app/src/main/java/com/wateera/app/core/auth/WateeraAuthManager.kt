package com.wateera.app.core.auth

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import com.wateera.app.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import net.openid.appauth.AuthState
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationService
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.ResponseTypeValues
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Serializable
data class SignedInAccount(
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val authMethod: String = "", // "NATIVE" or "BROWSER_PKCE"
    val lastSyncMillis: Long = 0L
)

sealed class NativeAuthStepResult {
    data class Ready(val account: SignedInAccount, val accessToken: String) : NativeAuthStepResult()
    data class NeedsResolution(val intentSender: android.content.IntentSender, val account: SignedInAccount) : NativeAuthStepResult()
    data class FallbackToBrowser(val reason: String) : NativeAuthStepResult()
    data class Error(val message: String) : NativeAuthStepResult()
}

/**
 * Dual-path production Google Sign-In & Drive OAuth manager:
 * - Path A: Native Android Credential Manager + AuthorizationClient (device Gmail account)
 * - Path B: Browser OAuth 2.0 PKCE + Chrome Custom Tabs via AppAuth (automatic fallback)
 * Encrypted AuthState persisted with hardware-backed Google Tink AES-256-GCM.
 */
@Singleton
class WateeraAuthManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val driveScope = "https://www.googleapis.com/auth/drive.file"
    private val redirectUri = Uri.parse("com.wateera.app:/oauth2redirect")
    private val authPrefs = context.getSharedPreferences("wateera_auth_encrypted", Context.MODE_PRIVATE)
    private val authStateKey = "tink_auth_state_b64"
    private val accountKey = "tink_account_b64"

    private val serviceConfig = AuthorizationServiceConfiguration(
        Uri.parse("https://accounts.google.com/o/oauth2/v2/auth"),
        Uri.parse("https://oauth2.googleapis.com/token")
    )

    init {
        runCatching { AeadConfig.register() }
    }

    private fun hardwareAead(): Aead {
        val keysetHandle = AndroidKeysetManager.Builder()
            .withSharedPref(context, "wateera_auth_tink_keyset", "wateera_auth_tink_prefs")
            .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
            .withMasterKeyUri("android-keystore://wateera_auth_master_key")
            .build()
            .keysetHandle
        return keysetHandle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)
    }

    fun isPlayServicesAvailable(): Boolean =
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS

    fun isOAuthConfigured(): Boolean =
        BuildConfig.WATEERA_GOOGLE_WEB_CLIENT_ID.isNotBlank() ||
            BuildConfig.WATEERA_GOOGLE_ANDROID_CLIENT_ID.isNotBlank()

    fun loadPersistedAccount(): SignedInAccount? = runCatching {
        val b64 = authPrefs.getString(accountKey, null) ?: return null
        val plain = hardwareAead().decrypt(Base64.decode(b64, Base64.NO_WRAP), "account".toByteArray())
        json.decodeFromString<SignedInAccount>(plain.toString(Charsets.UTF_8))
    }.getOrNull()

    fun saveAccount(account: SignedInAccount) {
        runCatching {
            val raw = Json.encodeToString(SignedInAccount.serializer(), account).toByteArray(Charsets.UTF_8)
            val enc = hardwareAead().encrypt(raw, "account".toByteArray())
            authPrefs.edit().putString(accountKey, Base64.encodeToString(enc, Base64.NO_WRAP)).apply()
        }
    }

    private fun saveAuthState(authState: AuthState) {
        runCatching {
            val raw = authState.jsonSerializeString().toByteArray(Charsets.UTF_8)
            val enc = hardwareAead().encrypt(raw, "auth_state".toByteArray())
            authPrefs.edit().putString(authStateKey, Base64.encodeToString(enc, Base64.NO_WRAP)).apply()
        }
    }

    private fun loadAuthState(): AuthState? = runCatching {
        val b64 = authPrefs.getString(authStateKey, null) ?: return null
        val plain = hardwareAead().decrypt(Base64.decode(b64, Base64.NO_WRAP), "auth_state".toByteArray())
        AuthState.jsonDeserialize(plain.toString(Charsets.UTF_8))
    }.getOrNull()

    fun clearSession() {
        authPrefs.edit().clear().apply()
    }

    /**
     * Path A — Native Device Gmail Sign-In via Credential Manager + AuthorizationClient.
     */
    suspend fun signInNative(activityContext: Context): NativeAuthStepResult {
        val webClientId = BuildConfig.WATEERA_GOOGLE_WEB_CLIENT_ID
        if (webClientId.isBlank()) {
            return NativeAuthStepResult.Error("أضف WATEERA_GOOGLE_WEB_CLIENT_ID في GitHub Secrets لتفعيل تسجيل الدخول بحساب Google.")
        }
        if (!isPlayServicesAvailable()) {
            return NativeAuthStepResult.FallbackToBrowser("خدمات Google Play غير متوفرة — جاري فتح المتصفح.")
        }
        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(webClientId)
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val response = credentialManager.getCredential(activityContext, request)
            val idCred = GoogleIdTokenCredential.createFrom(response.credential.data)
            val account = SignedInAccount(
                email = idCred.id,
                displayName = idCred.displayName ?: idCred.id,
                photoUrl = idCred.profilePictureUri?.toString().orEmpty(),
                authMethod = "NATIVE"
            )
            saveAccount(account)
            requestDriveScopeNative(activityContext, account, webClientId)
        } catch (_: NoCredentialException) {
            NativeAuthStepResult.FallbackToBrowser("مفيش حساب Gmail على الجهاز — جاري فتح المتصفح.")
        } catch (e: Exception) {
            NativeAuthStepResult.Error(e.localizedMessage ?: "تعذر تسجيل الدخول بحساب Google")
        }
    }

    private suspend fun requestDriveScopeNative(
        activityContext: Context,
        account: SignedInAccount,
        webClientId: String
    ): NativeAuthStepResult = suspendCancellableCoroutine { cont ->
        val authReq = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(driveScope)))
            .requestOfflineAccess(webClientId)
            .build()
        Identity.getAuthorizationClient(activityContext)
            .authorize(authReq)
            .addOnSuccessListener { result ->
                if (result.hasResolution() && result.pendingIntent != null) {
                    cont.resume(NativeAuthStepResult.NeedsResolution(result.pendingIntent!!.intentSender, account))
                } else {
                    val token = result.accessToken.orEmpty()
                    if (token.isNotBlank()) {
                        cont.resume(NativeAuthStepResult.Ready(account, token))
                    } else {
                        cont.resume(NativeAuthStepResult.Error("لم يتم منح صلاحية Google Drive"))
                    }
                }
            }
            .addOnFailureListener { err ->
                cont.resume(NativeAuthStepResult.Error(err.localizedMessage ?: "فشل طلب صلاحية Google Drive"))
            }
    }

    /**
     * Path B — Browser OAuth 2.0 PKCE intent via AppAuth (Chrome Custom Tabs).
     */
    fun createBrowserAuthIntent(authService: AuthorizationService): Intent? {
        val clientId = BuildConfig.WATEERA_GOOGLE_ANDROID_CLIENT_ID.ifBlank { BuildConfig.WATEERA_GOOGLE_WEB_CLIENT_ID }
        if (clientId.isBlank()) return null
        val authRequest = net.openid.appauth.AuthorizationRequest.Builder(
            serviceConfig,
            clientId,
            ResponseTypeValues.CODE,
            redirectUri
        )
            .setScopes("openid", "email", "profile", driveScope)
            .build()
        return authService.getAuthorizationRequestIntent(authRequest)
    }

    suspend fun handleBrowserAuthResult(
        intent: Intent,
        authService: AuthorizationService
    ): Result<SignedInAccount> = withContext(Dispatchers.IO) {
        val resp = AuthorizationResponse.fromIntent(intent)
        val ex = AuthorizationException.fromIntent(intent)
        if (ex != null || resp == null) {
            return@withContext Result.failure(ex ?: IllegalStateException("تم إلغاء تسجيل الدخول من المتصفح"))
        }
        val state = AuthState(resp, ex)
        val tokenPair = suspendCancellableCoroutine<Result<String>> { cont ->
            authService.performTokenRequest(resp.createTokenExchangeRequest()) { tokenResponse, tokenEx ->
                state.update(tokenResponse, tokenEx)
                saveAuthState(state)
                if (tokenEx != null || tokenResponse?.accessToken.isNullOrBlank()) {
                    cont.resume(Result.failure(tokenEx ?: IllegalStateException("فشل استلام Access Token")))
                } else {
                    cont.resume(Result.success(tokenResponse!!.accessToken!!))
                }
            }
        }
        val accessToken = tokenPair.getOrElse { return@withContext Result.failure(it) }
        val account = fetchGoogleUserInfo(accessToken).getOrElse {
            SignedInAccount(email = "", displayName = "مستخدم Google", authMethod = "BROWSER_PKCE")
        }
        saveAccount(account)
        Result.success(account)
    }

    suspend fun getValidAccessToken(authService: AuthorizationService): Result<String> {
        val state = loadAuthState()
        if (state != null) {
            return suspendCancellableCoroutine { cont ->
                state.performActionWithFreshTokens(authService) { accessToken, _, ex ->
                    saveAuthState(state)
                    if (ex != null || accessToken.isNullOrBlank()) {
                        cont.resume(Result.failure(ex ?: IllegalStateException("انتهت صلاحية الجلسة — سجل دخول تاني")))
                    } else {
                        cont.resume(Result.success(accessToken))
                    }
                }
            }
        }
        // Fallback: native silent re-authorization
        val webClientId = BuildConfig.WATEERA_GOOGLE_WEB_CLIENT_ID
        if (webClientId.isNotBlank() && isPlayServicesAvailable()) {
            val account = loadPersistedAccount() ?: return Result.failure(IllegalStateException("غير مسجل دخول"))
            return when (val r = requestDriveScopeNative(context, account, webClientId)) {
                is NativeAuthStepResult.Ready -> Result.success(r.accessToken)
                else -> Result.failure(IllegalStateException("يلزم تجديد صلاحية Google Drive"))
            }
        }
        return Result.failure(IllegalStateException("سجّل دخول بحساب Google الأول"))
    }

    private fun fetchGoogleUserInfo(accessToken: String): Result<SignedInAccount> = runCatching {
        val conn = (URL("https://www.googleapis.com/oauth2/v3/userinfo").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Authorization", "Bearer $accessToken")
            connectTimeout = 8_000
            readTimeout = 8_000
        }
        val body = conn.inputStream.bufferedReader().readText()
        conn.disconnect()
        val obj = json.parseToJsonElement(body).jsonObject
        SignedInAccount(
            email = obj["email"]?.jsonPrimitive?.content.orEmpty(),
            displayName = obj["name"]?.jsonPrimitive?.content.orEmpty(),
            photoUrl = obj["picture"]?.jsonPrimitive?.content.orEmpty(),
            authMethod = "BROWSER_PKCE"
        )
    }

    companion object {
        fun unusedPendingIntentGuard(context: Context, intent: Intent): PendingIntent =
            PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }
}
