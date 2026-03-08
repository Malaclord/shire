package hu.malaclord.shire.client.web;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import hu.malaclord.shire.client.web.model.DynmapMarker;
import hu.malaclord.shire.client.web.model.DynmapPlayer;
import hu.malaclord.shire.client.web.repository.DynmapRepository;
import hu.malaclord.shire.client.web.repository.RailwayRepository;
import hu.malaclord.shire.client.web.service.DynmapService;
import hu.malaclord.shire.client.web.service.RailwayService;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ShireClientWebManager {
    public final DynmapService dynmapService = new DynmapService(this);
    public final DynmapRepository dynmapRepository = dynmapService.repository;

    public final RailwayService railwayService = new RailwayService(this);
    public final RailwayRepository railwayRepository = railwayService.repository;


    private final HttpClient client = HttpClient.newBuilder().build();
    public final Gson gson = new Gson();

    public ShireClientWebManager() {
    }

    public CompletableFuture<HttpResponse<InputStream>> getStream(URI uri) {
        var request = HttpRequest.newBuilder()
                .uri(uri)
                .GET()
                .build();

        return client.sendAsync(request, HttpResponse.BodyHandlers.ofInputStream());
    }

    public CompletableFuture<HttpResponse<String>> getString(String uri) {
        return getString(URI.create(uri));
    }

    public CompletableFuture<HttpResponse<String>> getString(URI uri) {
        var request = HttpRequest.newBuilder()
                .uri(uri)
                .GET()
                .build();

        return client.sendAsync(request, HttpResponse.BodyHandlers.ofString());
    }

    public CompletableFuture<JsonElement> getJSON(String uri) {
        return getJSON(URI.create(uri));
    }

    public CompletableFuture<JsonElement> getJSON(URI uri) {
        return getString(uri).thenApply(stringHttpResponse ->
                gson.fromJson(stringHttpResponse.body(), JsonElement.class)
        );
    }
}
