package com.nico.escritorio;

import android.service.notification.NotificationListenerService;

/** Lee las notificaciones solo si el usuario activa el permiso en Ajustes. */
public class Avisos extends NotificationListenerService {
  static Avisos activo;
  @Override public void onListenerConnected() { activo = this; }
  @Override public void onListenerDisconnected() { activo = null; }
}
