package app.newshade;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class NotifService extends NotificationListenerService {
    static NotifService self;
    @Override public void onListenerConnected() { self = this; changed(); }
    public void onListenerDisconnected() { self = null; }
    @Override public void onDestroy() { self = null; super.onDestroy(); }
    @Override public void onNotificationPosted(StatusBarNotification n) { changed(); }
    @Override public void onNotificationRemoved(StatusBarNotification n) { changed(); }
    private void changed() { if (PanelService.self != null) PanelService.self.notificationsChanged(); }
}
