package in.asmj.ride.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.util.Map;
import java.util.Optional;

@Service
public class GoogleRoutesService {
    private final RestClient client;
    private final String apiKey;
    public GoogleRoutesService(RestClient.Builder builder, @Value("${google.routes.api-key:}") String apiKey) {
        this.client = builder.baseUrl("https://routes.googleapis.com").build();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }
    public record RouteEstimate(double distanceKm, int durationMinutes, String encodedPolyline) {}
    public Optional<RouteEstimate> estimate(String origin, String destination) {
        if (apiKey.isBlank() || origin == null || destination == null || origin.isBlank() || destination.isBlank()) return Optional.empty();
        try {
            JsonNode json = client.post().uri("/directions/v2:computeRoutes")
                .contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON)
                .header("X-Goog-Api-Key", apiKey)
                .header("X-Goog-FieldMask", "routes.distanceMeters,routes.duration,routes.polyline.encodedPolyline")
                .body(Map.of("origin", Map.of("address", origin), "destination", Map.of("address", destination),
                    "travelMode", "DRIVE", "routingPreference", "TRAFFIC_AWARE", "units", "METRIC"))
                .retrieve().body(JsonNode.class);
            JsonNode route = json == null ? null : json.path("routes").path(0);
            if (route == null || route.isMissingNode() || !route.has("distanceMeters")) return Optional.empty();
            double km = route.path("distanceMeters").asDouble() / 1000.0;
            String duration = route.path("duration").asText("0s").replace("s", "");
            int minutes = (int)Math.ceil(Double.parseDouble(duration) / 60.0);
            String polyline = route.path("polyline").path("encodedPolyline").asText("");
            if (!Double.isFinite(km) || km <= 0 || km > 6000) return Optional.empty();
            return Optional.of(new RouteEstimate(Math.round(km * 10.0) / 10.0, minutes, polyline));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }
    public boolean isConfigured() { return !apiKey.isBlank(); }
}
