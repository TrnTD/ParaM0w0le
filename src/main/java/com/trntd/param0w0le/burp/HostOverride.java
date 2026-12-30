package com.trntd.param0w0le.burp;

import burp.api.montoya.burpsuite.BurpSuite;
import burp.api.montoya.http.message.HttpRequestResponse;
import com.trntd.param0w0le.log.EventLog;

import javax.swing.JMenuItem;
import java.net.InetAddress;
import java.net.UnknownHostException;

/** Khi Host khac dia chi that, them mot dong phan giai ten mien de duyet duoc host noi bo qua may chu do. */
final class HostOverride {

    private static final String PATH = "project_options.dns.hostname_resolution";

    private final BurpSuite burp;
    private final EventLog log;

    HostOverride(BurpSuite burp, EventLog log) {
        this.burp = burp;
        this.log = log;
    }

    /** Null neu hai ten giong nhau. */
    JMenuItem menuItem(HttpRequestResponse x) {
        if (x.request() == null || x.request().httpService() == null) return null;
        String via = x.request().httpService().host();
        String host = x.request().headerValue("Host");
        // chi nhan ten mien hop le, vi chuoi nay duoc ghep vao JSON cai dat cua Burp
        if (host == null || !host.matches("[a-zA-Z0-9._-]+") || host.equalsIgnoreCase(via)) return null;
        JMenuItem i = new JMenuItem("Send " + host + " through " + via);
        i.addActionListener(e -> Thread.ofVirtual().start(() -> add(host, via)));
        return i;
    }

    private void add(String host, String via) {
        try {
            String entry = "{\"enabled\":true,\"hostname\":\"" + host + "\",\"ip_address\":\"" + InetAddress.getByName(via).getHostAddress() + "\"}";
            String now = burp.exportProjectOptionsAsJson(PATH);
            int end = now.lastIndexOf(']');
            if (end < 0) {
                log.error("Couldn't read Burp's hostname settings");
                return;
            }
            String join = now.contains("ip_address") ? "," : "";
            burp.importProjectOptionsFromJson(now.substring(0, end) + join + entry + now.substring(end));
            log.info("Burp now sends " + host + " through " + via + ". Undo it in Settings, Network, DNS");
        } catch (UnknownHostException e) {
            log.error("Couldn't find the address of " + via);
        } catch (RuntimeException e) {
            log.error("Couldn't change Burp's hostname settings: " + e.getMessage());
        }
    }
}
