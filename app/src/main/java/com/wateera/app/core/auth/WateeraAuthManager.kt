package com.wateera.app.core.auth

import android.accounts.Account
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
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
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import net.openid.appauth.AuthState
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationService
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.CodeVerifierUtil
import net.openid.appauth.ResponseTypeValues
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Serializable
data class SignedInAccount(
    val email: String = "",
    val isEmailVerified: Boolean = true,
    val displayName: String = "",
    val photoUrl: String = "",
    val idToken: String = "",
    val authMethod: String = "", // "NATIVE_GMS" or "BROWSER_APPAUTH"
    val lastSyncMillis: Long = 0L
)

/**
 * Unified Tink-encrypted OAuth session persisted for both Native GMS (Path A)
 * and Browser AppAuth PKCE (Path B).
 */
@Serializable
data class WateeraAuthSession(
    val provider: String = "", // "NATIVE_GMS" | "BROWSER_APPAUTH"
    val email: String = "",
    val isEmailVerified: Boolean = true,
    val displayName: String = "",
    val photoUrl: String = "",
    val idToken: String = "",
    val accessToken: String = "",
    val refreshToken: String? = null,
    val accessTokenExpiresAtMillis: Long = 0L,
    val appAuthStateJson: String? = null,
    val lastSyncMillis: Long = 0L
) {
    fun isAccessTokenFresh(nowMillis: Long = System.currentTimeMillis()): Boolean =
        accessToken.isNotBlank() && nowMillis < (accessTokenExpiresAtMillis - 60_000L)

    fun toSignedInAccount(): SignedInAccount = SignedInAccount(
        email = email,
        isEmailVerified = isEmailVerified,
        displayName = displayName,
        photoUrl = photoUrl,
        idToken = idToken,
        authMethod = provider,
        lastSyncMillis = lastSyncMillis
    )
}

sealed class NativeAuthStepResult {
    data class Ready(val account: SignedInAccount, val accessToken: String) : NativeAuthStepResult()
    data class NeedsResolution(val intentSender: android.content.IntentSender, val account: SignedInAccount) : NativeAuthStepResult()
    data class FallbackToBrowser(val reason: String) : NativeAuthStepResult()
    data class Error(val message: String) : NativeAuthStepResult()
}

/**
 * Dual-path production Google Sign-In & Drive OAuth manager:
 * - Path A: Native Android Credential Manager + AuthorizationClient (device Gmail picker)
 * - Path B: Browser OAuth 2.0 PKCE + Chrome Custom Tabs via AppAuth (separate Android Client ID)
 * Unified WateeraAuthSession persisted with hardware-backed Google Tink AES-256-GCM.
 */
@Singleton
class WateeraAuthManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val driveScope = "https://www.googleapis.com/auth/drive.file"
    private val authPrefs = context.getSharedPreferences("wateera_auth_encrypted", Context.MODE_PRIVATE)
    private val sessionKey = "tink_unified_session_b64"
    private val legacyAuthStateKey = "tink_auth_state_b64"
    private val legacyAccountKey = "tink_account_b64"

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

    fun saveSession(session: WateeraAuthSession) {
        runCatching {
            val raw = json.encodeToString(session).toByteArray(Charsets.UTF_8)
            val enc = hardwareAead().encrypt(raw, "wateera_session".toByteArray())
            authPrefs.edit()
                .putString(sessionKey, Base64.encodeToString(enc, Base64.NO_WRAP))
                .apply()
        }
    }

    fun loadSession(): WateeraAuthSession? = runCatching {
        val b64 = authPrefs.getString(sessionKey, null)
        if (b64 != null) {
            val plain = hardwareAead().decrypt(Base64.decode(b64, Base64.NO_WRAP), "wateera_session".toByteArray())
            return@runCatching json.decodeFromString<WateeraAuthSession>(plain.toString(Charsets.UTF_8))
        }
        // Seamless migration from legacy split keys if present
        val legacyAccB64 = authPrefs.getString(legacyAccountKey, null) ?: return@runCatching null
        val accPlain = hardwareAead().decrypt(Base64.decode(legacyAccB64, Base64.NO_WRAP), "account".toByteArray())
        val acc = json.decodeFromString<SignedInAccount>(accPlain.toString(Charsets.UTF_8))
        val legacyStateJson = authPrefs.getString(legacyAuthStateKey, null)?.let { stateB64 ->
            hardwareAead().decrypt(Base64.decode(stateB64, Base64.NO_WRAP), "auth_state".toByteArray())
                .toString(Charsets.UTF_8)
        }
        WateeraAuthSession(
            provider = if (legacyStateJson != null) PROVIDER_BROWSER_APPAUTH else PROVIDER_NATIVE_GMS,
            email = acc.email,
            isEmailVerified = acc.isEmailVerified,
            displayName = acc.displayName,
            photoUrl = acc.photoUrl,
            idToken = acc.idToken,
            appAuthStateJson = legacyStateJson,
            lastSyncMillis = acc.lastSyncMillis
        ).also { saveSession(it) }
    }.getOrNull()

    fun loadPersistedAccount(): SignedInAccount? =
        loadSession()?.takeIf { it.email.isNotBlank() || it.accessToken.isNotBlank() }?.toSignedInAccount()

    fun saveAccount(account: SignedInAccount) {
        val current = loadSession()
        val updated = (current ?: WateeraAuthSession()).copy(
            provider = account.authMethod.ifBlank { current?.provider ?: PROVIDER_NATIVE_GMS },
            email = account.email.ifBlank { current?.email.orEmpty() },
            isEmailVerified = account.isEmailVerified,
            displayName = account.displayName.ifBlank { current?.displayName.orEmpty() },
            photoUrl = account.photoUrl.ifBlank { current?.photoUrl.orEmpty() },
            idToken = account.idToken.ifBlank { current?.idToken.orEmpty() },
            lastSyncMillis = if (account.lastSyncMillis > 0L) account.lastSyncMillis else (current?.lastSyncMillis ?: 0L)
        )
        saveSession(updated)
    }

    /**
     * Persists the authorized Native GMS access token + account metadata into encrypted Tink storage
     * so subsequent getValidAccessToken() calls immediately find the live session.
     */
    fun persistNativeSession(
        account: SignedInAccount,
        accessToken: String,
        expiresInMillis: Long = DEFAULT_TOKEN_LIFETIME_MS
    ): SignedInAccount {
        val existing = loadSession()
        val now = System.currentTimeMillis()
        val normalizedAccount = account.copy(
            authMethod = PROVIDER_NATIVE_GMS,
            idToken = account.idToken.ifBlank { existing?.idToken.orEmpty() }
        )
        saveSession(
            WateeraAuthSession(
                provider = PROVIDER_NATIVE_GMS,
                email = normalizedAccount.email,
                isEmailVerified = normalizedAccount.isEmailVerified,
                displayName = normalizedAccount.displayName,
                photoUrl = normalizedAccount.photoUrl,
                idToken = normalizedAccount.idToken,
                accessToken = accessToken,
                accessTokenExpiresAtMillis = if (accessToken.isNotBlank()) now + expiresInMillis else 0L,
                lastSyncMillis = if (normalizedAccount.lastSyncMillis > 0L) normalizedAccount.lastSyncMillis else (existing?.lastSyncMillis ?: 0L)
            )
        )
        return normalizedAccount
    }

    fun clearSession() {
        authPrefs.edit().clear().apply()
    }

    /**
     * Path A — Native Device Gmail Sign-In via Credential Manager + AuthorizationClient.
     * Displays all Gmail accounts on the phone (filterByAuthorizedAccounts = false, autoSelect = false).
     */
    suspend fun signInNative(activityContext: Context): NativeAuthStepResult {
        val webClientId = BuildConfig.WATEERA_GOOGLE_WEB_CLIENT_ID.trim()
        if (webClientId.isBlank()) {
            return if (BuildConfig.WATEERA_GOOGLE_ANDROID_CLIENT_ID.isNotBlank()) {
                NativeAuthStepResult.FallbackToBrowser("لم يتم ضبط WATEERA_GOOGLE_WEB_CLIENT_ID — جاري فتح تسجيل الدخول عبر المتصفح.")
            } else {
                NativeAuthStepResult.Error("أضف WATEERA_GOOGLE_WEB_CLIENT_ID في GitHub Secrets لتفعيل تسجيل الدخول بحساب Google.")
            }
        }
        if (!isPlayServicesAvailable()) {
            return NativeAuthStepResult.FallbackToBrowser("خدمات Google Play غير متوفرة — جاري فتح المتصفح لتسجيل الدخول.")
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
                isEmailVerified = true,
                displayName = idCred.displayName ?: idCred.id,
                photoUrl = idCred.profilePictureUri?.toString().orEmpty(),
                idToken = idCred.idToken,
                authMethod = PROVIDER_NATIVE_GMS
            )
            // Persist account & idToken immediately before scope authorization
            persistNativeSession(account = account, accessToken = "")
            requestDriveScopeNative(activityContext, account)
        } catch (_: NoCredentialException) {
            NativeAuthStepResult.FallbackToBrowser("مفيش حساب Gmail مسجّل على الموبايل — جاري فتح المتصفح لتسجيل الدخول.")
        } catch (_: GetCredentialCancellationException) {
            NativeAuthStepResult.Error("تم إلغاء اختيار الحساب")
        } catch (e: Exception) {
            NativeAuthStepResult.Error(e.localizedMessage ?: "تعذر تسجيل الدخول بحساب Google")
        }
    }

    private suspend fun requestDriveScopeNative(
        targetContext: Context,
        account: SignedInAccount
    ): NativeAuthStepResult = suspendCancellableCoroutine { cont ->
        val reqBuilder = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(driveScope)))
        if (account.email.isNotBlank()) {
            reqBuilder.setAccount(Account(account.email, "com.google"))
        }
        Identity.getAuthorizationClient(targetContext)
            .authorize(reqBuilder.build())
            .addOnSuccessListener { result ->
                if (result.hasResolution() && result.pendingIntent != null) {
                    cont.resume(NativeAuthStepResult.NeedsResolution(result.pendingIntent!!.intentSender, account))
                } else {
                    val token = result.accessToken.orEmpty()
                    if (token.isNotBlank()) {
                        val saved = persistNativeSession(account = account, accessToken = token)
                        cont.resume(NativeAuthStepResult.Ready(saved, token))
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
     * Strictly requires WATEERA_GOOGLE_ANDROID_CLIENT_ID (never falls back to Web Client ID).
     */
    fun createBrowserAuthIntent(authService: AuthorizationService): Result<Intent> {
        val androidClientId = BuildConfig.WATEERA_GOOGLE_ANDROID_CLIENT_ID.trim()
        return validateBrowserClientId(androidClientId).map { validClientId ->
            val redirectUri = resolveBrowserRedirectUri(validClientId)
            val codeVerifier = CodeVerifierUtil.generateRandomCodeVerifier()
            val authRequest = net.openid.appauth.AuthorizationRequest.Builder(
                serviceConfig,
                validClientId,
                ResponseTypeValues.CODE,
                redirectUri
            )
                .setScopes("openid", "email", "profile", driveScope)
                .setCodeVerifier(codeVerifier)
                .build()
            authService.getAuthorizationRequestIntent(authRequest)
        }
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
        data class BrowserTokens(
            val accessToken: String,
            val idToken: String,
            val refreshToken: String?,
            val expiresAtMillis: Long
        )
        val tokenRes = suspendCancellableCoroutine<Result<BrowserTokens>> { cont ->
            // PKCE code_verifier from AuthorizationRequest is sent automatically with no client_secret
            authService.performTokenRequest(resp.createTokenExchangeRequest()) { tokenResponse, tokenEx ->
                state.update(tokenResponse, tokenEx)
                val access = tokenResponse?.accessToken
                if (tokenEx != null || access.isNullOrBlank()) {
                    cont.resume(Result.failure(tokenEx ?: IllegalStateException("فشل استلام Access Token عبر PKCE")))
                } else {
                    val exp = tokenResponse.accessTokenExpirationTime
                        ?: (System.currentTimeMillis() + DEFAULT_TOKEN_LIFETIME_MS)
                    cont.resume(
                        Result.success(
                            BrowserTokens(
                                accessToken = access,
                                idToken = tokenResponse.idToken.orEmpty(),
                                refreshToken = tokenResponse.refreshToken ?: state.refreshToken,
                                expiresAtMillis = exp
                            )
                        )
                    )
                }
            }
        }
        val tokens = tokenRes.getOrElse { return@withContext Result.failure(it) }
        val fetched = fetchGoogleUserInfo(tokens.accessToken).getOrElse {
            SignedInAccount(
                email = "",
                isEmailVerified = true,
                displayName = "مستخدم Google",
                authMethod = PROVIDER_BROWSER_APPAUTH
            )
        }
        val session = WateeraAuthSession(
            provider = PROVIDER_BROWSER_APPAUTH,
            email = fetched.email,
            isEmailVerified = fetched.isEmailVerified,
            displayName = fetched.displayName,
            photoUrl = fetched.photoUrl,
            idToken = tokens.idToken,
            accessToken = tokens.accessToken,
            refreshToken = tokens.refreshToken,
            accessTokenExpiresAtMillis = tokens.expiresAtMillis,
            appAuthStateJson = state.jsonSerializeString()
        )
        saveSession(session)
        Result.success(session.toSignedInAccount())
    }

    suspend fun getValidAccessToken(authService: AuthorizationService): Result<String> {
        val session = loadSession() ?: return Result.failure(IllegalStateException("سجّل دخول بحساب Google الأول"))

        // 1. Return persisted access token immediately if still valid
        if (session.isAccessTokenFresh()) {
            return Result.success(session.accessToken)
        }

        // 2. Refresh Browser AppAuth PKCE session
        if (session.provider == PROVIDER_BROWSER_APPAUTH && !session.appAuthStateJson.isNullOrBlank()) {
            val state = runCatching { AuthState.jsonDeserialize(session.appAuthStateJson) }.getOrNull()
            if (state != null) {
                return suspendCancellableCoroutine { cont ->
                    state.performActionWithFreshTokens(authService) { accessToken, idToken, ex ->
                        if (ex != null || accessToken.isNullOrBlank()) {
                            cont.resume(Result.failure(ex ?: IllegalStateException("انتهت صلاحية الجلسة — سجّل دخول تاني")))
                        } else {
                            val exp = state.accessTokenExpirationTime
                                ?: (System.currentTimeMillis() + DEFAULT_TOKEN_LIFETIME_MS)
                            saveSession(
                                session.copy(
                                    accessToken = accessToken,
                                    idToken = idToken?.takeIf { it.isNotBlank() } ?: session.idToken,
                                    refreshToken = state.refreshToken ?: session.refreshToken,
                                    accessTokenExpiresAtMillis = exp,
                                    appAuthStateJson = state.jsonSerializeString()
                                )
                            )
                            cont.resume(Result.success(accessToken))
                        }
                    }
                }
            }
        }

        // 3. Silently re-authorize Native GMS session via Google Play Services
        if (isPlayServicesAvailable()) {
            val account = session.toSignedInAccount()
            return when (val r = requestDriveScopeNative(context, account)) {
                is NativeAuthStepResult.Ready -> Result.success(r.accessToken)
                else -> Result.failure(IllegalStateException("انتهت صلاحية الجلسة — افتح الإعدادات واضغط مزامنة لتجديد الإذن"))
            }
        }

        return Result.failure(IllegalStateException("سجّل دخول بحساب Google الأول"))
    }

    suspend fun getValidIdToken(authService: AuthorizationService): String? {
        val session = loadSession() ?: return null
        if (session.provider == PROVIDER_BROWSER_APPAUTH && !session.appAuthStateJson.isNullOrBlank()) {
            getValidAccessToken(authService)
            return loadSession()?.idToken?.ifBlank { loadSession()?.accessToken }
        }
        return session.idToken.ifBlank { getValidAccessToken(authService).getOrNull() }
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
        val verified = obj["email_verified"]?.jsonPrimitive?.booleanOrNull ?: true
        SignedInAccount(
            email = obj["email"]?.jsonPrimitive?.content.orEmpty(),
            isEmailVerified = verified,
            displayName = obj["name"]?.jsonPrimitive?.content.orEmpty(),
            photoUrl = obj["picture"]?.jsonPrimitive?.content.orEmpty(),
            authMethod = PROVIDER_BROWSER_APPAUTH
        )
    }

    companion object {
        const val PROVIDER_NATIVE_GMS = "NATIVE_GMS"
        const val PROVIDER_BROWSER_APPAUTH = "BROWSER_APPAUTH"
        private const val DEFAULT_TOKEN_LIFETIME_MS = 50L * 60_000L

        internal fun validateBrowserClientId(androidClientId: String): Result<String> {
            val clean = androidClientId.trim()
            if (clean.isBlank()) {
                return Result.failure(
                    IllegalStateException("أضف WATEERA_GOOGLE_ANDROID_CLIENT_ID (من نوع Android) في GitHub Secrets لتفعيل تسجيل الدخول عبر المتصفح.")
                )
            }
            return Result.success(clean)
        }

        internal fun resolveBrowserRedirectUri(androidClientId: String): Uri {
            val scheme = resolveBrowserRedirectScheme(androidClientId)
            return Uri.parse("$scheme:/oauth2redirect")
        }

        internal fun resolveBrowserRedirectScheme(androidClientId: String): String {
            val clean = androidClientId.trim()
            return if (clean.endsWith(".apps.googleusercontent.com")) {
                "com.googleusercontent.apps." + clean.removeSuffix(".apps.googleusercontent.com")
            } else {
                "com.wateera.app"
            }
        }

        fun unusedPendingIntentGuard(context: Context, intent: Intent): PendingIntent =
            PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }
}
