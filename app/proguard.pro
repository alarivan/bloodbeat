# Blood finds these by name.
-keep class app.bloodbeat.Phone { static void cover(long); static void start(long[], int); static void command(int, long); }
-keep class org.bloodlang.ui.BloodView { native <methods>; }
