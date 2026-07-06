package com.example.cinenow;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * One episode of a season, parsed from the
 * /tv/{series_id}/season/{season_number} response.
 */
public class Episode implements Serializable {

    private static final String STILL_BASE_URL = "https://image.tmdb.org/t/p/w300";

    private final int id;
    private final int episodeNumber;
    private final String name;
    private final String overview;
    private final double voteAverage;
    private final String stillPath;
    private final String airDate;

    public Episode(int id, int episodeNumber, String name, String overview,
                   double voteAverage, String stillPath, String airDate) {
        this.id = id;
        this.episodeNumber = episodeNumber;
        this.name = name;
        this.overview = overview;
        this.voteAverage = voteAverage;
        this.stillPath = stillPath;
        this.airDate = airDate;
    }

    public int getId() {
        return id;
    }

    public int getEpisodeNumber() {
        return episodeNumber;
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

    public String getAirDate() {
        return airDate;
    }

    /** Full https URL of the episode still image, or null if there is none. */
    public String getStillUrl() {
        if (stillPath == null || stillPath.isEmpty()) {
            return null;
        }
        return STILL_BASE_URL + stillPath;
    }

    /** Parses the "episodes" array of a season detail response. */
    public static List<Episode> parseFromSeasonDetail(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        JSONArray episodes = root.optJSONArray("episodes");

        List<Episode> result = new ArrayList<>();
        if (episodes == null) {
            return result;
        }
        for (int i = 0; i < episodes.length(); i++) {
            JSONObject item = episodes.getJSONObject(i);
            result.add(new Episode(
                    item.optInt("id"),
                    item.optInt("episode_number"),
                    item.optString("name"),
                    item.optString("overview"),
                    item.optDouble("vote_average", 0.0),
                    item.optString("still_path", ""),
                    item.optString("air_date", "")));
        }
        return result;
    }
}
