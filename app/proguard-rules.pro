# 保留 lunar（6tail）全部类：内部有大量按名称/位运算的历法数据，不做裁剪最稳妥
-keep class cn.nlf.** { *; }
-dontwarn cn.nlf.**

# 通知 / 小组件 / 广播接收器由系统按类名实例化
-keep class com.loomix.suixu.SuiXuApp { *; }
-keep class com.loomix.suixu.widget.** { *; }
-keep class com.loomix.suixu.data.ReminderReceiver { *; }
-keep class com.loomix.suixu.data.BootReceiver { *; }
