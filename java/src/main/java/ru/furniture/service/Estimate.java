package ru.furniture.service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import ru.furniture.model.Order;
import ru.furniture.model.OrderItem;
import ru.furniture.model.Panel;

public record Estimate(Map<String, BigDecimal> areas, long panels, long fittings, long labor) {
    public static Estimate calculate(Order order) {
        Map<String, BigDecimal> areas = new LinkedHashMap<>();
        long panels = 0;
        long fittings = 0;
        for (OrderItem item : order.items()) {
            if (item instanceof Panel panel) {
                areas.merge(panel.material(), panel.area(), BigDecimal::add);
                panels = Math.addExact(panels, panel.cost());
            } else {
                fittings = Math.addExact(fittings, item.cost());
            }
        }
        return new Estimate(areas, panels, fittings, order.laborCost());
    }

    public long total() {
        return Math.addExact(Math.addExact(panels, fittings), labor);
    }
}
