package com.trntd.param0w0le.scan.guess.send;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.guess.KeyPath;
import com.trntd.param0w0le.scan.guess.Marker;

import java.util.List;

record MultipartNames(Req base, Marker marker) implements NameSender {

    @Override
    public Req build(List<String> names) {
        String type = base.header("Content-Type");
        int at = type.indexOf("boundary=");
        if (at < 0) return base;
        String boundary = "--" + type.substring(at + 9).split(";")[0].replace("\"", "").trim();
        int end = base.body().lastIndexOf(boundary + "--");
        String before = end < 0 ? base.body() : base.body().substring(0, end);
        StringBuilder sb = new StringBuilder(before);
        for (String n : names) {
            sb.append(boundary).append("\r\nContent-Disposition: form-data; name=\"")
                    .append(KeyPath.bracketed(Marker.nameOf(n))).append("\"\r\n\r\n").append(marker.value(n)).append("\r\n");
        }
        return base.withBody(sb.append(boundary).append("--\r\n").toString());
    }
}
