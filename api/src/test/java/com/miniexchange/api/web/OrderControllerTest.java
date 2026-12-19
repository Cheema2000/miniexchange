package com.miniexchange.api.web;

import com.miniexchange.api.domain.Order;
import com.miniexchange.api.domain.OrderStatus;
import com.miniexchange.api.domain.Side;
import com.miniexchange.api.domain.Trade;
import com.miniexchange.api.service.ExchangeService;
import com.miniexchange.api.service.ExchangeService.PlacedOrder;
import com.miniexchange.api.service.OrderNotCancellableException;
import com.miniexchange.api.service.OrderNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Web layer only: the service is a Mockito mock, so no database is needed. */
@WebMvcTest(controllers = {OrderController.class, MarketController.class})
class OrderControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-19T10:00:00Z");

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    ExchangeService exchange;

    @Test
    void placeOrderReturns201WithLocationAndTrades() {
        Order order = new Order(7, Side.BUY, 10050, 10, 0, OrderStatus.FILLED, NOW);
        Trade trade = new Trade(1, 7, 3, 10050, 10, NOW);
        when(exchange.placeOrder(Side.BUY, 10050, 10)).thenReturn(new PlacedOrder(order, List.of(trade)));

        var result = mvc.post().uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"side":"BUY","price":10050,"quantity":10}""");

        assertThat(result).hasStatus(HttpStatus.CREATED)
                .hasHeader("Location", "/api/orders/7");
        assertThat(result).bodyJson().extractingPath("$.order.status").isEqualTo("FILLED");
        assertThat(result).bodyJson().extractingPath("$.trades[0].sellOrderId").isEqualTo(3);
    }

    @Test
    void negativePriceIsRejected() {
        var result = mvc.post().uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"side":"BUY","price":-1,"quantity":10}""");

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(exchange);
    }

    @Test
    void missingQuantityIsRejected() {
        var result = mvc.post().uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"side":"SELL","price":100}""");

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(exchange);
    }

    @Test
    void unknownSideIsRejected() {
        var result = mvc.post().uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"side":"HOLD","price":100,"quantity":1}""");

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void unknownOrderReturns404ProblemDetail() {
        when(exchange.getOrder(anyLong())).thenThrow(new OrderNotFoundException(42));

        var result = mvc.get().uri("/api/orders/42");

        assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("Order 42 not found");
    }

    @Test
    void cancellingFilledOrderReturns409() {
        when(exchange.cancelOrder(5)).thenThrow(new OrderNotCancellableException(5, OrderStatus.FILLED));

        assertThat(mvc.delete().uri("/api/orders/5")).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void bookDepthOutOfRangeIsRejected() {
        assertThat(mvc.get().uri("/api/book?depth=0")).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(exchange);
    }

    @Test
    void badDateIsRejected() {
        assertThat(mvc.get().uri("/api/reports/daily-totals?date=19-12-2026")).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(exchange);
    }

    @Test
    void tradesDefaultToToday() {
        when(exchange.today()).thenReturn(java.time.LocalDate.of(2026, 12, 19));
        when(exchange.tradesOn(any())).thenReturn(List.of());

        assertThat(mvc.get().uri("/api/trades")).hasStatusOk().bodyJson().isEqualTo("[]");
    }
}
