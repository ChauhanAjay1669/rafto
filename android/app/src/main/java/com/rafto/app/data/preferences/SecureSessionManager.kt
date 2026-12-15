package com.rafto.app.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.rafto.app.domain.model.AppLanguage
import com.rafto.app.domain.model.DriverPermissions
import com.rafto.app.domain.model.UserRole
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

data class SessionState(
    val isLoggedIn: Boolean = false,
    val userId: String = "",
    val organizationId: String = "local-org",
    val fullName: String = "",
    val email: String = "",
    val role: UserRole = UserRole.OWNER,
    val assignedVehicleId: String? = null,
    val assignedDriverId: String? = null,
    val activeVehicleId: String? = null,
    val accessToken: String = "",
    val language: AppLanguage = AppLanguage.ENGLISH,
    val isDarkMode: Boolean = false,
    val isDemoMode: Boolean = false,
    val driverPermissions: DriverPermissions = DriverPermissions()
)

@Singleton
class SecureSessionManager @Inject constructor(
    @ApplicationContext context: Context
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val prefs: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "rafto_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (_: Exception) {
        context.getSharedPreferences("rafto_prefs_fallback", Context.MODE_PRIVATE)
    }

    private val _session = MutableStateFlow(loadSession())
    val session: StateFlow<SessionState> = _session.asStateFlow()

    private fun loadSession(): SessionState {
        val roleStr = prefs.getString("role", UserRole.OWNER.name) ?: UserRole.OWNER.name
        val langStr = prefs.getString("language", AppLanguage.ENGLISH.name) ?: AppLanguage.ENGLISH.name
        val permsStr = prefs.getString("driver_permissions", "{}") ?: "{}"
        val perms = runCatching { json.decodeFromString<DriverPermissions>(permsStr) }.getOrDefault(DriverPermissions())
        return SessionState(
            isLoggedIn = prefs.getBoolean("is_logged_in", false),
            userId = prefs.getString("user_id", "") ?: "",
            organizationId = prefs.getString("org_id", "local-org") ?: "local-org",
            fullName = prefs.getString("full_name", "") ?: "",
            email = prefs.getString("email", "") ?: "",
            role = runCatching { UserRole.valueOf(roleStr) }.getOrDefault(UserRole.OWNER),
            assignedVehicleId = prefs.getString("assigned_vehicle_id", null),
            assignedDriverId = prefs.getString("assigned_driver_id", null),
            activeVehicleId = prefs.getString("active_vehicle_id", null),
            accessToken = prefs.getString("access_token", "") ?: "",
            language = runCatching { AppLanguage.valueOf(langStr) }.getOrDefault(AppLanguage.ENGLISH),
            isDarkMode = prefs.getBoolean("dark_mode", false),
            isDemoMode = prefs.getBoolean("demo_mode", false),
            driverPermissions = perms
        )
    }

    fun saveLogin(
        userId: String,
        organizationId: String,
        fullName: String,
        email: String,
        role: UserRole,
        accessToken: String = "",
        isDemoMode: Boolean = false
    ) {
        prefs.edit()
            .putBoolean("is_logged_in", true)
            .putString("user_id", userId)
            .putString("org_id", organizationId)
            .putString("full_name", fullName)
            .putString("email", email)
            .putString("role", role.name)
            .putString("access_token", accessToken)
            .putBoolean("demo_mode", isDemoMode)
            .apply()
        _session.value = loadSession()
    }

    fun switchRole(role: UserRole) {
        prefs.edit().putString("role", role.name).apply()
        _session.value = loadSession()
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString("language", language.name).apply()
        _session.value = loadSession()
    }

    fun setDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean("dark_mode", enabled).apply()
        _session.value = loadSession()
    }

    fun setActiveVehicle(vehicleId: String?) {
        prefs.edit().putString("active_vehicle_id", vehicleId).apply()
        _session.value = loadSession()
    }

    fun setDemoMode(enabled: Boolean) {
        prefs.edit().putBoolean("demo_mode", enabled).apply()
        _session.value = loadSession()
    }

    fun updateDriverPermissions(permissions: DriverPermissions) {
        prefs.edit().putString("driver_permissions", json.encodeToString(permissions)).apply()
        _session.value = loadSession()
    }

    fun logout() {
        val lang = prefs.getString("language", AppLanguage.ENGLISH.name)
        val dark = prefs.getBoolean("dark_mode", false)
        prefs.edit().clear()
            .putString("language", lang)
            .putBoolean("dark_mode", dark)
            .apply()
        _session.value = loadSession()
    }
}
