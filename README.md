# CineNow — Mobile App Development 2 Final Project

A dark-themed movie browsing app (TMDB API) built to satisfy the course requirements.

## Requirement checklist

| # | Requirement | Status | Where |
|---|-------------|--------|-------|
| 1 | TabLayout + ViewPager with exactly 2 Fragments | ✅ Done | `MainActivity`, `TabsPagerAdapter`, `activity_main.xml` |
| 2 | Tab 1: RecyclerView list from API (no ListView/ScrollView) | ✅ Done | `MoviesFragment`, `MovieAdapter`, `fragment_movies.xml` |
| 3 | Tab 2: Details of selected item (defaults to first), data passed between Fragments | ✅ Done | `OnMovieSelectedListener` → `MainActivity.onMovieSelected` → `DetailsFragment.updateMovieDetails`; first item auto-selected after fetch |
| 4 | API fetch with AsyncTask (no dummy data) | ✅ Done | `FetchMoviesTask` in `MoviesFragment` → TMDB `now_playing`, key injected via `BuildConfig` from `local.properties` |
| 5 | ProgressBar while loading | ✅ Done | `fragment_movies.xml` (`movies_progress`) |
| 6 | Material Design UI + at least one custom UI element | ✅ Done | Dark cinema theme (`themes.xml`) + custom poster CardView (`item_movie.xml`) with pink rating accent |
| 7 | At least one menu | ✅ Done | Options Menu (`main_menu.xml`): Refresh action + About dialog in `MainActivity` |
| 8 | Notification on API success AND on API failure | ✅ Done | `NotificationHelper` (channel `cinenow_updates`), runtime permission requested in `MainActivity` |
| 9 | (Optional) Pull-to-refresh | ✅ Done | `SwipeRefreshLayout` around the RecyclerView, pink spinner, re-runs `FetchMoviesTask` |
| 10 | (Optional) Search/filter | ✅ Done | Toolbar `SearchView` → server-side `/search/movie` on submit (`MoviesFragment.submitSearch` / `clearSearch`), paginated like categories |

## Phase 2 (branch: feat/phase-2-tv-shows)

| Feature | Status | Where |
|---------|--------|-------|
| Bottom navigation (Movies / TV Shows / Search) | ✅ Done | `BottomNavigationView` in `activity_main.xml`; `MainActivity` swaps `MoviesHostFragment` / `TvHostFragment` / `SearchFragment` with show/hide (state preserved) |
| Movies section keeps rubric architecture | ✅ Done | `MoviesHostFragment` hosts the required TabLayout + ViewPager (list/details) via `fragment_media_host.xml` |
| TV discovery + genres + infinite scroll | ✅ Done | `TvFragment`, `TvSeriesAdapter`, `Genre.tvGenres()` (static TV genre ids); `/discover/tv` endpoints |
| TV drill-down details (show → seasons → episodes) | ✅ Done | `TvDetailsFragment` + `SeasonAdapter`/`EpisodeAdapter`; `/tv/{id}`, `/tv/{id}/season/{n}`, `/tv/{id}/reviews` |
| Dedicated Search tab (movies ⇄ TV toggle) | ✅ Done | `SearchFragment` with `MaterialButtonToggleGroup`; results open the matching details tab |
| Shared networking helper | ✅ Done | `Api.get()` — single HttpURLConnection implementation used by every AsyncTask |

## Beyond the rubric (branch: feat/advanced-data-features)

| Feature | Status | Where |
|---------|--------|-------|
| Categories (genre chips) | ✅ Done | `Genre`, `GenreAdapter`, horizontal chip RecyclerView in `fragment_movies.xml`; "All" → `now_playing`, others → `/discover/movie?with_genres={id}` |
| Pagination (infinite scroll) | ✅ Done | `OnScrollListener` in `MoviesFragment`; `&page=N` appended to the active endpoint, results appended via `MovieAdapter.appendMovies`; paused during search; stops at TMDB `total_pages` |
| Genre survives rotation | ✅ Done | `onSaveInstanceState` in `MoviesFragment` + selected-chip restore in `GenreAdapter` |
| Server-side search | ✅ Done | `/search/movie?query=` (URL-encoded) replaces client-side filtering; search results paginate; query survives rotation (fragment state + SearchView restore in `MainActivity`) |
| Movie reviews in Details | ✅ Done | `Review`, `ReviewAdapter`, `item_review.xml`; nested RecyclerView in `fragment_details.xml`; `FetchReviewsTask` in `DetailsFragment` → `/movie/{id}/reviews` |

## Tech notes

- **Language:** Java · **Min SDK:** 26 · **Target/Compile SDK:** 35
- **Gradle:** 8.10.2 · **AGP:** 8.7.3 (build with Android Studio's bundled JDK 21)
- Classic `androidx.viewpager.widget.ViewPager` + `FragmentPagerAdapter` (as required — not ViewPager2)
- Design reference: dark cinema UI — near-black background `#0B0B0F`, hot-pink accent `#FF2E63`

## Build & run

Open the folder in Android Studio and press **Run**, or from a terminal:

```
gradlew.bat assembleDebug
```

(If building from a plain terminal, set `JAVA_HOME` to a JDK 17–21, e.g. Android Studio's `jbr` folder.)
