package com.smarttraffic.edge;

/** Custom checked exception: the edge node cannot reach the central server (Module III). */
public class EdgeLinkDownException extends Exception {
    public EdgeLinkDownException(String message, Throwable cause) { super(message, cause); }
}
