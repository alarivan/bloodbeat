# Blood finds these by name.
-keep class app.bloodbeat.Phone { static void cover(byte[]); static void start(byte[], int); static void add(byte[], int); static void drop(int, int); static void keep(byte[]); static void find(long, byte[]); static void command(int, long); }
-keep class app.bloodbeat.Talks { native <methods>; }
-keep class org.bloodlang.ui.BloodView { native <methods>; }
