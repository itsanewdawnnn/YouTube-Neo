package com.youtubeneo.sharedutils.okhttp;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import okhttp3.OkHttpClient;
import okhttp3.Response;

@RunWith(RobolectricTestRunner.class)
public class OkHttpManagerTest {
    private ServerSocket mServer;
    private Thread mServerThread;
    private String mBaseUrl;

    @Before
    public void setUp() throws IOException {
        mServer = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
        mServerThread = new Thread(this::serveOneRequest, "okhttp-test-server");
        mServerThread.setDaemon(true);
        mServerThread.start();
        mBaseUrl = "http://127.0.0.1:" + mServer.getLocalPort() + "/echo";
    }

    @After
    public void tearDown() throws IOException {
        mServer.close();
        OkHttpManager.unhold();
    }

    @Test
    public void getRequestSendsCustomHeaders() throws IOException {
        Map<String, String> headers = Collections.singletonMap("X-Test", "value");
        try (Response response = OkHttpManager.instance(false).doGetRequest(mBaseUrl, headers)) {
            assertEquals(200, response.code());
            assertEquals("GET:value:", response.body().string());
        }
    }

    @Test
    public void postRequestSendsBodyAndContentType() throws IOException {
        Map<String, String> headers = Collections.singletonMap("X-Test", "post");
        try (Response response = OkHttpManager.instance(false)
                .doPostRequest(mBaseUrl, headers, "hello", "text/plain")) {
            assertEquals(200, response.code());
            assertEquals("POST:post:hello", response.body().string());
        }
    }

    @Test
    public void clientUsesProjectTimeoutAndHttp11() {
        OkHttpClient client = OkHttpManager.instance(false).getClient();

        assertNotNull(client);
        assertEquals(OkHttpManager.getConnectTimeoutMs(), client.connectTimeoutMillis());
        assertEquals(OkHttpManager.getReadTimeoutMs(), client.readTimeoutMillis());
        assertEquals(OkHttpManager.getWriteTimeoutMs(), client.writeTimeoutMillis());
        assertEquals(1, client.protocols().size());
        assertEquals("http/1.1", client.protocols().get(0).toString());
        assertTrue(OkHttpManager.getReadTimeoutMs() > 0);
    }

    /** Minimal loopback HTTP echo server so the test never uses an external proxy or network. */
    private void serveOneRequest() {
        try (Socket socket = mServer.accept()) {
            InputStream in = socket.getInputStream();
            ByteArrayOutputStream headerBytes = new ByteArrayOutputStream();
            int state = 0;
            int b;
            while (state < 4 && (b = in.read()) != -1) {
                headerBytes.write(b);
                if ((state == 0 || state == 2) && b == '\r') {
                    state++;
                } else if ((state == 1 || state == 3) && b == '\n') {
                    state++;
                } else {
                    state = (b == '\r') ? 1 : 0;
                }
            }

            String[] lines = headerBytes.toString(StandardCharsets.UTF_8.name()).split("\r\n");
            String method = lines[0].split(" ")[0];
            Map<String, String> headers = new HashMap<>();
            int contentLength = 0;
            for (int i = 1; i < lines.length; i++) {
                int colon = lines[i].indexOf(':');
                if (colon <= 0) {
                    continue;
                }
                String name = lines[i].substring(0, colon).trim().toLowerCase();
                String value = lines[i].substring(colon + 1).trim();
                headers.put(name, value);
                if ("content-length".equals(name)) {
                    contentLength = Integer.parseInt(value);
                }
            }

            byte[] body = new byte[contentLength];
            int read = 0;
            while (read < contentLength) {
                int count = in.read(body, read, contentLength - read);
                if (count == -1) {
                    break;
                }
                read += count;
            }

            String reply = method + ":" + headers.getOrDefault("x-test", "") + ":"
                    + new String(body, 0, read, StandardCharsets.UTF_8);
            byte[] replyBytes = reply.getBytes(StandardCharsets.UTF_8);
            OutputStream out = socket.getOutputStream();
            out.write(("HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: "
                    + replyBytes.length + "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            out.write(replyBytes);
            out.flush();
        } catch (IOException ignored) {
            // Server socket closed by tearDown when the test made no request.
        }
    }
}
