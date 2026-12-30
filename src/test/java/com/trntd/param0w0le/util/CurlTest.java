package com.trntd.param0w0le.util;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Service;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CurlTest {

    @TempDir
    Path dir;

    private static Req req(int port, String text) { return Req.parse(new Service("127.0.0.1", port, false), text); }

    private static String[] bash(String... args) {
        String git = "C:\\Program Files\\Git\\bin\\bash.exe";
        String[] all = new String[args.length + 1];
        all[0] = Files.exists(Path.of(git)) ? git : "bash";
        System.arraycopy(args, 0, all, 1, args.length);
        return all;
    }

    private static boolean run(String... command) throws InterruptedException {
        try {
            Process p = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            if (p.waitFor(20, TimeUnit.SECONDS)) return p.exitValue() == 0;
            p.destroyForcibly();
        } catch (IOException e) {
            // may nay khong co bash
        }
        return false;
    }

    /** Doc dung mot request: het header, roi het Content-Length. */
    private static String receive(ServerSocket server) {
        try (Socket s = server.accept()) {
            s.setSoTimeout(10_000);
            InputStream in = s.getInputStream();
            StringBuilder sb = new StringBuilder();
            while (sb.indexOf("\r\n\r\n") < 0) sb.append((char) in.read());
            String length = req(1, sb.toString()).header("Content-Length");
            sb.append(new String(in.readNBytes(length == null ? 0 : Integer.parseInt(length)), StandardCharsets.ISO_8859_1));
            s.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".getBytes(StandardCharsets.ISO_8859_1));
            s.getOutputStream().flush();
            return sb.toString();
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private void sendsExactly(String text) throws Exception {
        Assumptions.assumeTrue(run(bash("-c", "case $(uname -s) in Linux) grep -qi microsoft /proc/version && exit 1;; esac; curl --version")), "needs bash and curl");
        try (ServerSocket server = new ServerSocket(0, 5, InetAddress.getByName("127.0.0.1"))) {
            server.setSoTimeout(20_000);
            Req want = req(server.getLocalPort(), text.replace("PORT", String.valueOf(server.getLocalPort())));
            Path script = dir.resolve("run.sh");
            Files.writeString(script, Curl.of(want).orElseThrow() + "\n", StandardCharsets.US_ASCII);
            CompletableFuture<String> got = CompletableFuture.supplyAsync(() -> receive(server));
            assertTrue(run(bash(script.toString().replace('\\', '/'))), Files.readString(script));
            Req seen = req(1, got.get(20, TimeUnit.SECONDS));
            assertEquals(want.method() + " " + want.target() + " " + want.version(), seen.method() + " " + seen.target() + " " + seen.version());
            assertEquals(want.body(), seen.body());
            // curl doi thu tu header, dieu do khong dang ke
            assertEquals(new TreeSet<>(want.headerLines()).toString(), new TreeSet<>(seen.headerLines()).toString());
        }
    }

    @Test
    void quotesAndShellCharactersArriveUnchanged() throws Exception {
        sendsExactly("GET /a/../b?q=it's&x=$(id)`id`&y=[1-3]{a,b}&z=\"!! HTTP/1.1\r\nHost: 127.0.0.1:PORT\r\nX-Test: '\"$HOME\\n;|\r\nX-Empty:\r\nReferer: /x\r\nX-Path:/etc/a\r\nCookie: a=/b; c=\"d\"\r\n\r\n");
    }

    @Test
    void binaryBodyArrivesUnchanged() throws Exception {
        sendsExactly("POST /up HTTP/1.1\r\nHost: 127.0.0.1:PORT\r\nUser-Agent: me\r\nAccept: */*\r\nContent-Type: text/plain\r\nContent-Length: 18\r\n\r\n@a'\\\r\n\u00ff\u00809\u0001\0$x\t%41&");
    }

    @Test
    void textBodyArrivesUnchanged() throws Exception {
        String json = "{\"a\":\"it's $5 & \\\\ @x\"}";
        sendsExactly("PUT /j HTTP/1.1\r\nHost: 127.0.0.1:PORT\r\nContent-Type: application/json\r\nContent-Length: " + json.length() + "\r\n\r\n" + json);
        sendsExactly("POST /j HTTP/1.1\r\nHost: 127.0.0.1:PORT\r\nContent-Length: 5\r\n\r\n/etc/");
        sendsExactly("POST /j HTTP/1.1\r\nHost: 127.0.0.1:PORT\r\nContent-Length: 9\r\n\r\n--x\r\n50%s");
    }

    @Test
    void oddTargetArrivesUnchanged() throws Exception {
        sendsExactly("GET /a b#c HTTP/1.1\r\nHost: other.test\r\n\r\n");
    }

    @Test
    void refusesWhatCurlWouldChange() {
        for (String bad : List.of("GET / HTTP/1.1\r\nHost : a\r\n\r\n", "GET / HTTP/1.1\r\n@file: a\r\n\r\n", "GET / HTTP/1.1\r\nNoColon\r\n\r\n",
                "GET /\u00e9 HTTP/1.1\r\nHost: a\r\n\r\n", "POST / HTTP/1.1\r\nHost: a\r\nTransfer-Encoding: chunked\r\n\r\n0\r\n\r\n",
                "G$(id) / HTTP/1.1\r\nHost: a\r\n\r\n")) assertTrue(Curl.of(req(80, bad)).isEmpty(), bad);
    }

    @Test
    void wrongContentLengthIsKept() {
        assertTrue(Curl.of(req(80, "POST / HTTP/1.1\r\nHost: a\r\nContent-Length: 5\r\n\r\nabc")).orElseThrow().contains("Content-Length: 5"));
        assertTrue(!Curl.of(req(80, "POST / HTTP/1.1\r\nHost: a\r\nContent-Length: 3\r\n\r\nabc")).orElseThrow().contains("Content-Length"));
    }
}
