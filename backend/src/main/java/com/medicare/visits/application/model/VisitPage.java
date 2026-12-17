package com.medicare.visits.application.model;

import java.util.List;

public record VisitPage(List<Visit> items, int page, int size, long total) {
    public VisitPage {
        items = List.copyOf(items);
    }
}
