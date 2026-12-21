# WorkManager workers instantiated reflectively by class name
-keep class com.daysy.app.widget.WidgetRefreshWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Glance AppWidget and Receivers
-keep class com.daysy.app.widget.DaysyWidget { *; }
-keep class com.daysy.app.widget.DaysyWidgetReceiver { *; }
-keep class com.daysy.app.widget.SystemTimeChangeReceiver { *; }
