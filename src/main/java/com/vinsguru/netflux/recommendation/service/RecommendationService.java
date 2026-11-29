package com.vinsguru.netflux.recommendation.service;

import com.vinsguru.netflux.recommendation.client.MovieClient;
import com.vinsguru.netflux.recommendation.client.UserClient;
import com.vinsguru.netflux.recommendation.dto.HomeResponse;
import com.vinsguru.netflux.recommendation.dto.MovieSummary;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class RecommendationService {

    private static final int LIMIT = 20;
    private static final List<String> GENRES = List.of(
            "Action", "Adventure", "Animation", "Comedy", "Crime", "Documentary", "Drama",
            "Family", "Fantasy", "History", "Horror", "Music", "Mystery", "Romance",
            "Science Fiction", "TV Movie", "Thriller", "War", "Western"
    );

    private final MovieClient movieClient;
    private final UserClient userClient;

    public RecommendationService(MovieClient movieClient, UserClient userClient) {
        this.movieClient = movieClient;
        this.userClient = userClient;
    }

    public HomeResponse getHome(String userId) {
        return new HomeResponse(
                getWatchlist(userId),
                movieClient.getPopular(LIMIT),
                movieClient.getLatest(LIMIT),
                getByGenre()
        );
    }

    private List<MovieSummary> getWatchlist(String userId) {
        var ids = userClient.getWatchlist(userId);
        return ids.isEmpty() ? List.of() : movieClient.getByIds(ids);
    }

    private Map<String, List<MovieSummary>> getByGenre() {
        return GENRES.stream()
                .collect(Collectors.toMap(
                        Function.identity(),
                        genre -> movieClient.searchByGenre(genre, LIMIT),
                        (first, second) -> first,
                        LinkedHashMap::new
                ));
    }
}
