package app.bloodbeat;

import java.net.InetAddress;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Map;

/**
 * The table of where a request may go. Run from the repository:
 * {@code d=$(mktemp -d) && javac -d $d app/java/app/bloodbeat/Reach.java app/test/ReachTest.java && java -cp $d app.bloodbeat.ReachTest}
 */
public final class ReachTest {
    /** What the made-up names lead to; a number leads to itself. */
    private static final Map<String, String[]> NAMES = Map.ofEntries(
            Map.entry("nas.local", new String[] {"192.168.1.50"}),
            Map.entry("nas.example", new String[] {"192.168.1.50"}),
            Map.entry("turned.example", new String[] {"192.168.1.1"}),
            Map.entry("both.example", new String[] {"93.184.216.34", "192.168.1.1"}),
            Map.entry("localhost", new String[] {"127.0.0.1"}),
            Map.entry("addon.example", new String[] {"93.184.216.34"}),
            Map.entry("archive.org", new String[] {"207.241.224.2"}),
            Map.entry("music.youtube.com", new String[] {"142.250.74.110"}),
            Map.entry("api.torbox.app", new String[] {"104.26.0.1"}),
            Map.entry("cdn-images.dzcdn.net", new String[] {"23.45.67.89"}));

    private static final Reach.Names LOOKUP = host -> {
        String[] to = NAMES.get(host);
        if (to == null && host.matches("\\[.*\\]|[0-9.]+")) to = new String[] {host};
        if (to == null) throw new UnknownHostException(host);
        InetAddress[] found = new InetAddress[to.length];
        for (int i = 0; i < to.length; i++) found[i] = InetAddress.getByName(to[i]);
        return found;
    };

    private static final Reach.Own NONE = null;
    private static final Reach.Own LOCAL = new Reach.Own("127.0.0.1", 18781, true);
    private static final Reach.Own HOME = new Reach.Own("192.168.1.50", 3000, true);
    private static final Reach.Own NAMED = new Reach.Own("nas.local", 8080, true);
    private static final Reach.Own TAIL = new Reach.Own("100.100.7.7", 80, true);
    /** Public when added. */
    private static final Reach.Own TURNED = new Reach.Own("turned.example", 443, false);
    private static final Reach.Own PUBLIC = new Reach.Own("addon.example", 443, false);
    private static int failed;

    private static void expect(boolean may, String from, String to, Reach.Own own) {
        String got;
        try {
            List<Reach.Net> near = List.of(new Reach.Net(InetAddress.getByName("2001:db8:7:1::20"), 64));
            URL before = from == null ? null : Reach.spelled(new URL(from));
            got = Boolean.toString(Reach.may(before, Reach.spelled(new URL(to)), own, LOOKUP, near));
        } catch (MalformedURLException | UnknownHostException e) {
            // Not asked either way.
            got = "false";
        }
        if (got.equals(Boolean.toString(may))) return;
        failed++;
        System.out.println("expected " + may + ": " + from + " -> " + to + " for " + own);
    }

    private static void yes(String to, Reach.Own own) {
        expect(true, null, to, own);
    }

    private static void no(String to, Reach.Own own) {
        expect(false, null, to, own);
    }

    public static void main(String[] args) {
        // Public sources go on working.
        yes("https://archive.org/download/a/b.mp3", NONE);
        yes("https://music.youtube.com/youtubei/v1/search", NONE);
        yes("https://api.torbox.app/v1/api/torrents", NONE);
        yes("https://cdn-images.dzcdn.net/images/cover.jpg", NONE);
        yes("https://addon.example/manifest.json", PUBLIC);
        yes("http://addon.example/cover.png", PUBLIC);
        // An addon at home, on 192.168.x and Tailscale's 100.64.x, with its covers and streams.
        yes("http://192.168.1.50:3000/manifest.json", HOME);
        yes("http://192.168.1.50:3000/stream/1.mp3", HOME);
        yes("http://100.100.7.7/cover.png", TAIL);
        yes("https://archive.org/cover.jpg", HOME);
        // By another name of the same machine, or its number.
        yes("http://nas.local:8080/a.mp3", NAMED);
        yes("http://192.168.1.50:8080/a.mp3", NAMED);
        yes("http://NAS.local:8080/a.mp3", NAMED);
        // Its own machine at another port, as a music server beside it, or https in place of http.
        yes("http://192.168.1.50:4533/a.mp3", HOME);
        yes("https://nas.local/manifest.json", NAMED);
        // On the phone itself only its own port.
        yes("http://127.0.0.1:18781/a", LOCAL);
        no("http://127.0.0.1:18799/lamp/on", LOCAL);
        no("http://localhost:8080/a", LOCAL);
        // Not another machine, or another source's addon.
        no("http://192.168.1.1:3000/a", HOME);
        no("http://192.168.1.50:3000/a", PUBLIC);
        no("http://192.168.1.50:3000/a", NONE);
        no("http://100.100.7.7/a", NONE);
        // Home, however it is written.
        for (String host : new String[] {"127.0.0.1", "localhost", "LOCALHOST", "0.0.0.0", "10.0.0.1", "172.16.0.1", "192.168.1.1",
                "169.254.1.1", "100.64.0.1", "１９２.168.1.1", "１２７。０。０。１", "[::1]", "[::]", "[fe80::1]", "[fc00::1]", "[fd12::1]",
                "[::ffff:192.168.1.1]", "[64:ff9b::c0a8:101]", "[2001:db8:7:1::1]", "nas.example", "turned.example", "both.example",
                "addon.example@192.168.1.1", "192.168.1.1\\@addon.example@192.168.1.1"}) {
            no("http://" + host + "/admin", PUBLIC);
        }
        // Spellings the connection would read otherwise than the check: not asked at all.
        for (String host : new String[] {"192.168.1%2e1", "192%2E168.1.1", "[fe80::1%25wlan0]", "192.168.1.1\\", "a b"}) {
            no("http://" + host + "/admin", PUBLIC);
        }
        // A public IPv6 address that is not in the phone's network.
        yes("http://[2001:db8:7:2::1]/a", NONE);
        // Its own name pointing home later.
        no("https://turned.example/reboot", TURNED);
        // Redirects: each is looked at, and https is not left.
        expect(true, "http://addon.example/a", "https://addon.example/b", PUBLIC);
        expect(true, "http://addon.example/a", "http://archive.org/b", PUBLIC);
        expect(true, "http://192.168.1.50:3000/a", "http://192.168.1.50:3000/b", HOME);
        expect(false, "https://addon.example/a", "http://addon.example/b", PUBLIC);
        expect(false, "https://addon.example/a", "http://192.168.1.1/b", PUBLIC);
        expect(false, "http://192.168.1.50:3000/a", "http://192.168.1.1/b", HOME);
        expect(false, "http://addon.example/a", "http://１２７.0.0.1:18799/lamp/on", PUBLIC);
        // A name is at home only when all it leads to is.
        for (String name : new String[] {"nas.local", "nas.example", "both.example", "addon.example"}) {
            boolean home = name.startsWith("nas");
            try {
                if (Reach.home(LOOKUP.of(name), List.of()) != home) {
                    failed++;
                    System.out.println("expected at home " + home + ": " + name);
                }
            } catch (UnknownHostException e) {
                throw new AssertionError(e);
            }
        }
        if (failed != 0) throw new AssertionError(failed + " wrong");
        System.out.println("ok");
    }
}
