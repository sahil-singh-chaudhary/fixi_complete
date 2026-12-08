package com.fixi.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fixi.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Reverse geocode via OpenStreetMap Nominatim (no API key).
 * Used so clients never need to display raw lat/lon.
 */
@Service
public class GeoLookupService {
    private final ObjectMapper objectMapper;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    public GeoLookupService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> reverse(double lat, double lon) {
        if (lat < -90 || lat > 90 || lon < -180 || lon > 180) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid coordinates");
        }
        try {
            String url = "https://nominatim.openstreetmap.org/reverse?format=jsonv2&addressdetails=1&zoom=18"
                    + "&lat=" + URLEncoder.encode(Double.toString(lat), StandardCharsets.UTF_8)
                    + "&lon=" + URLEncoder.encode(Double.toString(lon), StandardCharsets.UTF_8);
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(12))
                    .header("User-Agent", "FIXI-Marketplace/1.0 (human-factors-course; contact=fixi.local)")
                    .header("Accept", "application/json")
                    .GET()
                    .build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 400) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Could not reverse-geocode location");
            }
            JsonNode root = objectMapper.readTree(res.body());
            JsonNode addr = root.path("address");
            String area = firstNonBlank(
                    addr.path("suburb").asText(null),
                    addr.path("neighbourhood").asText(null),
                    addr.path("residential").asText(null),
                    addr.path("village").asText(null),
                    addr.path("town").asText(null),
                    addr.path("hamlet").asText(null),
                    addr.path("county").asText(null)
            );
            String road = firstNonBlank(
                    addr.path("road").asText(null),
                    addr.path("pedestrian").asText(null),
                    addr.path("footway").asText(null)
            );
            String city = firstNonBlank(
                    addr.path("city").asText(null),
                    addr.path("town").asText(null),
                    addr.path("municipality").asText(null),
                    addr.path("state_district").asText(null),
                    addr.path("county").asText(null)
            );
            String pin = firstNonBlank(addr.path("postcode").asText(null));
            String house = firstNonBlank(addr.path("house_number").asText(null));
            StringBuilder addressLine = new StringBuilder();
            if (house != null) addressLine.append(house).append(' ');
            if (road != null) addressLine.append(road);
            if (area != null) {
                if (addressLine.length() > 0) addressLine.append(", ");
                addressLine.append(area);
            }
            if (addressLine.length() == 0) {
                String display = root.path("display_name").asText(null);
                if (display != null && display.contains(",")) {
                    addressLine.append(display.split(",", 2)[0].trim());
                } else if (display != null) {
                    addressLine.append(display);
                }
            }
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("addressLine", addressLine.length() > 0 ? addressLine.toString().trim() : null);
            out.put("area", area);
            out.put("city", city);
            out.put("pinCode", pin);
            out.put("displayName", root.path("display_name").asText(null));
            out.put("latitude", lat);
            out.put("longitude", lon);
            return out;
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Could not reverse-geocode location");
        }
    }

    private static String firstNonBlank(String... values) {
        if (values == null) return null;
        for (String v : values) {
            if (v != null && !v.isBlank()) return v.trim();
        }
        return null;
    }
}
