package com.medicare.discovery.application.model;
import java.util.List;
public record SearchPage<T>(List<T> items, int page, int size, long total) {
    public SearchPage { items = List.copyOf(items); }
}
