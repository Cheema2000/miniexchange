package com.miniexchange.api.service;

import com.miniexchange.api.domain.Order;
import com.miniexchange.api.domain.OrderStatus;
import com.miniexchange.api.domain.Side;
import com.miniexchange.api.domain.Trade;
import com.miniexchange.api.matching.Fill;
import com.miniexchange.api.matching.MatchResult;
import com.miniexchange.api.matching.MatchingEngine;
import com.miniexchange.api.repository.OrderRepository;
import com.miniexchange.api.repository.OrderRepository.PriceLevel;
import com.miniexchange.api.repository.ReportRepository;
import com.miniexchange.api.repository.ReportRepository.DailyTradeTotals;
import com.miniexchange.api.repository.TradeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Places, cancels and reports on orders. Each public method is one database transaction:
 * either the order, all its trades and all resting-order updates are saved, or none are.
 */
@Service
public class ExchangeService {

    private static final Logger log = LoggerFactory.getLogger(ExchangeService.class);

    private final OrderRepository orders;
    private final TradeRepository trades;
    private final ReportRepository reports;
    private final MatchingEngine engine;
    private final Clock clock;

    public ExchangeService(OrderRepository orders, TradeRepository trades, ReportRepository reports,
                           MatchingEngine engine, Clock clock) {
        this.orders = orders;
        this.trades = trades;
        this.reports = reports;
        this.engine = engine;
        this.clock = clock;
    }

    @Transactional
    public PlacedOrder placeOrder(Side side, long price, long quantity) {
        // The database stores microseconds, so drop the nanoseconds up front.
        Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);

        List<Order> candidates = orders.findMatchableForUpdate(side, price);
        MatchResult result = engine.match(side, price, quantity, candidates);

        long remaining = result.remainingQuantity();
        long orderId = orders.insert(side, price, quantity, remaining,
                OrderStatus.fromQuantities(quantity, remaining), now);
        log.info("ORDER_ACCEPTED id={} side={} price={} quantity={}", orderId, side, price, quantity);

        List<Trade> executed = new ArrayList<>();
        for (Fill fill : result.fills()) {
            Order resting = fill.resting();
            long restingRemaining = fill.restingRemainingAfter();
            orders.updateFill(resting.id(), restingRemaining,
                    OrderStatus.fromQuantities(resting.quantity(), restingRemaining));

            long buyId = side == Side.BUY ? orderId : resting.id();
            long sellId = side == Side.SELL ? orderId : resting.id();
            Trade trade = trades.insert(buyId, sellId, fill.price(), fill.quantity(), now);
            executed.add(trade);
            log.info("TRADE id={} buyOrderId={} sellOrderId={} price={} quantity={}",
                    trade.id(), buyId, sellId, trade.price(), trade.quantity());
        }

        Order saved = orders.findById(orderId).orElseThrow();
        return new PlacedOrder(saved, executed);
    }

    @Transactional
    public Order cancelOrder(long id) {
        Order order = orders.findByIdForUpdate(id).orElseThrow(() -> new OrderNotFoundException(id));
        if (!order.status().isActive()) {
            throw new OrderNotCancellableException(id, order.status());
        }
        orders.updateStatus(id, OrderStatus.CANCELLED);
        log.info("ORDER_CANCELLED id={} remainingQuantity={}", id, order.remainingQuantity());
        return orders.findById(id).orElseThrow();
    }

    @Transactional(readOnly = true)
    public OrderDetails getOrder(long id) {
        Order order = orders.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
        return new OrderDetails(order, trades.findByOrderId(id));
    }

    @Transactional(readOnly = true)
    public List<Order> listOrders(OrderStatus status) {
        return status == null ? orders.findAll() : orders.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public BookSnapshot book(int depth) {
        return new BookSnapshot(orders.findPriceLevels(Side.BUY, depth), orders.findPriceLevels(Side.SELL, depth));
    }

    @Transactional(readOnly = true)
    public List<Trade> tradesOn(LocalDate date) {
        return trades.findByDate(date);
    }

    @Transactional(readOnly = true)
    public DailyTradeTotals dailyTotals(LocalDate date) {
        return reports.dailyTotals(date);
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    public record PlacedOrder(Order order, List<Trade> trades) {
    }

    public record OrderDetails(Order order, List<Trade> trades) {
    }

    public record BookSnapshot(List<PriceLevel> bids, List<PriceLevel> asks) {
    }
}
