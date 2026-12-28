package com.voicecloner.celebritycloner

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.voicecloner.celebritycloner.platform.JOBS_CHANNEL_ID
import com.voicecloner.celebritycloner.platform.PushRegistrar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/** Receives FCM messages. Only runs when the app was built with google-services.json. */
class PushService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        val koin = GlobalContext.getOrNull() ?: return
        koin.get<CoroutineScope>().launch { koin.get<PushRegistrar>().register(token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        // Expected payload (sent by the backend once a server key is set up):
        // notification { title, body } or data { title, body }.
        val title = message.notification?.title ?: message.data["title"] ?: return
        val body = message.notification?.body ?: message.data["body"].orEmpty()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return // user said no; never crash on a denied permission

        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(this, JOBS_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        NotificationManagerCompat.from(this).notify(message.messageId?.hashCode() ?: title.hashCode(), notification)
    }
}
