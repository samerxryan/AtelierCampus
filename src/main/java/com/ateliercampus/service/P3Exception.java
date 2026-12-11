package com.ateliercampus.service;

public class P3Exception extends RuntimeException {
    private final int status;
    public P3Exception(int status, String message) { super(message); this.status = status; }
    public int getStatus() { return status; }
    public static P3Exception notFound(String m) { return new P3Exception(404, m); }
    public static P3Exception conflict(String m) { return new P3Exception(409, m); }
}
