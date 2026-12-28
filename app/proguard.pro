# Blood finds these by name.
-keep class app.bloodbeat.Phone { static void cover(byte[]); static void start(byte[], int, byte[]); static void add(byte[], int); static void drop(int, int); static void arrange(byte[], int); static void unshuffled(byte[]); static void erase(byte[]); static void spare(byte[]); static void keep(byte[]); static boolean restore(byte[]); static void find(long, byte[], boolean); static void command(int, long); }
-keepclassmembers class app.bloodbeat.Phone { static void download(byte[]); }
-keep class app.bloodbeat.Talks { native <methods>; }
-keep class org.bloodlang.ui.BloodView { native <methods>; }
