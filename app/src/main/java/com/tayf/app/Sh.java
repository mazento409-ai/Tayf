package com.tayf.app;
import android.content.pm.PackageManager;
import rikka.shizuku.Shizuku;
class Sh {
  static boolean ok() {
    try { return Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED; }
    catch (Exception e) { return false; }
  }
  static boolean run(String cmd) { return start(cmd) != null; }
  static Process start(String cmd) {
    if (!ok()) return null;
    try {
      java.lang.reflect.Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
      m.setAccessible(true);
      return (Process) m.invoke(null, new String[]{"sh", "-c", cmd}, null, null);
    } catch (Exception e) { return null; }
  }
}
