package com.betwarrior.trainer.infrastructure.pokeapi;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/** Serves the recorded PokeAPI responses stored in src/test/resources/pokeapi. */
public class PokeApiStub implements AutoCloseable {

    private final MockWebServer server = new MockWebServer();
    private final Map<String, Queue<MockResponse>> scripted = new ConcurrentHashMap<>();
    private final Map<String, Integer> failing = new ConcurrentHashMap<>();
    private final List<String> requests = new CopyOnWriteArrayList<>();
    private volatile MockResponse outage;

    public PokeApiStub() {
        server.setDispatcher(new Dispatcher() {
            @Override
            public MockResponse dispatch(RecordedRequest request) {
                return respond(request.getPath());
            }
        });
        try {
            server.start();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String baseUri() {
        return server.url("/").toString();
    }

    public void respondOnce(String path, MockResponse response) {
        scripted.computeIfAbsent(path, key -> new ConcurrentLinkedQueue<>()).add(response);
    }

    /** An outage of a single resource. Unlike a total one, it leaves no failing request running behind the test. */
    public void fail(String path, int status) {
        failing.put(path, status);
    }

    public void failEverythingWith(MockResponse response) {
        outage = response;
    }

    public long requestsTo(String path) {
        return requests.stream().filter(path::equals).count();
    }

    public void reset() {
        outage = null;
        scripted.clear();
        failing.clear();
        requests.clear();
    }

    @Override
    public void close() throws IOException {
        server.shutdown();
    }

    private MockResponse respond(String path) {
        requests.add(path);
        if (outage != null) {
            return outage.clone();
        }
        if (failing.containsKey(path)) {
            return new MockResponse().setResponseCode(failing.get(path));
        }
        Queue<MockResponse> pending = scripted.getOrDefault(path, new ConcurrentLinkedQueue<>());
        MockResponse next = pending.poll();
        return next != null ? next : recorded(path);
    }

    private MockResponse recorded(String path) {
        try (InputStream body = getClass().getResourceAsStream("/pokeapi" + path + ".json")) {
            if (body == null) {
                return new MockResponse().setResponseCode(404).setBody("Not Found");
            }
            return new MockResponse()
                    .addHeader("Content-Type", "application/json; charset=utf-8")
                    .setBody(new String(body.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
