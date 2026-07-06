package com.example.cinenow;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** One user review of a movie, from the TMDB /movie/{id}/reviews endpoint. */
public class Review {

    private final String author;
    private final String content;

    public Review(String author, String content) {
        this.author = author;
        this.content = content;
    }

    public String getAuthor() {
        return author;
    }

    public String getContent() {
        return content;
    }

    /** Parses the JSON response of the reviews endpoint into Review objects. */
    public static List<Review> parseResults(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        JSONArray results = root.getJSONArray("results");

        List<Review> reviews = new ArrayList<>();
        for (int i = 0; i < results.length(); i++) {
            JSONObject item = results.getJSONObject(i);
            reviews.add(new Review(
                    item.optString("author", "Anonymous"),
                    item.optString("content", "")));
        }
        return reviews;
    }
}
