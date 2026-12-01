package ru.edu.pr09;

import java.util.*;
import java.util.stream.*;

/**
 * Аналитика по списку продаж. Исходный список не изменяется (R1),
 * результат каждого метода — новая коллекция или значение, собранное терминальной операцией (R5).
 */
public class SalesAnalyticsService {
    // Вариант 16, часть А: базовый (эталонный) порог крупной сделки, граница включается
    public static final double LARGE_DEAL_THRESHOLD = 50_000;

    // R3: по сумме по убыванию, при равной сумме — по менеджеру по возрастанию
    public static final Comparator<Sale> BY_AMOUNT_DESC =
            Comparator.comparingDouble(Sale::amount).reversed()
                    .thenComparing(Sale::manager);

    // Задание 1 каркаса: topSales — filter → sorted → limit → collect (R1, R3, R5)
    public List<Sale> topSales(List<Sale> sales, double min, int limit) {
        requireSales(sales);
        requireLimit(limit);
        return sales.stream()
                .filter(s -> s.amount() >= min)
                .sorted(BY_AMOUNT_DESC)
                .limit(limit)
                .collect(Collectors.toList());
    }

    // Вариант 16, часть А: топ крупных сделок по эталонному порогу 50000
    public List<Sale> topSales(List<Sale> sales, int limit) {
        return topSales(sales, LARGE_DEAL_THRESHOLD, limit);
    }

    // Задание 2 каркаса: maxSale — max с Comparator, для пустого списка Optional.empty() (R2)
    public Optional<Sale> maxSale(List<Sale> sales) {
        requireSales(sales);
        return sales.stream()
                .max(Comparator.comparingDouble(Sale::amount));
    }

    // Задание 3 каркаса: totalsByManager — groupingBy + summingDouble, новый Map (R4)
    public Map<String, Double> totalsByManager(List<Sale> sales) {
        requireSales(sales);
        return sales.stream()
                .collect(Collectors.groupingBy(Sale::manager,
                        Collectors.summingDouble(Sale::amount)));
    }

    // Задание 4 каркаса: averageByRegion — filter → mapToDouble → average → orElse(0.0)
    public double averageByRegion(List<Sale> sales, String region) {
        requireSales(sales);
        return sales.stream()
                .filter(s -> s.region().equals(region))
                .mapToDouble(Sale::amount)
                .average()
                .orElse(0.0);
    }

    // Вариант 16, часть Б: не более limit продаж региона с наибольшими суммами, по убыванию
    public List<Sale> topSalesByRegion(List<Sale> sales, String region, int limit) {
        requireSales(sales);
        requireLimit(limit);
        return sales.stream()
                .filter(s -> s.region().equals(region))
                .sorted(BY_AMOUNT_DESC)
                .limit(limit)
                .collect(Collectors.toList());
    }

    private static void requireSales(List<Sale> sales) {
        if (sales == null)
            throw new IllegalArgumentException("sales is null");
    }

    private static void requireLimit(int limit) {
        if (limit < 0)
            throw new IllegalArgumentException("limit must be >= 0, got " + limit);
    }
}
