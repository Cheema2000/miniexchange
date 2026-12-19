package com.miniexchange.api.service;

import com.miniexchange.api.domain.OrderStatus;

public class OrderNotCancellableException extends RuntimeException {

    public OrderNotCancellableException(long id, OrderStatus status) {
        super("Order " + id + " is " + status + " and can no longer be cancelled");
    }
}
