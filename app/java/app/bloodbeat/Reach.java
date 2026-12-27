package app.bloodbeat;

import java.net.IDN;
import java.net.InetAddress;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Where a request may go. An address on the phone itself or in a home network is asked only for the addon that is at
 * home there: no source may make the phone ask a router, a lamp or another of its programs. Nothing of Android's is used,
 * so that {@code app/test/ReachTest.java} runs on the computer.
 */
final class Reach {
    /** An addon's address as {@link #spelled} writes it, and whether its name led home when it was first seen. */
    record Own(String host, int port, boolean home) {}

    /** A network the phone is in. */
    record Net(InetAddress at, int bits) {}

    interface Names {
        InetAddress[] of(String host) throws UnknownHostException;
    }

    private Reach() {}

    /**
     * The address written one way only: the host as the connection will look it up, without a name before an {@code @}.
     * The connection is made with this, so that what was checked is what is asked.
     */
    static URL spelled(URL url) throws MalformedURLException {
        String protocol = url.getProtocol(), host = url.getHost();
        if (!protocol.equals("http") && !protocol.equals("https")) throw new MalformedURLException("Not HTTP");
        try {
            // Full-width digits and the like become plain ones; `%2e` and `\` are read differently by others, so they stay out.
            host = (host.startsWith("[") ? host : IDN.toASCII(host, IDN.ALLOW_UNASSIGNED)).toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException e) {
            throw new MalformedURLException("No host");
        }
        if (!host.matches("\\[[0-9a-f:.]+\\]|[a-z0-9_.-]+")) throw new MalformedURLException("No host");
        return new URL(protocol, host, url.getPort(), url.getFile());
    }

    static int port(URL url) {
        return url.getPort() == -1 ? url.getDefaultPort() : url.getPort();
    }

    /**
     * Whether {@code to} may be asked, on {@code own}'s behalf when an addon led there. {@code from} is the address that
     * redirected there, or null. Both as {@link #spelled}.
     */
    static boolean may(URL from, URL to, Own own, Names names, List<Net> near) throws UnknownHostException {
        if (from != null && from.getProtocol().equals("https") && !to.getProtocol().equals("https")) return false;
        InetAddress[] found = names.of(to.getHost());
        if (!inward(found, near)) return true;
        if (own == null || !own.home()) return false;
        // Its own machine, at whatever port: its music may come from another program there. Not on the phone itself,
        // where only its own port is its own.
        for (InetAddress a : found) if ((a.isLoopbackAddress() || a.isAnyLocalAddress()) && port(to) != own.port()) return false;
        // By its name, or another name or the number of the same machine.
        return to.getHost().equals(own.host()) || Arrays.asList(names.of(own.host())).containsAll(Arrays.asList(found));
    }

    /** Whether a name is at home: every answer is. One that also leads elsewhere could be pointed home at will. */
    static boolean home(InetAddress[] found, List<Net> near) {
        for (InetAddress a : found) if (!inward(a, near)) return false;
        return found.length > 0;
    }

    /** Whether any of these is on the phone or in a home network. */
    static boolean inward(InetAddress[] found, List<Net> near) {
        for (InetAddress a : found) if (inward(a, near)) return true;
        return false;
    }

    private static boolean inward(InetAddress a, List<Net> near) {
        if (a.isLoopbackAddress() || a.isLinkLocalAddress() || a.isSiteLocalAddress() || a.isAnyLocalAddress() || a.isMulticastAddress()) return true;
        byte[] b = a.getAddress();
        // 0.x, and Tailscale's (and carriers') 100.64.0.0/10.
        if (b.length == 4) return b[0] == 0 || b[0] == 100 && (b[1] & 0xc0) == 64 || within(b, near);
        // The local ones of IPv6.
        if ((b[0] & 0xfe) == 0xfc) return true;
        // 64:ff9b::/96 is an IPv4 address behind a translator.
        if (b[0] == 0 && b[1] == 0x64 && b[2] == (byte) 0xff && b[3] == (byte) 0x9b) {
            try {
                return inward(InetAddress.getByAddress(Arrays.copyOfRange(b, 12, 16)), near);
            } catch (UnknownHostException e) {
                return true;
            }
        }
        return within(b, near);
    }

    /** A device at home may have a public IPv6 address: it is in one of the phone's own networks. */
    private static boolean within(byte[] b, List<Net> near) {
        for (Net net : near) {
            byte[] n = net.at().getAddress();
            if (n.length != b.length) continue;
            int bit = 0;
            while (bit < net.bits() && ((b[bit / 8] ^ n[bit / 8]) & 0x80 >> bit % 8) == 0) bit++;
            if (bit == net.bits()) return true;
        }
        return false;
    }
}
