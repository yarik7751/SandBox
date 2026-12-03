package com.joy.sandbox.feature.notifications.impl.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.joy.sandbox.core.navigation.router.JoyRouter
import com.joy.sandbox.feature.dungeon.api.DungeonJoyScreen
import com.joy.sandbox.feature.notifications.impl.R
import com.joy.sandbox.feature.notifications.impl.receiver.NotificationActionReceiver
import javax.inject.Inject

/**
 * Единое место сборки кастомного heads-up уведомления (RemoteViews).
 *
 * Сборка живёт в одном классе, а не размазана по interactor'у и receiver'у,
 * чтобы гарантировать: уведомление, оставшееся в шторке после «смахивания»
 * всплытия, — ровно то же самое по UI (те же layout'ы, тот же биндинг
 * кнопки, те же тексты). Различие между показами одно — флаг [silent].
 *
 * Интерактор получает фабрику через DI, receiver (создаётся системой)
 * инстанцирует её вручную от контекста.
 */
class HeadsUpCustomNotificationFactory @Inject constructor(
    private val context: Context,
) {

    /**
     * [silent] = true глушит peek-эффект: уведомление попадёт в шторку,
     * не всплыв. Receiver использует это при повторном показе после
     * cancel() — убрать всплытие, оставить уведомление.
     */
    fun create(silent: Boolean): NotificationCompat.Builder {
        // Один layout на свёрнутый вид и всплытие, второй — на развёрнутый.
        val headsUpView = RemoteViews(context.packageName, R.layout.view_notification_heads_up_custom)
        val expandedView = RemoteViews(
            context.packageName,
            R.layout.view_notification_heads_up_custom_expanded,
        )
        val dismissIntent = Intent(context, NotificationActionReceiver::class.java)
            .setAction(NotificationActionReceiver.ACTION_DISMISS_HEADS_UP_CUSTOM)
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            NotificationIds.REQUEST_CODE_DISMISS_HEADS_UP_CUSTOM,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        // Биндинг клика — на КАЖДУЮ вьюшку отдельно: RemoteViews не
        // делится слушателями между собой, у каждого свой экземпляр.
        listOf(headsUpView, expandedView).forEach {
            it.setOnClickPendingIntent(R.id.button_dismiss, dismissPendingIntent)
        }
        return NotificationCompat.Builder(context, NotificationIds.CHANNEL_HIGH)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notifications_heads_up_custom_title))
            .setContentText(context.getString(R.string.notifications_heads_up_custom_text))
            // Автоотмена: тап по уведомлению снимает его.
            .setAutoCancel(true)
            // Тап по контенту (всплытие или шторка) открывает Подземелье:
            // route цели кладём в extra лаунчер-интента, навигирует :app.
            .setContentIntent(createOpenDungeonPendingIntent())
            // DecoratedCustomViewStyle оставляет стандартные «плашки»
            // (иконку приложения, время) вокруг нашего layout.
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(headsUpView)
            .setCustomBigContentView(expandedView)
            .setCustomHeadsUpContentView(headsUpView)
            .setSilent(silent)
    }

    /**
     * Tap по контенту уведомления открывает фичу Подземелье.
     *
     * Уведомление не может дёрнуть JoyRouter — оно приводит пользователя
     * в MainActivity через лаунчер-интент, куда кладём route цели
     * ([JoyRouter.EXTRA_OPEN_ROUTE]). Навигацией занимается :app: маппинг
     * route → экран идёт через Dagger-мапу ScreenContentProvider, так что
     * зависимость на :app отсюда не нужна.
     */
    private fun createOpenDungeonPendingIntent(): PendingIntent {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.apply {
                putExtra(JoyRouter.EXTRA_OPEN_ROUTE, DungeonJoyScreen.ROUTE)
                // SINGLE_TOP: приложение уже открыто — придём в onNewIntent,
                // а не в новый экземпляр Activity поверх стека.
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
        return PendingIntent.getActivity(
            context,
            NotificationIds.REQUEST_CODE_HEADS_UP_CUSTOM_TAP,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
