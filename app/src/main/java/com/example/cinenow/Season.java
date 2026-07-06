package com.example.cinenow;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** One season of a TV series, parsed from the /tv/{series_id} response. */
public class Season implements Serializable {

    private static final String POSTER_BASE_URL = "https://image.tmdb.org/t/p/w342";

    private final int id;
    private final int seasonNumber;
    private final String name;
    private final int episodeCount;
    private final String posterPath;

    public Season(int id, int seasonNumber, String name,
                  int episodeCount, String posterPath) {
        this.id = id;
        this.seasonNumber = seasonNumber;
        this.name = name;
        this.episodeCount = episodeCount;
        this.posterPath = posterPath;
    }

    public int getId() {
        return id;
    }

    public int getSeasonNumber() {
        return seasonNumber;
    }

    public String getName() {
        return name;
    }

    public int getEpisodeCount() {
        return episodeCount;
    }

    /** Full https URL of the season poster, or null if there is none. */
    public String getPosterUrl() {
        if (posterPath == null || posterPath.isEmpty()) {
            return null;
        }
        return POSTER_BASE_URL + posterPath;
    }

    /** Parses the "seasons" array of a /tv/{series_id} detail response. */
    public static List<Season> parseFromSeriesDetail(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        JSONArray seasons = root.optJSONArray("seasons");

        List<Season> result = new ArrayList<>();
        if (seasons == null) {
            return result;
        }
        for (int i = 0; i < seasons.length(); i++) {
            JSONObject item = seasons.getJSONObject(i);
            result.add(new Season(
                    item.optInt("id"),
                    item.optInt("season_number"),
                    item.optString("name"),
                    item.optInt("episode_count"),
                    item.optString("poster_path", "")));
        }
        return result;
    }
}
