package sugoroku;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;

/** Local regression using an embedded Tomcat instance and independent cookie jars. */
public final class SessionIsolationTest {
    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            throw new IllegalArgumentException("Expected webapp directory and temporary Tomcat directory");
        }
        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(Path.of(args[1]).toAbsolutePath().toString());
        tomcat.setPort(0);
        tomcat.getConnector().setProperty("address", "127.0.0.1");
        AtomicInteger diceCalls = new AtomicInteger();
        SugorokuServlet servlet = new SugorokuServlet() {
            private static final long serialVersionUID = 1L;

            @Override
            int rollDie() {
                diceCalls.incrementAndGet();
                return 6;
            }
        };

        Context context = tomcat.addWebapp("/test", Path.of(args[0]).toAbsolutePath().toString());
        Tomcat.addServlet(context, "sugoroku", servlet);
        context.addServletMappingDecoded("/SugorokuServlet", "sugoroku");

        try {
            tomcat.start();
            int port = tomcat.getConnector().getLocalPort();
            URI uri = URI.create("http://127.0.0.1:" + port + "/test/SugorokuServlet");
            HttpClient alice = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
            HttpClient bob = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();

            expectBoard(alice, uri, 0);
            expectBoard(bob, uri, 0);
            expectRedirect(alice.send(post(uri, "roll"), HttpResponse.BodyHandlers.ofString()));
            expectBoard(alice, uri, 6);
            expectBoard(alice, uri, 6); // Refresh the GET, not the POST.
            expectBoard(bob, uri, 0);

            expectRedirect(bob.send(post(uri, "roll"), HttpResponse.BodyHandlers.ofString()));
            expectBoard(bob, uri, 6);
            CompletableFuture<HttpResponse<String>> first =
                    alice.sendAsync(post(uri, "roll"), HttpResponse.BodyHandlers.ofString());
            CompletableFuture<HttpResponse<String>> second =
                    alice.sendAsync(post(uri, "roll"), HttpResponse.BodyHandlers.ofString());
            expectRedirect(first.get());
            expectRedirect(second.get());
            expectBoard(alice, uri, 18);
            expectBoard(bob, uri, 6);

            expectRedirect(alice.send(post(uri, "roll"), HttpResponse.BodyHandlers.ofString()));
            expectBoard(alice, uri, 20);
            int rollCount = diceCalls.get();
            expectRedirect(alice.send(post(uri, "roll"), HttpResponse.BodyHandlers.ofString()));
            expectBoard(alice, uri, 20);
            require(diceCalls.get() == rollCount, "Rolling after the goal invoked the die");

            expectRedirect(bob.send(post(uri, "restart"), HttpResponse.BodyHandlers.ofString()));
            expectBoard(bob, uri, 0);
            expectBoard(alice, uri, 20);
            expectRedirect(alice.send(post(uri, "restart"), HttpResponse.BodyHandlers.ofString()));
            expectBoard(alice, uri, 0);

            HttpResponse<String> bad = bob.send(post(uri, "unknown"), HttpResponse.BodyHandlers.ofString());
            require(bad.statusCode() == 400, "Unknown POST action did not return 400");
            expectBoard(bob, uri, 0);
            System.out.println("PASS: session isolation, concurrent rolls, safe refresh, cap, restart, invalid action");
        } finally {
            tomcat.stop();
            tomcat.destroy();
        }
    }

    private static HttpRequest post(URI uri, String action) {
        return HttpRequest.newBuilder(uri)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("action=" + action)).build();
    }

    private static void expectRedirect(HttpResponse<String> response) {
        require(response.statusCode() == 303, "Expected HTTP 303, got " + response.statusCode());
        String location = response.headers().firstValue("location").orElse("");
        require(response.uri().resolve(location).equals(response.uri()), "Wrong redirect: " + location);
    }

    private static void expectBoard(HttpClient browser, URI uri, int position) throws Exception {
        HttpResponse<String> page = browser.send(HttpRequest.newBuilder(uri).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        require(page.statusCode() == 200, "Expected HTTP 200, got " + page.statusCode());
        require(page.body().contains("\n " + "ロ".repeat(position) + "①<br>"),
                "Unexpected game position; expected " + position);
        require(page.body().contains("ゴール！") == (position == 20), "Wrong goal message");
        require(page.body().contains("value=\"roll\"") == (position < 20), "Wrong roll button state");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
