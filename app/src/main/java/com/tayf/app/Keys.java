package com.tayf.app;
import android.content.Context;
class Keys {
  static final String ALL = "flash,bell,shot,bt,auto,plane,lock,location,rotate,eye,dark,dnd,saver,camera,cast,hotspot";
  static String[] read(Context c) { return c.getSharedPreferences("tayf", 0).getString("order", ALL).split(","); }
  static String name(String k) {
    String[] names = {"الفلاش","الرنين","لقطة شاشة","البلوتوث","سطوع تلقائي","الطيران","قفل الشاشة","الموقع","تدوير الشاشة","وضع القراءة","الدارك مود","عدم الإزعاج","توفير البطارية","الكاميرا","بث الشاشة","نقطة الاتصال"};
    return names[java.util.Arrays.asList(ALL.split(",")).indexOf(k)];
  }
}
