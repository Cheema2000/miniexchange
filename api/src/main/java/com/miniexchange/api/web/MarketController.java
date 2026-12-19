package com.miniexchange.api.web;

import com.miniexchange.api.domain.Trade;
import com.miniexchange.api.repository.ReportRepository.DailyTradeTotals;
import com.miniexchange.api.service.ExchangeService;
import com.miniexchange.api.service.ExchangeService.BookSnapshot;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class MarketController {

    private final ExchangeService exchange;

    public MarketController(ExchangeService exchange) {
        this.exchange = exchange;
    }

    /** Order book: price levels with total quantity, best prices first. */
    @GetMapping("/book")
    public BookSnapshot book(@RequestParam(defaultValue = "10") @Min(1) @Max(100) int depth) {
        return exchange.book(depth);
    }

    /** Trades on one UTC day (default: today). */
    @GetMapping("/trades")
    public List<Trade> trades(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return exchange.tradesOn(date != null ? date : exchange.today());
    }

    /** Daily totals, calculated in the database by the PL/SQL procedure calc_daily_trade_totals. */
    @GetMapping("/reports/daily-totals")
    public DailyTradeTotals dailyTotals(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return exchange.dailyTotals(date != null ? date : exchange.today());
    }
}
