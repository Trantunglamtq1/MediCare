package com.medicare.healthmetrics.adapter.in.web;

import com.medicare.healthmetrics.application.model.*;
import com.medicare.healthmetrics.application.usecase.*;
import com.medicare.healthmetrics.domain.*;
import com.medicare.identity.application.model.SessionIdentity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/me/health-metrics")
public class HealthMetricController {
    private final RecordHealthMetric record;
    private final ReadHealthMetrics read;
    private final UpdateHealthMetric update;

    public HealthMetricController(RecordHealthMetric record, ReadHealthMetrics read, UpdateHealthMetric update) {
        this.record = record; this.read = read; this.update = update;
    }

    public record MetricRequest(String metricType, BigDecimal valuePrimary, BigDecimal valueSecondary,
                                String unit, long measuredAt, String note) {}
    public record PatchRequest(String metricType, BigDecimal valuePrimary, BigDecimal valueSecondary,
                               String unit, long measuredAt, String note, long version) {}
    public record MetricView(long id, String metricType, BigDecimal valuePrimary, BigDecimal valueSecondary,
                             String unit, long measuredAt, String note, long version, boolean visible,
                             long createdAt, long updatedAt) {
        static MetricView of(HealthMetric value) {
            var m = value.measurement();
            return new MetricView(value.id(), m.metricType(), m.valuePrimary(), m.valueSecondary(), m.unit(),
                    m.measuredAt(), m.note(), value.version(), value.visible(), value.createdAt(), value.updatedAt());
        }
    }
    public record MetricPageView(List<MetricView> items, int page, int size, long total) {
        static MetricPageView of(HealthMetricPage value) {
            return new MetricPageView(value.items().stream().map(MetricView::of).toList(), value.page(), value.size(), value.total());
        }
    }

    @PostMapping
    public MetricView create(@AuthenticationPrincipal SessionIdentity identity, @RequestBody MetricRequest request) {
        if (request == null) throw new HealthMetricFailure("INVALID_INPUT");
        return MetricView.of(record.execute(actor(identity), request.metricType(), request.valuePrimary(), request.valueSecondary(),
                request.unit(), request.measuredAt(), request.note(), now()));
    }

    @GetMapping
    public MetricPageView list(@AuthenticationPrincipal SessionIdentity identity,
                               @RequestParam(required = false) String metricType,
                               @RequestParam(required = false) Long from,
                               @RequestParam(required = false) Long to,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "20") int size) {
        return MetricPageView.of(read.list(actor(identity), new HealthMetricFilter(metricType, from, to), page, size));
    }

    @GetMapping("/{id}")
    public MetricView get(@AuthenticationPrincipal SessionIdentity identity, @PathVariable long id) {
        return MetricView.of(read.get(actor(identity), id));
    }

    @PatchMapping("/{id}")
    public MetricView patch(@AuthenticationPrincipal SessionIdentity identity, @PathVariable long id,
                            @RequestBody PatchRequest request) {
        if (request == null) throw new HealthMetricFailure("INVALID_INPUT");
        return MetricView.of(update.update(actor(identity), id, request.version(), request.metricType(), request.valuePrimary(),
                request.valueSecondary(), request.unit(), request.measuredAt(), request.note(), now()));
    }

    @DeleteMapping("/{id}")
    public MetricView hide(@AuthenticationPrincipal SessionIdentity identity, @PathVariable long id) {
        return MetricView.of(update.hide(actor(identity), id, now()));
    }

    private HealthMetricActor actor(SessionIdentity identity) {
        return identity == null ? null : new HealthMetricActor(identity.id(), identity.roles());
    }
    private long now() { return System.currentTimeMillis() / 1000; }
}
