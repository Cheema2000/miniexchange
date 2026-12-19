package com.miniexchange.api;

import com.miniexchange.api.domain.OrderStatus;
import com.miniexchange.api.domain.Side;
import com.miniexchange.api.repository.ReportRepository;
import com.miniexchange.api.repository.ReportRepository.DailyTradeTotals;
import com.miniexchange.api.service.ExchangeService;
import com.miniexchange.api.service.ExchangeService.PlacedOrder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End to end against a real Oracle database in Docker: Flyway migrations, SQL, row locks and the
 * PL/SQL procedure all run for real. Skipped (not failed) when Docker is not running.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ExchangeApiIntegrationTest {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    ExchangeService exchange;

    @Autowired
    ReportRepository reports;

    @Autowired
    JdbcClient jdbc;

    @BeforeEach
    void emptyTables() {
        jdbc.sql("DELETE FROM trades").update();
        jdbc.sql("DELETE FROM orders").update();
    }

    @Test
    void crossingOrdersTradeAtRestingPriceAndUpdateBothOrders() {
        PlacedOrder ask = exchange.placeOrder(Side.SELL, 10_000, 10);
        PlacedOrder bid = exchange.placeOrder(Side.BUY, 10_100, 4);

        assertThat(bid.trades()).singleElement().satisfies(trade -> {
            assertThat(trade.price()).isEqualTo(10_000);   // resting order's price
            assertThat(trade.quantity()).isEqualTo(4);
            assertThat(trade.sellOrderId()).isEqualTo(ask.order().id());
            assertThat(trade.buyOrderId()).isEqualTo(bid.order().id());
        });
        assertThat(bid.order().status()).isEqualTo(OrderStatus.FILLED);

        var askAfter = exchange.getOrder(ask.order().id()).order();
        assertThat(askAfter.status()).isEqualTo(OrderStatus.PARTIALLY_FILLED);
        assertThat(askAfter.remainingQuantity()).isEqualTo(6);
    }

    @Test
    void priceThenTimePriorityInTheDatabase() {
        long firstAt100 = exchange.placeOrder(Side.SELL, 100, 5).order().id();
        exchange.placeOrder(Side.SELL, 101, 5);
        long secondAt100 = exchange.placeOrder(Side.SELL, 100, 5).order().id();

        PlacedOrder bid = exchange.placeOrder(Side.BUY, 101, 8);

        assertThat(bid.trades()).extracting(t -> t.sellOrderId()).containsExactly(firstAt100, secondAt100);
        assertThat(bid.trades()).extracting(t -> t.quantity()).containsExactly(5L, 3L);
    }

    @Test
    void plSqlProcedureCalculatesDailyTotals() {
        exchange.placeOrder(Side.SELL, 100, 10);
        exchange.placeOrder(Side.SELL, 120, 10);
        exchange.placeOrder(Side.BUY, 120, 15);   // trades 10 @ 100 and 5 @ 120

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        DailyTradeTotals totals = reports.dailyTotals(today);

        assertThat(totals.tradeCount()).isEqualTo(2);
        assertThat(totals.totalQuantity()).isEqualTo(15);
        assertThat(totals.totalNotional()).isEqualTo(10 * 100 + 5 * 120);
        assertThat(totals.lowPrice()).isEqualTo(100);
        assertThat(totals.highPrice()).isEqualTo(120);
    }

    @Test
    void plSqlProcedureReturnsZerosForDayWithoutTrades() {
        DailyTradeTotals totals = reports.dailyTotals(LocalDate.of(2000, 1, 1));

        assertThat(totals.tradeCount()).isZero();
        assertThat(totals.totalNotional()).isZero();
        assertThat(totals.lowPrice()).isNull();
        assertThat(totals.highPrice()).isNull();
    }

    @Test
    void restApiPlaceBookCancelAndReport() {
        assertThat(mvc.post().uri("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"side\":\"SELL\",\"price\":500,\"quantity\":3}"))
                .hasStatus(HttpStatus.CREATED);
        var buy = mvc.post().uri("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"side\":\"BUY\",\"price\":400,\"quantity\":2}");
        assertThat(buy).hasStatus(HttpStatus.CREATED);

        var book = mvc.get().uri("/api/book");
        assertThat(book).hasStatusOk();
        assertThat(book).bodyJson().extractingPath("$.bids[0].price").isEqualTo(400);
        assertThat(book).bodyJson().extractingPath("$.asks[0].quantity").isEqualTo(3);

        long buyId = exchange.listOrders(OrderStatus.OPEN).stream()
                .filter(o -> o.side() == Side.BUY).findFirst().orElseThrow().id();
        assertThat(mvc.delete().uri("/api/orders/" + buyId)).hasStatusOk()
                .bodyJson().extractingPath("$.status").isEqualTo("CANCELLED");
        assertThat(mvc.delete().uri("/api/orders/" + buyId)).hasStatus(HttpStatus.CONFLICT);

        assertThat(mvc.get().uri("/api/reports/daily-totals")).hasStatusOk()
                .bodyJson().extractingPath("$.tradeCount").isEqualTo(0);
        assertThat(mvc.get().uri("/actuator/health")).hasStatusOk();
    }
}
