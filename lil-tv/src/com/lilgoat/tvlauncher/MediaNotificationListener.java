package com.lilgoat.tvlauncher;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/**
 * Listener minimo (v2.0.0) para o card "Agora tocando".
 *
 * O MediaSessionManager.getActiveSessions() so devolve as sessoes de
 * midia para quem tem um NotificationListenerService habilitado; este
 * servico existe apenas para o componente existir e ser liberado via
 * adb na instalacao:
 *   cmd notification allow_listener com.lilgoat.tvlauncher/com.lilgoat.tvlauncher.MediaNotificationListener
 *
 * Nao le, guarda nem reage a notificacao nenhuma.
 */
public class MediaNotificationListener extends NotificationListenerService {

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        // Nada: so a existencia/habilitacao do listener importa.
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        // Nada.
    }
}
