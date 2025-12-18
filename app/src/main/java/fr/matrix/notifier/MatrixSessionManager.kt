package fr.matrix.notifier

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import android.util.Log
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.matrix.android.sdk.api.Matrix
import org.matrix.android.sdk.api.session.Session
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

object MatrixSessionManager {

    private var session: Session? = null
    private var syncJob: Job? = null
    private lateinit var context: Context
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun init(context: Context) {
        this.context = context.applicationContext
    }

    suspend fun getSession(): Session? {
        if (session != null && session?.isOpenable() == true) {
            startSync()
            return session
        }

        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        val sharedPreferences = EncryptedSharedPreferences.create(
            "secret_shared_prefs",
            masterKeyAlias,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

        val homeserverUrl = sharedPreferences.getString("homeserver_url", null)
        val username = sharedPreferences.getString("username", null)
        val password = sharedPreferences.getString("password", null)

        if (homeserverUrl != null && username != null && password != null) {
            try {
                val newSession = Matrix.getInstance(context).authenticationService()
                    .directAuthentication(homeserverUrl, username, password, "Matrix Notifier")
                session = newSession
                startSync()
                return session
            } catch (e: Exception) {
                Log.e("MatrixSessionManager", "Error getting session", e)
                return null
            }
        } else {
            return null
        }
    }

    fun scheduleStopSync() {
        syncJob?.cancel()
        syncJob = scope.launch {
            delay(10000) // 10 seconds
            stopSync()
        }
    }

    private fun startSync() {
        syncJob?.cancel()
        session?.startSync(true)
    }

    private fun stopSync() {
        session?.stopSync()
    }
}