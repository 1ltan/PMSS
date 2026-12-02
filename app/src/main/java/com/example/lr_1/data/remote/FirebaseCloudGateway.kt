package com.example.lr_1.data.remote

import android.content.Context
import com.example.lr_1.BuildConfig
import com.example.lr_1.domain.RemoteCommand
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

internal class FirebaseCloudGateway(
    private val services: Lazy<Pair<FirebaseAuth, FirebaseDatabase>>,
) : CloudGateway {
    private val auth get() = services.value.first
    private val database get() = services.value.second
    private val signInLock = Mutex()

    override suspend fun upload(id: Long, payload: SensorPayload) {
        val uid = userId()
        // Reuse the same key on retry if Room has yet to acknowledge a successful write.
        val key = "${payload.timestamp}-$id"
        firebaseRequest("write Firebase report") {
            database.reference.child("reports").child(uid).child(key).setValue(payload).await()
            Unit
        }
    }

    override suspend fun readRemoteCommand(): RemoteCommand? {
        val uid = userId()
        return firebaseRequest("read Firebase command") {
            database.reference.child("commands").child(uid).child("19").get().await()
        }
            .getValue(RemoteCommandPayload::class.java)?.toDomainCommand()
    }

    private suspend fun userId(): String = signInLock.withLock {
        auth.currentUser?.uid ?: firebaseRequest("sign in to Firebase") {
            checkNotNull(auth.signInAnonymously().await().user).uid
        }
    }

    private suspend fun <T : Any> firebaseRequest(name: String, operation: suspend () -> T): T =
        checkNotNull(withTimeoutOrNull(15_000L) { operation() }) { "Timed out while attempting to $name" }

    companion object {
        private const val DEMO_PROJECT_ID = "demo-smart-blind"

        fun fromConfig(context: Context): CloudGateway? {
            val host = BuildConfig.FIREBASE_EMULATOR_HOST
            val live = listOf(
                BuildConfig.FIREBASE_PROJECT_ID,
                BuildConfig.FIREBASE_APPLICATION_ID,
                BuildConfig.FIREBASE_API_KEY,
                BuildConfig.FIREBASE_DATABASE_URL,
            )
            if (host.isBlank() && live.all(String::isBlank)) return null
            val projectId = if (host.isBlank()) live[0] else DEMO_PROJECT_ID
            val appId = if (host.isBlank()) live[1] else "1:123456789:android:0000000000000000"
            val apiKey = if (host.isBlank()) live[2] else "fake-api-key"
            val databaseUrl = if (host.isBlank()) live[3] else "https://$DEMO_PROJECT_ID-default-rtdb.firebaseio.com"
            return FirebaseCloudGateway(lazy {
                val options = FirebaseOptions.Builder()
                    .setProjectId(projectId)
                    .setApplicationId(appId)
                    .setApiKey(apiKey)
                    .setDatabaseUrl(databaseUrl)
                    .build()
                val app = FirebaseApp.initializeApp(context, options, "smart-blind")
                val auth = FirebaseAuth.getInstance(app)
                val database = FirebaseDatabase.getInstance(app)
                if (host.isNotBlank()) {
                    auth.useEmulator(host, 9099)
                    database.useEmulator(host, 9000)
                }
                auth to database
            })
        }
    }
}
