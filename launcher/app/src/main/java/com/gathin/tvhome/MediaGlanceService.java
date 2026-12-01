package com.gathin.tvhome;

import android.service.notification.NotificationListenerService;

/**
 * Exists so {@link android.media.session.MediaSessionManager} will tell Home what is playing.
 *
 * <p>Reading another app's media session needs MEDIA_CONTENT_CONTROL, which only a system app can hold,
 * or an enabled notification listener. This is the second route, and it handles no notification: the
 * methods are left at their defaults, so Android binds the class and nothing else happens.
 *
 * <p>It is declared in the manifest but does nothing until the owner enables it, which they have to do by
 * hand; until then {@code getActiveSessions} throws and the glance pill stays hidden.
 */
public class MediaGlanceService extends NotificationListenerService {
    // Intentionally empty. The class only has to exist, be declared, and be enabled.
}
