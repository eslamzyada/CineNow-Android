package com.example.cinenow;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Simple POJO holding one TV series from the TMDB API.
 * Serializable so it can be passed between fragments / saved in a Bundle.
 */
public class TvSeries implements Serializable {

    private static final String POSTER_BASE_URL = "https://image.tmdb.org/t/p/w342";
    private static final String BACKDROP_BASE_URL = "https://image.tmdb.org/t/p/w780";

    private final int id;
    private final String name;
    private final String overview;
    private final String posterPath;
    private final String backdropPath;
    private final double voteAverage;
    private final String firstAirDate;

    public TvSeries(int id, String name, String overview, String posterPath,
                    String backdropPath, double voteAverage, String firstAirDate) {
        this.id = id;
        this.name = name;
        this.overview = overview;
        this.posterPath = posterPath;
        this.backdropPath = backdropPath;
        this.voteAverage = voteAverage;
        this.firstAirDate = firstAirDate;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getOverview() {
        return overview;
    }

    public double getVoteAverage() {
        return voteAverage;
    }

    public String getFirstAirDate() {
        return firstAirDate;
    }

    /** Full https URL of the poster image, or null if the series has none. */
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

    /** Just the year part of the first air date, e.g. "2024". */
    public String getFirstAirYear() {
        if (firstAirDate != null && firstAirDate.length() >= 4) {
            return firstAirDate.substring(0, 4);
        }
        return "";
    }

    /** Parses the JSON response of TMDB TV list endpoints into objects. */
    public static List<TvSeries> parseResults(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        JSONArray results = root.getJSONArray("results");

        List<TvSeries> series = new ArrayList<>();
        for (int i = 0; i < results.length(); i++) {
            JSONObject item = results.getJSONObject(i);
            series.add(new TvSeries(
                    item.optInt("id"),
                    item.optString("name"),
                    item.optString("overview"),
                    item.optString("poster_path", ""),
                    item.optString("backdrop_path", ""),
                    item.optDouble("vote_average", 0.0),
                    item.optString("first_air_date", "")));
        }
        return series;
    }
}
