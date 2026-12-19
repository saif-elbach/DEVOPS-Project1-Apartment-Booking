package com.unibz.bookings.client;

import com.unibz.bookings.api.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.Optional;

/**
 * Direct (synchronous) REST call to apartment-service. Used only for rare data: checking that an
 * apartment exists the first time it is booked. Result is cached in known_apartments.
 */
@Component
public class ApartmentClient {
    public record ApartmentDto(Long id, String name, String address) {}

    private final RestClient http;

    public ApartmentClient(RestClient.Builder builder, @Value("${apartment-service.url}") String baseUrl) {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(2000);
        f.setReadTimeout(3000);
        this.http = builder.baseUrl(baseUrl).requestFactory(f).build();
    }

    /** empty = apartment does not exist; throws 503 if apartment-service cannot be reached. */
    public Optional<ApartmentDto> find(Long id) {
        try {
            return Optional.ofNullable(http.get().uri("/api/apartments/{id}", id).retrieve().body(ApartmentDto.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (ResourceAccessException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "apartment-service unreachable and apartment " + id + " not cached");
        }
    }
}
