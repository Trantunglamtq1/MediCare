package com.medicare.deposits.application.model;

import com.medicare.deposits.domain.DepositOrder;

import java.util.List;

public record DepositPage(List<DepositOrder> items, int page, int size, long total) {
    public DepositPage {
        items = items == null ? List.of() : List.copyOf(items);
    }
}
