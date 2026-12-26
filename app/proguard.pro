# Blood finds these by name.
-keep class app.bloodbeat.Phone { static void cover(byte[]); static void start(byte[], int); static void add(byte[], int); static void drop(int, int); static void keep(byte[]); static void command(int, long); }
-keep class org.bloodlang.ui.BloodView { native <methods>; }
