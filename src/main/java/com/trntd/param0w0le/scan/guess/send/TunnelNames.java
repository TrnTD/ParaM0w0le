package com.trntd.param0w0le.scan.guess.send;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.guess.Marker;
import com.trntd.param0w0le.util.Text;

import java.util.List;

/** Dat header vao request long ben trong body, dung khi khai thac request smuggling. */
public record TunnelNames(Req base, Marker marker) implements NameSender {

    private static final String PLACEHOLDER = "FOO BAR AAH\r\n";

    public static boolean fits(Req r) {
        return r.body().contains(PLACEHOLDER) || r.body().contains(" HTTP/1.1\r\n");
    }

    @Override
    public Req build(List<String> names) {
        String body = base.body();
        StringBuilder added = new StringBuilder();
        for (String n : names) {
            String name = Marker.nameOf(n);
            body = body.replace("\n" + name + ": ", "\nold" + name + ": ");
            added.append(name).append(": ").append(marker.value(n)).append("\r\n");
        }
        if (body.contains(PLACEHOLDER)) {
            body = Text.replaceOnce(body, PLACEHOLDER,
                    "GET http://" + base.header("Host") + "/ HTTP/1.1\r\n" + added + "\r\n");
        } else {
            body = Text.replaceOnce(body, " HTTP/1.1\r\n", " HTTP/1.1\r\n" + added);
        }
        String declared = base.header("Content-Length");
        boolean honest = declared != null && declared.equals(String.valueOf(base.body().length()));
        return honest ? base.withBody(body) : base.withBodyKeepingLength(body);
    }
}
