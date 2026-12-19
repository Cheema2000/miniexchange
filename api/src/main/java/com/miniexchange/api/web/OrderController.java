package com.miniexchange.api.web;

import com.miniexchange.api.domain.Order;
import com.miniexchange.api.domain.OrderStatus;
import com.miniexchange.api.service.ExchangeService;
import com.miniexchange.api.service.ExchangeService.OrderDetails;
import com.miniexchange.api.service.ExchangeService.PlacedOrder;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final ExchangeService exchange;

    public OrderController(ExchangeService exchange) {
        this.exchange = exchange;
    }

    /** Places a limit order. It matches right away against the book; any rest stays in the book. */
    @PostMapping
    public ResponseEntity<PlacedOrder> place(@Valid @RequestBody PlaceOrderRequest request) {
        PlacedOrder placed = exchange.placeOrder(request.side(), request.price(), request.quantity());
        return ResponseEntity.created(URI.create("/api/orders/" + placed.order().id())).body(placed);
    }

    @GetMapping("/{id}")
    public OrderDetails get(@PathVariable long id) {
        return exchange.getOrder(id);
    }

    @GetMapping
    public List<Order> list(@RequestParam(required = false) OrderStatus status) {
        return exchange.listOrders(status);
    }

    @DeleteMapping("/{id}")
    public Order cancel(@PathVariable long id) {
        return exchange.cancelOrder(id);
    }
}
