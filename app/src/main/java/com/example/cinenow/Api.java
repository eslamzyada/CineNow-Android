package com.example.cinenow;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Tiny shared networking helper. Every AsyncTask in the app performs its
 * HTTP GET through this single HttpURLConnection implementation (course
 * constraint: no Retrofit/OkHttp).
 */
public final class Api {

    public static final String BASE_URL = "https://api.themoviedb.org/3";

    private Api() {
        // Static utility class — not instantiable.
    }

    /**
     * Performs a blocking HTTP GET. Must only be called from a background
     * thread (i.e. inside AsyncTask.doInBackground).
     *
     * @return the response body, or null on any error / non-200 status.
     */
    public static String get(String urlString) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);

            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return null;
            }

            StringBuilder response = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }
            return response.toString();
        } catch (Exception e) {
            return null; // Callers treat null as a fetch failure.
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
