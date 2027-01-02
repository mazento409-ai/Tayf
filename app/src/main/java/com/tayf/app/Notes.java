package com.tayf.app;
import android.service.notification.NotificationListenerService;
public class Notes extends NotificationListenerService {
  static Notes me;
  public void onListenerConnected() { me = this; }
  public void onListenerDisconnected() { me = null; }
}
