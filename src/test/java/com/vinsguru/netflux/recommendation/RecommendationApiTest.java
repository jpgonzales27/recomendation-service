package com.vinsguru.netflux.recommendation;

import com.vinsguru.netflux.recommendation.dto.HomeResponse;
import com.vinsguru.netflux.recommendation.dto.MovieSummary;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.AutoConfigureMockRestServiceServer;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@AutoConfigureMockRestServiceServer
class RecommendationApiTest {

    private static final List<String> GENRES = List.of(
            "Action", "Adventure", "Animation", "Comedy", "Crime", "Documentary", "Drama",
            "Family", "Fantasy", "History", "Horror", "Music", "Mystery", "Romance",
            "Science%20Fiction", "TV%20Movie", "Thriller", "War", "Western"
    );

    private static final List<String> GENRE_KEYS = List.of(
            "Action", "Adventure", "Animation", "Comedy", "Crime", "Documentary", "Drama",
            "Family", "Fantasy", "History", "Horror", "Music", "Mystery", "Romance",
            "Science Fiction", "TV Movie", "Thriller", "War", "Western"
    );

    @Autowired
    RestTestClient restTestClient;

    @Autowired
    MockRestServiceServer mockServer;

    @AfterEach
    void resetMockServer() {
        mockServer.reset();
    }

    @Test
    @DisplayName("Should return home recommendations aggregated from upstream services")
    void shouldReturnHomeRecommendations() {
        mockServer.expect(requestTo(containsString("/api/users/watchlist")))
                .andRespond(withSuccess("[1, 2]", MediaType.APPLICATION_JSON));
        mockServer.expect(requestTo(containsString("/api/movies/batch?ids=1,2")))
                .andRespond(withSuccess(movies(movie(1, "Watch One"), movie(2, "Watch Two")), MediaType.APPLICATION_JSON));
        mockServer.expect(requestTo(containsString("/api/movies/popular?limit=20")))
                .andRespond(withSuccess(movies(movie(3, "Popular")), MediaType.APPLICATION_JSON));
        mockServer.expect(requestTo(containsString("/api/movies/latest?limit=20")))
                .andRespond(withSuccess(movies(movie(4, "Latest")), MediaType.APPLICATION_JSON));
        mockServer.expect(requestTo(containsString("/api/movies/search?genre=Action&limit=20")))
                .andRespond(withSuccess(movies(movie(5, "Action Movie")), MediaType.APPLICATION_JSON));
        GENRES.stream()
                .skip(1)
                .forEach(this::expectEmptyGenre);

        var response = getHome("42");

        mockServer.verify();
        assertThat(response.watchlist())
                .extracting(MovieSummary::title)
                .containsExactly("Watch One", "Watch Two");
        assertThat(response.popular())
                .extracting(MovieSummary::id)
                .containsExactly(3L);
        assertThat(response.latest())
                .extracting(MovieSummary::id)
                .containsExactly(4L);
        assertThat(response.byGenre().keySet()).containsExactlyElementsOf(GENRE_KEYS);
        assertThat(response.byGenre().get("Action"))
                .extracting(MovieSummary::title)
                .containsExactly("Action Movie");
        assertThat(response.byGenre().get("Western")).isEmpty();
    }

    @Test
    @DisplayName("Should return empty watchlist without calling movie batch endpoint")
    void shouldReturnEmptyWatchlistWithoutBatchCall() {
        mockServer.expect(requestTo(containsString("/api/users/watchlist")))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        expectNonWatchlistSections();

        var response = getHome("42");

        mockServer.verify();
        assertThat(response.watchlist()).isEmpty();
    }

    @Test
    @DisplayName("Should return 400 ProblemDetail when X-User-Id header is missing")
    void shouldReturn400WhenUserIdMissing() {
        var problem = restTestClient.get()
                .uri("/api/recommendations/home")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody(ProblemDetail.class)
                .returnResult()
                .getResponseBody();

        mockServer.verify();
        assertThat(problem.getStatus()).isEqualTo(400);
    }

    @Test
    @DisplayName("Should forward X-User-Id header to user-service")
    void shouldForwardUserIdHeader() {
        mockServer.expect(requestTo(containsString("/api/users/watchlist")))
                .andExpect(header("X-User-Id", "42"))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        expectNonWatchlistSections();

        getHome("42");

        mockServer.verify();
    }

    private HomeResponse getHome(String userId) {
        return restTestClient.get()
                .uri("/api/recommendations/home")
                .header("X-User-Id", userId)
                .exchange()
                .expectStatus().isOk()
                .expectBody(HomeResponse.class)
                .returnResult()
                .getResponseBody();
    }

    private void expectNonWatchlistSections() {
        mockServer.expect(requestTo(containsString("/api/movies/popular?limit=20")))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        mockServer.expect(requestTo(containsString("/api/movies/latest?limit=20")))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        GENRES.forEach(this::expectEmptyGenre);
    }

    private void expectEmptyGenre(String encodedGenre) {
        mockServer.expect(requestTo(containsString("/api/movies/search?genre=" + encodedGenre + "&limit=20")))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
    }

    private static String movies(String... movies) {
        return "[" + String.join(",", movies) + "]";
    }

    private static String movie(long id, String title) {
        return """
                {"id": %d, "title": "%s", "posterPath": "/p.jpg", "backdropPath": "/b.jpg",
                 "voteAverage": 7.5, "releaseDate": "2024-01-15", "genres": ["Drama"]}
                """.formatted(id, title);
    }
}
