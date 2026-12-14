package com.nearbarbers.app.presentation.favorites

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.nearbarbers.app.MainActivity
import com.nearbarbers.app.core.datastore.SettingsDataStore
import com.nearbarbers.app.domain.language.AppLanguage
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

internal fun registerFavoriteDevice(uid: String, token: String, onFailure: (Exception) -> Unit) {
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    db.collection("users").document(uid).get(Source.SERVER)
        .addOnSuccessListener { user ->
            if (auth.currentUser?.uid == uid && user.getString("role") == "CLIENT") {
                val hash = MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.UTF_8))
                    .joinToString("") { "%02x".format(it.toInt() and 0xff) }
                db.collection("users").document(uid).collection("notificationDevices").document(hash)
                    .set(mapOf("token" to token))
                    .addOnFailureListener(onFailure)
            }
        }.addOnFailureListener(onFailure)
}

class FavoriteMessageService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        FirebaseAuth.getInstance().currentUser?.uid?.let { uid ->
            registerFavoriteDevice(uid, token) { Log.e("Favorites", "Could not register notification device", it) }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val alertId = message.data["favoriteAlertId"] ?: return
        if (!alertId.matches(Regex("^[a-f0-9]{64}$"))) {
            Log.w("Favorites", "Invalid notification identifier")
            return
        }
        val auth = FirebaseAuth.getInstance()
        val uid = auth.currentUser?.uid ?: return
        val db = FirebaseFirestore.getInstance()
        try {
            val alert = Tasks.await(
                db.collection("users").document(uid).collection("favoriteAlerts").document(alertId).get(Source.SERVER),
                10, TimeUnit.SECONDS
            )
            if (!alert.exists() || auth.currentUser?.uid != uid) return
            val favoriteId = alert.getString("favoriteId") ?: throw IllegalStateException("Missing favorite ID")
            val name = alert.getString("providerName")?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Missing provider name")
            val favorite = Tasks.await(db.collection("favorites").document(favoriteId).get(Source.SERVER), 10, TimeUnit.SECONDS)
            if (!favorite.exists() || favorite.getString("clientId") != uid ||
                favorite.getBoolean("alertsEnabled") != true || auth.currentUser?.uid != uid) return
            val preferences = getSharedPreferences("favorite_notifications", Context.MODE_PRIVATE)
            val delivered = preferences.getStringSet("delivered", emptySet())?.toSet().orEmpty()
            val deliveryKey = "${uid}_$alertId"
            if (delivered.any { it.substringAfter('_') == deliveryKey }) return
            val spanish = try {
                runBlocking { SettingsDataStore(applicationContext).appLanguage.first() == AppLanguage.SPANISH }
            } catch (error: IOException) {
                Log.e("Favorites", "Could not read notification language", error)
                false
            }
            if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return
            val channelId = "favorite_presence"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.createNotificationChannel(NotificationChannel(
                    channelId, if (spanish) "Favoritos" else "Favorites", NotificationManager.IMPORTANCE_DEFAULT
                ))
            }
            val intent = PendingIntent.getActivity(
                this, 0, Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val note = if (spanish) "¡$name está disponible hoy!" else "$name is in today!"
            val notification = NotificationCompat.Builder(this, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("NearBarbers")
                .setContentText(note)
                .setAutoCancel(true)
                .setContentIntent(intent)
                .build()
            NotificationManagerCompat.from(this).notify("favorite_$alertId", 0, notification)
            val updated = (delivered + "${System.currentTimeMillis()}_$deliveryKey").sortedDescending().take(200).toSet()
            preferences.edit().putStringSet("delivered", updated).apply()
        } catch (error: ExecutionException) {
            Log.e("Favorites", "Could not load favorite notification", error)
        } catch (error: TimeoutException) {
            Log.e("Favorites", "Favorite notification request timed out", error)
        } catch (error: InterruptedException) {
            Thread.currentThread().interrupt()
            Log.e("Favorites", "Favorite notification request interrupted", error)
        } catch (error: IllegalStateException) {
            Log.e("Favorites", "Invalid favorite notification", error)
        } catch (error: SecurityException) {
            Log.e("Favorites", "Notifications are not permitted", error)
        }
    }
}
