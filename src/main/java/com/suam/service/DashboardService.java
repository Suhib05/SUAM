package com.suam.service;

import com.suam.dao.DashboardDao;
import com.suam.dao.DashboardDao.DailyTotal;
import com.suam.dao.DashboardDao.StockCounts;
import com.suam.dto.DashboardView;
import com.suam.dto.DayBar;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Builds the dashboard from live data. All "day" boundaries use the business time zone
 * (SUAM_TIMEZONE), so a sale at 11:30 PM Toronto time counts toward that Toronto day.
 */
public class DashboardService {

    static final int RECENT_SALES_LIMIT = 5;
    static final int LOW_STOCK_LIMIT = 4;

    private final DashboardDao dao;
    private final ZoneId zone;
    private final Clock clock;

    public DashboardService(DashboardDao dao, ZoneId zone) {
        this(dao, zone, Clock.system(zone));
    }

    DashboardService(DashboardDao dao, ZoneId zone, Clock clock) {
        this.dao = dao;
        this.zone = zone;
        this.clock = clock;
    }

    public LocalDate today() {
        return LocalDate.now(clock.withZone(zone));
    }

    /** @param requested the date picked in the date selector; null or future → today */
    public DashboardView build(LocalDate requested) {
        LocalDate today = today();
        LocalDate date = (requested == null || requested.isAfter(today)) ? today : requested;

        LocalDate weekStart = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate rangeStart = weekStart.minusDays(7);          // includes last week + 7-day sparkline
        LocalDate rangeEnd = weekStart.plusDays(7);             // exclusive

        Map<LocalDate, DailyTotal> days = dao.dailyTotals(startOf(rangeStart), startOf(rangeEnd), zone);
        Function<LocalDate, DailyTotal> day = d -> days.getOrDefault(d, DailyTotal.ZERO);

        DashboardView v = new DashboardView();
        v.setVersion(dao.dataVersion());
        v.setDate(date);
        v.setToday(date.equals(today));
        v.setMaxDate(today);
        v.setGreeting(greeting(LocalTime.now(clock.withZone(zone))));

        // KPI: sales + items for the selected day vs the day before
        DailyTotal sel = day.apply(date);
        DailyTotal prev = day.apply(date.minusDays(1));
        v.setSalesTotal(sel.revenue());
        v.setSalesChangePct(percentChange(sel.revenue(), prev.revenue()));
        v.setItemsSold(sel.items());
        v.setItemsChangePct(percentChange(BigDecimal.valueOf(sel.items()), BigDecimal.valueOf(prev.items())));

        List<Double> revenueSeries = new ArrayList<>();
        List<Double> itemSeries = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            DailyTotal t = day.apply(date.minusDays(i));
            revenueSeries.add(t.revenue().doubleValue());
            itemSeries.add((double) t.items());
        }
        v.setSalesSparkline(sparkline(revenueSeries));
        v.setItemsSparkline(sparkline(itemSeries));

        // KPI + donut: current stock position
        StockCounts sc = dao.stockCounts();
        v.setTotalProducts(sc.total());
        v.setInStockCount(sc.inStock());
        v.setLowStockCount(sc.low());
        v.setOutOfStockCount(sc.out());

        // Tables
        v.setRecentSales(dao.recentSales(startOf(date.plusDays(1)), zone, RECENT_SALES_LIMIT));
        v.setLowStockAlerts(dao.lowStock(LOW_STOCK_LIMIT));

        // Weekly chart: Monday–Sunday of the selected date's week, vs the previous week
        BigDecimal weekTotal = BigDecimal.ZERO;
        BigDecimal lastWeekTotal = BigDecimal.ZERO;
        BigDecimal max = BigDecimal.ZERO;
        for (int i = 0; i < 7; i++) {
            BigDecimal r = day.apply(weekStart.plusDays(i)).revenue();
            weekTotal = weekTotal.add(r);
            max = max.max(r);
            lastWeekTotal = lastWeekTotal.add(day.apply(weekStart.minusDays(7 - i)).revenue());
        }
        int axisMax = niceAxisMax(max.doubleValue());
        List<Integer> ticks = new ArrayList<>();
        for (int i = 4; i >= 0; i--) {
            ticks.add(axisMax / 4 * i);
        }
        List<DayBar> bars = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate d = weekStart.plusDays(i);
            BigDecimal r = day.apply(d).revenue();
            double pct = axisMax == 0 ? 0 : r.doubleValue() * 100.0 / axisMax;
            bars.add(new DayBar(d, d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.CANADA),
                    r, pct, d.isAfter(today), d.equals(date)));
        }
        v.setWeek(bars);
        v.setAxisTicks(ticks);
        v.setWeekTotal(weekTotal);
        v.setWeekChangePct(percentChange(weekTotal, lastWeekTotal));
        return v;
    }

    private Instant startOf(LocalDate d) {
        return d.atStartOfDay(zone).toInstant();
    }

    // ------------------------------------------------------------------ pure helpers (unit-tested)

    /** Percentage change, or null when there is no baseline to compare against. */
    static Double percentChange(BigDecimal current, BigDecimal previous) {
        if (previous == null || previous.signum() == 0) {
            return null;
        }
        return current.subtract(previous)
                .multiply(BigDecimal.valueOf(100))
                .divide(previous, 1, RoundingMode.HALF_UP)
                .doubleValue();
    }

    /** Smallest "nice" number ≥ max that divides into 4 round steps (e.g. 1,437 → 1,600). */
    static int niceAxisMax(double max) {
        if (max <= 0) {
            return 400;
        }
        double rawStep = max / 4;
        double magnitude = Math.pow(10, Math.floor(Math.log10(rawStep)));
        double[] multipliers = {1, 2, 2.5, 3, 4, 5, 10};
        for (double m : multipliers) {
            double step = m * magnitude;
            if (step >= rawStep) {
                return (int) Math.round(Math.max(step, 1) * 4);
            }
        }
        return (int) Math.round(10 * magnitude * 4);
    }

    /**
     * Smooth SVG path ("M … C …") through the values in a 100×32 viewBox, using a
     * Catmull-Rom → Bézier conversion. Empty string when there is nothing to draw.
     */
    static String sparkline(List<Double> values) {
        int n = values.size();
        if (n == 0) {
            return "";
        }
        double max = values.stream().mapToDouble(Double::doubleValue).max().orElse(0);
        double min = values.stream().mapToDouble(Double::doubleValue).min().orElse(0);
        double span = max - min;
        double[] x = new double[n];
        double[] y = new double[n];
        for (int i = 0; i < n; i++) {
            x[i] = n == 1 ? 50 : i * 100.0 / (n - 1);
            y[i] = span == 0 ? 20 : 29 - (values.get(i) - min) / span * 25;   // keep 4px headroom
        }
        StringBuilder sb = new StringBuilder(fmt("M%.1f,%.1f", x[0], y[0]));
        for (int i = 0; i < n - 1; i++) {
            int prev = Math.max(i - 1, 0);
            int next2 = Math.min(i + 2, n - 1);
            double c1x = x[i] + (x[i + 1] - x[prev]) / 6;
            double c1y = clamp(y[i] + (y[i + 1] - y[prev]) / 6);
            double c2x = x[i + 1] - (x[next2] - x[i]) / 6;
            double c2y = clamp(y[i + 1] - (y[next2] - y[i]) / 6);
            sb.append(fmt(" C%.1f,%.1f %.1f,%.1f %.1f,%.1f", c1x, c1y, c2x, c2y, x[i + 1], y[i + 1]));
        }
        return sb.toString();
    }

    private static double clamp(double v) {
        return Math.max(1, Math.min(31, v));
    }

    private static String fmt(String pattern, Object... args) {
        return String.format(Locale.ROOT, pattern, args);
    }

    static String greeting(LocalTime now) {
        int h = now.getHour();
        if (h >= 5 && h < 12) return "Good Morning";
        if (h >= 12 && h < 18) return "Good Afternoon";
        return "Good Evening";
    }
}
