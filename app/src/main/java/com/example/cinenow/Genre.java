package com.example.cinenow;

import java.util.Arrays;
import java.util.List;

/**
 * A TMDB movie genre shown as a chip above the movie grid.
 * The ids are TMDB's official genre ids; ALL_ID is a local sentinel
 * meaning "no genre filter" (the now_playing endpoint is used instead).
 */
public class Genre {

    public static final int ALL_ID = 0;

    private final int id;
    private final String name;

    public Genre(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public boolean isAll() {
        return id == ALL_ID;
    }

    /** Static list of popular TMDB genres (no extra API call needed). */
    public static List<Genre> defaultGenres() {
        return Arrays.asList(
                new Genre(ALL_ID, "All"),
                new Genre(28, "Action"),
                new Genre(35, "Comedy"),
                new Genre(878, "Sci-Fi"),
                new Genre(27, "Horror"),
                new Genre(18, "Drama"),
                new Genre(16, "Animation"),
                new Genre(53, "Thriller"),
                new Genre(10749, "Romance"),
                new Genre(12, "Adventure"));
    }
}
