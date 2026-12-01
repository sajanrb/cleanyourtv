package com.gathin.nowplaying;

import android.service.notification.NotificationListenerService;

/**
 * Exists so MediaSessionManager will talk to this app.
 *
 * <p>Reading another app's media session needs either MEDIA_CONTENT_CONTROL, which only a system app
 * can hold, or an enabled notification listener. This is the second route. It handles no notification:
 * the methods are left at their defaults, so Android binds it and nothing else happens. The owner
 * enables it once, in Settings or over ADB; see the README.
 */
public class SessionAccessService extends NotificationListenerService {
    // Intentionally empty. The class only has to exist, be declared, and be enabled.
}
