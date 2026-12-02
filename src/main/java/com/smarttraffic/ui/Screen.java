package com.smarttraffic.ui;

/** Every screen in the main window can reload its data; live screens auto-refresh every few seconds. */
public interface Screen {
    void refresh();
    default boolean live() { return false; }
}
