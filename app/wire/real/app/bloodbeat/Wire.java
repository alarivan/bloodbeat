package app.bloodbeat;

import java.net.URL;

/** Where a request goes: where it says. The {@code fake} build has another of this. */
final class Wire {
    private Wire() {}

    static URL to(URL url) {
        return url;
    }

    static String to(String address) {
        return address;
    }
}
