package app.bloodbeat;

import java.net.MalformedURLException;
import java.net.URL;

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
}
