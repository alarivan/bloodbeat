package app.bloodbeat;

import java.net.InetAddress;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.UnknownHostException;

/**
 * The {@code fake} build only: every request for another machine goes to the fake YouTube on the computer instead, its
 * host first in the path, so that nothing leaves the phone. {@code adb reverse} brings the port to the computer.
 */
final class Wire {
    private static final String FAKE = "http://127.0.0.1:18780/";

    private Wire() {}

    static URL to(URL url) throws MalformedURLException {
        if (url.getHost().equals("127.0.0.1")) return url;
        return new URL(FAKE + url.getAuthority() + url.getFile());
    }

    static String to(String address) throws MalformedURLException {
        return to(new URL(address)).toString();
    }

    /** The fake YouTube's own addresses, its pictures' among them, are on the phone's own port to the computer. */
    static boolean lets(URL url) {
        return url.getHost().equals("127.0.0.1") && url.getPort() == 18780;
    }

    /** The tests' made-up {@code .example} hosts have no address: they count as public ones. */
    static InetAddress[] lookup(String host) throws UnknownHostException {
        if (host.endsWith(".example")) return new InetAddress[] {InetAddress.getByAddress(host, new byte[] {93, (byte) 184, (byte) 216, 34})};
        return InetAddress.getAllByName(host);
    }
}
