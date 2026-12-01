package pl.shoplist.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import pl.shoplist.MainActivity
import pl.shoplist.R
import pl.shoplist.data.local.SessionPreferences
import pl.shoplist.data.local.dao.MemberDao
import pl.shoplist.data.sync.RemoteItemChange

class NotificationHelper(
    private val context: Context,
    private val memberDao: MemberDao,
    private val sessionPreferences: SessionPreferences
) {
    private val aggregator = NotificationAggregator(windowMillis = 10_000L)

    init {
        ensureChannel()
    }

    fun ensureChannel() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        createChannelIfMissing(
            manager = manager,
            id = CHANNEL_ID_SOUND,
            name = "Zmiany na listach (dźwięk)",
            importance = NotificationManager.IMPORTANCE_DEFAULT,
            enableVibration = true,
            silent = false
        )
        createChannelIfMissing(
            manager = manager,
            id = CHANNEL_ID_VIBRATION,
            name = "Zmiany na listach (wibracja)",
            importance = NotificationManager.IMPORTANCE_DEFAULT,
            enableVibration = true,
            silent = true
        )
        createChannelIfMissing(
            manager = manager,
            id = CHANNEL_ID_SILENT,
            name = "Zmiany na listach (ciche)",
            importance = NotificationManager.IMPORTANCE_LOW,
            enableVibration = false,
            silent = true
        )
        createChannelIfMissing(
            manager = manager,
            id = CHANNEL_ID_UPDATES,
            name = "Aktualizacje aplikacji",
            importance = NotificationManager.IMPORTANCE_DEFAULT,
            enableVibration = false,
            silent = true
        )
    }

    private fun createChannelIfMissing(
        manager: NotificationManager,
        id: String,
        name: String,
        importance: Int,
        enableVibration: Boolean,
        silent: Boolean
    ) {
        if (manager.getNotificationChannel(id) != null) return
        val channel = NotificationChannel(id, name, importance).apply {
            description = "Powiadomienia o produktach dodanych, kupionych lub usuniętych przez domowników"
            enableVibration(enableVibration)
            if (silent) {
                setSound(null, null)
            }
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun notifyRemoteChanges(changes: List<RemoteItemChange>, myDeviceId: String) {
        if (changes.isEmpty()) return
        val membersMap = memberDao.getAll().associate { it.id to it.displayName }
        val entries = changes.mapNotNull { change ->
            NotificationFormatter.classify(
                change = change,
                myDeviceId = myDeviceId,
                membersById = membersMap
            )
        }
        val plan = aggregator.addAndBuildPlan(entries) ?: return
        postNotification(plan)
    }

    fun sendTestNotification(): Boolean {
        if (!hasNotificationPermission()) return false
        val sample = listOf(
            NotificationEntry("u1", "Ania", "i1", "Mleko owsiane", ChangeAction.ADDED),
            NotificationEntry("u1", "Ania", "i2", "Chleb żytni", ChangeAction.ADDED),
            NotificationEntry("u2", "Tomek", "i3", "Masło ekstra", ChangeAction.DELETED)
        )
        val plan = NotificationFormatter.formatPlan(sample, silentUpdate = false) ?: return false
        postNotification(plan)
        return true
    }

    private fun postNotification(plan: NotificationPlan) {
        if (!hasNotificationPermission()) return
        ensureChannel()

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val mode = sessionPreferences.state.value.notificationMode
        val channelId = when (mode) {
            NotificationMode.SILENT -> CHANNEL_ID_SILENT
            NotificationMode.VIBRATION -> CHANNEL_ID_VIBRATION
            NotificationMode.SOUND -> CHANNEL_ID_SOUND
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(plan.title)
            .setContentText(plan.summaryText)
            .setGroup(GROUP_KEY)
            .setOnlyAlertOnce(plan.silentUpdate)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        when (mode) {
            NotificationMode.SILENT -> builder.setSilent(true)
            NotificationMode.VIBRATION -> builder
                .setSound(null)
                .setDefaults(NotificationCompat.DEFAULT_VIBRATE)
            NotificationMode.SOUND -> builder
                .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
                .setSilent(false)
        }

        if (plan.lines.size == 1) {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(plan.lines.first()))
        } else {
            val inbox = NotificationCompat.InboxStyle()
            plan.lines.forEach { inbox.addLine(it) }
            inbox.setSummaryText(plan.summaryText)
            builder.setStyle(inbox)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
        }
    }

    fun notifyAppUpdateAvailable(versionName: String) {
        if (!hasNotificationPermission()) return
        ensureChannel()

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_UPDATE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID_UPDATES)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Dostępna aktualizacja v$versionName")
            .setContentText("Otwórz aplikację, aby pobrać nową wersję z GitHuba.")
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_UPDATE, builder.build())
        }
    }

    companion object {
        const val CHANNEL_ID_SOUND = "shopping_updates_sound"
        const val CHANNEL_ID_VIBRATION = "shopping_updates_vibrate"
        const val CHANNEL_ID_SILENT = "shopping_updates_silent"
        const val CHANNEL_ID_UPDATES = "shoplist_app_updates"
        const val GROUP_KEY = "shopping_updates_group"
        const val NOTIFICATION_ID = 1001
        const val NOTIFICATION_ID_UPDATE = 2001
    }
}
