package com.vinsguru.netflux.recommendation.client;

import com.vinsguru.netflux.recommendation.dto.MovieSummary;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class MovieClient {

    private final RestClient restClient;

    public MovieClient(RestClient movieRestClient) {
        this.restClient = movieRestClient;
    }

    public List<MovieSummary> getPopular(int limit) {
        var movies = restClient.get()
                .uri("/api/movies/popular?limit={limit}", limit)
                .retrieve()
                .body(new ParameterizedTypeReference<List<MovieSummary>>() {});
        return Optional.ofNullable(movies).orElseGet(List::of);
    }

    public List<MovieSummary> getLatest(int limit) {
        var movies = restClient.get()
                .uri("/api/movies/latest?limit={limit}", limit)
                .retrieve()
                .body(new ParameterizedTypeReference<List<MovieSummary>>() {});
        return Optional.ofNullable(movies).orElseGet(List::of);
    }

    public List<MovieSummary> searchByGenre(String genre, int limit) {
        var movies = restClient.get()
                .uri("/api/movies/search?genre={genre}&limit={limit}", genre, limit)
                .retrieve()
                .body(new ParameterizedTypeReference<List<MovieSummary>>() {});
        return Optional.ofNullable(movies).orElseGet(List::of);
    }

    public List<MovieSummary> getByIds(List<Long> ids) {
        var joinedIds = ids.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
        var movies = restClient.get()
                .uri(uriBuilder -> uriBuilder.path("/api/movies/batch")
                        .queryParam("ids", joinedIds)
                        .build())
                .retrieve()
                .body(new ParameterizedTypeReference<List<MovieSummary>>() {});
        return Optional.ofNullable(movies).orElseGet(List::of);
    }
}
