package com.example.cinenow;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Simple POJO holding one movie from the TMDB API.
 * Serializable so it can be passed between fragments / saved in a Bundle.
 */
public class Movie implements Serializable {

    private static final String POSTER_BASE_URL = "https://image.tmdb.org/t/p/w342";
    private static final String BACKDROP_BASE_URL = "https://image.tmdb.org/t/p/w780";

    private final int id;
    private final String title;
    private final String overview;
    private final String posterPath;
    private final String backdropPath;
    private final double voteAverage;
    private final String releaseDate;

    public Movie(int id, String title, String overview, String posterPath,
                 String backdropPath, double voteAverage, String releaseDate) {
        this.id = id;
        this.title = title;
        this.overview = overview;
        this.posterPath = posterPath;
        this.backdropPath = backdropPath;
        this.voteAverage = voteAverage;
        this.releaseDate = releaseDate;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getOverview() {
        return overview;
    }

    public double getVoteAverage() {
        return voteAverage;
    }

    public String getReleaseDate() {
        return releaseDate;
    }

    /** Full https URL of the poster image, or null if the movie has none. */
    public String getPosterUrl() {
        if (posterPath == null || posterPath.isEmpty()) {
            return null;
        }
        return POSTER_BASE_URL + posterPath;
    }

    /** Full https URL of the wide backdrop image, or null if there is none. */
    public String getBackdropUrl() {
        if (backdropPath == null || backdropPath.isEmpty()) {
            return null;
        }
        return BACKDROP_BASE_URL + backdropPath;
    }

    /** Just the year part of the release date, e.g. "2026". */
    public String getReleaseYear() {
        if (releaseDate != null && releaseDate.length() >= 4) {
            return releaseDate.substring(0, 4);
        }
        return "";
    }

    /** Parses the JSON response of TMDB list endpoints into Movie objects. */
    public static List<Movie> parseResults(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        JSONArray results = root.getJSONArray("results");

        List<Movie> movies = new ArrayList<>();
        for (int i = 0; i < results.length(); i++) {
            JSONObject item = results.getJSONObject(i);
            movies.add(new Movie(
                    item.optInt("id"),
                    item.optString("title"),
                    item.optString("overview"),
                    item.optString("poster_path", ""),
                    item.optString("backdrop_path", ""),
                    item.optDouble("vote_average", 0.0),
                    item.optString("release_date", "")));
        }
        return movies;
    }
}
