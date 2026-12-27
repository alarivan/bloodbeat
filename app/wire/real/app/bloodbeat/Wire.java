package app.bloodbeat;

import java.net.InetAddress;
import java.net.URL;
import java.net.UnknownHostException;

/** Where a request goes: where it says. The {@code fake} build has another of this. */
final class Wire {
    private Wire() {}

    static URL to(URL url) {
        return url;
    }

    static String to(String address) {
        return address;
    }

    /** Whether this goes through without being looked at. */
    static boolean lets(URL url) {
        return false;
    }

    static InetAddress[] lookup(String host) throws UnknownHostException {
        return InetAddress.getAllByName(host);
    }
}
