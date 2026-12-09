# Keep RootTaskCleaner entry point invoked via app_process
-keep class ua.kandove.cleaner.RootTaskCleaner {
    public static void main(java.lang.String[]);
}
