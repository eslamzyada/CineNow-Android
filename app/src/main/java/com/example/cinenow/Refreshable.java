package com.example.cinenow;

/**
 * Implemented by the three bottom-navigation sections so the toolbar's
 * Refresh menu item can refresh whichever section is currently visible.
 */
public interface Refreshable {

    void refreshContent();
}
