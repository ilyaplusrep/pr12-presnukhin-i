package ru.edu.pr09;

import java.io.Console;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class SelfCheck {
    private static final String DATA_FILE = "data/sample.csv";
    private static final double EPS = 0.001;

    private static final SalesAnalyticsService SERVICE = new SalesAnalyticsService();

    // Базовый набор из раздела 1.4 методички
    private static final Sale S1 = new Sale("S1", "Ivanov", "Moscow", 150000);
    private static final Sale S2 = new Sale("S2", "Petrova", "SPb", 92000);
    private static final Sale S3 = new Sale("S3", "Ivanov", "Moscow", 240000);
    private static final Sale S4 = new Sale("S4", "Lee", "Kazan", 45000);
    private static final List<Sale> BASE = List.of(S1, S2, S3, S4);

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        runUnitChecks();
        System.out.println("Unit: " + passed + "/" + (passed + failed) + " passed");

        int passedBefore = passed;
        int failedBefore = failed;
        List<Sale> loaded = runDataChecks();
        int dataPassed = passed - passedBefore;
        int dataTotal = dataPassed + (failed - failedBefore);
        System.out.println("Data-driven: " + dataPassed + "/" + dataTotal + " passed");

        if (args.length > 0 && (args[0].equals("-i") || args[0].equals("--interactive"))) {
            runInteractive(loaded);
        }
    }

    // ---------- Режим 1: unit-проверки ----------

    private static void runUnitChecks() {
        // 1–5: topSales (R1, R3)
        try {
            List<Sale> top = SERVICE.topSales(BASE, 50000, 3);
            expect("1 topSales: 4 продажи, min=50000, limit=3 → [S3, S1, S2] по убыванию",
                    ids(top).equals("[S3, S1, S2]"), ids(top));
        } catch (RuntimeException e) {
            unexpected("1 topSales", e);
        }
        try {
            List<Sale> top = SERVICE.topSales(List.of(), 50000, 3);
            expect("2 topSales: пустой список → пустой List, не null", top != null && top.isEmpty(), String.valueOf(top));
        } catch (RuntimeException e) {
            unexpected("2 topSales пустой", e);
        }
        try {
            List<Sale> top = SERVICE.topSales(BASE, 300000, 3);
            expect("3 topSales: все продажи ниже порога 300000 → пустой List", top.isEmpty(), ids(top));
        } catch (RuntimeException e) {
            unexpected("3 topSales ниже порога", e);
        }
        try {
            List<Sale> top = SERVICE.topSales(BASE, 0, 2);
            expect("4 topSales: limit=2 при 4 подходящих → 2 элемента [S3, S1]", ids(top).equals("[S3, S1]"), ids(top));
        } catch (RuntimeException e) {
            unexpected("4 topSales limit", e);
        }
        try {
            List<Sale> source = new ArrayList<>(BASE);
            SERVICE.topSales(source, 0, 3);
            expect("5 topSales: исходный список не изменился — размер 4, порядок S1..S4 (R1)",
                    source.size() == 4 && ids(source).equals("[S1, S2, S3, S4]"), ids(source));
        } catch (RuntimeException e) {
            unexpected("5 topSales R1", e);
        }

        // 6–8: maxSale (R2)
        try {
            Optional<Sale> max = SERVICE.maxSale(BASE);
            expect("6 maxSale: 4 продажи → Optional с S3 (240000)",
                    max.isPresent() && max.get() == S3, String.valueOf(max));
        } catch (RuntimeException e) {
            unexpected("6 maxSale", e);
        }
        try {
            Optional<Sale> max = SERVICE.maxSale(List.of());
            expect("7 maxSale: пустой список → Optional.empty (R2)", max.isEmpty(), String.valueOf(max));
        } catch (RuntimeException e) {
            unexpected("7 maxSale пустой", e);
        }
        try {
            Optional<Sale> max = SERVICE.maxSale(List.of(S4));
            expect("8 maxSale: одна продажа → Optional с ней", max.isPresent() && max.get() == S4, String.valueOf(max));
        } catch (RuntimeException e) {
            unexpected("8 maxSale одна", e);
        }

        // 9–11: totalsByManager (R4)
        try {
            Map<String, Double> totals = SERVICE.totalsByManager(BASE);
            boolean ok = totals.size() == 3 && near(totals.get("Ivanov"), 390000)
                    && near(totals.get("Petrova"), 92000) && near(totals.get("Lee"), 45000);
            expect("9 totalsByManager: 3 менеджера, Ivanov=390000", ok, String.valueOf(totals));
        } catch (RuntimeException e) {
            unexpected("9 totalsByManager", e);
        }
        try {
            Map<String, Double> totals = SERVICE.totalsByManager(List.of());
            expect("10 totalsByManager: пустой список → пустой Map, не null",
                    totals != null && totals.isEmpty(), String.valueOf(totals));
        } catch (RuntimeException e) {
            unexpected("10 totalsByManager пустой", e);
        }
        try {
            Map<String, Double> totals = SERVICE.totalsByManager(List.of(S1, S3));
            expect("11 totalsByManager: все продажи одного менеджера → Map размер 1",
                    totals.size() == 1 && near(totals.get("Ivanov"), 390000), String.valueOf(totals));
        } catch (RuntimeException e) {
            unexpected("11 totalsByManager один", e);
        }

        // 12–14: averageByRegion
        try {
            expectNumber("12 averageByRegion: Moscow, 2 продажи → (150000+240000)/2", 195000.0,
                    SERVICE.averageByRegion(BASE, "Moscow"));
        } catch (RuntimeException e) {
            unexpected("12 averageByRegion Moscow", e);
        }
        try {
            expectNumber("13 averageByRegion: несуществующий регион Ufa → 0.0 (orElse)", 0.0,
                    SERVICE.averageByRegion(BASE, "Ufa"));
        } catch (RuntimeException e) {
            unexpected("13 averageByRegion Ufa", e);
        }
        try {
            expectNumber("14 averageByRegion: пустой список → 0.0 (orElse)", 0.0,
                    SERVICE.averageByRegion(List.of(), "Moscow"));
        } catch (RuntimeException e) {
            unexpected("14 averageByRegion пустой", e);
        }

        // 15–16: Comparator (R3)
        try {
            List<Sale> sorted = SERVICE.topSales(BASE, 0, 4);
            expect("15 Comparator: сортировка по amount убыванию — первая продажа максимальная",
                    sorted.get(0) == SERVICE.maxSale(BASE).get() && ids(sorted).equals("[S3, S1, S2, S4]"), ids(sorted));
        } catch (RuntimeException e) {
            unexpected("15 Comparator", e);
        }
        try {
            Sale petrova = new Sale("T1", "Petrova", "SPb", 100000);
            Sale abramov = new Sale("T2", "Abramov", "Kazan", 100000);
            List<Sale> sorted = SERVICE.topSales(List.of(petrova, abramov), 0, 2);
            expect("16 Comparator: thenComparing — при равной сумме по manager (Abramov раньше Petrova)",
                    ids(sorted).equals("[T2, T1]"), ids(sorted));
        } catch (RuntimeException e) {
            unexpected("16 Comparator thenComparing", e);
        }

        // 17–18: побочные эффекты (R5) и цепочка stream
        try {
            List<Sale> source = new ArrayList<>(BASE);
            List<Sale> first = SERVICE.topSales(source, 50000, 3);
            first.clear();   // меняем результат — источник и следующий вызов не должны это заметить
            List<Sale> second = SERVICE.topSales(source, 50000, 3);
            expect("17 Побочные эффекты: результат независим от источника и прошлых вызовов (R5)",
                    source.size() == 4 && ids(second).equals("[S3, S1, S2]"), ids(source) + " / " + ids(second));
        } catch (RuntimeException e) {
            unexpected("17 побочные эффекты", e);
        }
        try {
            // List.of неизменяем: сортировка «на месте» упала бы с UnsupportedOperationException
            List<Sale> top = SERVICE.topSales(BASE, 50000, 2);
            expect("18 Stream: filter → sorted → limit → collect даёт новый List",
                    top != BASE && ids(top).equals("[S3, S1]") && ids(BASE).equals("[S1, S2, S3, S4]"), ids(top));
        } catch (RuntimeException e) {
            unexpected("18 Stream цепочка", e);
        }

        // дополнительные проверки
        try {
            SERVICE.topSales(BASE, 0, -1);
            noError("доп: topSales с limit < 0");
        } catch (IllegalArgumentException e) {
            checkMessage("доп: topSales с limit < 0", e, "limit must be >= 0");
        }
        try {
            SERVICE.maxSale(null);
            noError("доп: maxSale(null)");
        } catch (IllegalArgumentException e) {
            checkMessage("доп: maxSale(null)", e, "sales is null");
        }
        try {
            Sale edge = new Sale("E1", "Lee", "Kazan", 50000);
            List<Sale> top = SERVICE.topSales(List.of(edge, S4), 50000, 5);
            expect("доп: topSales: граница min включена (amount == 50000 попадает)", ids(top).equals("[E1]"), ids(top));
        } catch (RuntimeException e) {
            unexpected("доп: граница min", e);
        }

        // вариант 16, часть А: эталонный порог 50000
        try {
            expect("А: LARGE_DEAL_THRESHOLD = 50000",
                    SalesAnalyticsService.LARGE_DEAL_THRESHOLD == 50000, String.valueOf(SalesAnalyticsService.LARGE_DEAL_THRESHOLD));
        } catch (RuntimeException e) {
            unexpected("А: порог", e);
        }
        try {
            List<Sale> top = SERVICE.topSales(BASE, 10);
            expect("А: topSales(sales, 10) по порогу 50000 → все, кроме самой дешёвой S4: [S3, S1, S2]",
                    ids(top).equals("[S3, S1, S2]"), ids(top));
        } catch (RuntimeException e) {
            unexpected("А: topSales по эталонному порогу", e);
        }
        try {
            Sale atLimit = new Sale("A1", "Orlova", "Ufa", 50000);
            Sale below = new Sale("A2", "Orlova", "Ufa", 49999.99);
            List<Sale> top = SERVICE.topSales(List.of(below, atLimit), 10);
            expect("А: ровно 50000 входит, 49999.99 — нет", ids(top).equals("[A1]"), ids(top));
        } catch (RuntimeException e) {
            unexpected("А: граница 50000", e);
        }
        try {
            List<Sale> top = SERVICE.topSales(BASE, 2);
            expect("А: topSales(sales, 2) — ограничение количества сохраняется", ids(top).equals("[S3, S1]"), ids(top));
        } catch (RuntimeException e) {
            unexpected("А: limit", e);
        }

        // вариант 16, часть Б: topSalesByRegion
        List<Sale> extended = List.of(S1, S2, S3, S4,
                new Sale("S5", "Petrova", "SPb", 180000), new Sale("S6", "Ivanov", "Kazan", 75000),
                new Sale("S7", "Lee", "Moscow", 310000), new Sale("S8", "Petrova", "Kazan", 60000));
        try {
            List<Sale> top = SERVICE.topSalesByRegion(extended, "Moscow", 2);
            expect("Б: topSalesByRegion(Moscow, 2) → [S7, S3]", ids(top).equals("[S7, S3]"), ids(top));
        } catch (RuntimeException e) {
            unexpected("Б: Moscow", e);
        }
        try {
            List<Sale> top = SERVICE.topSalesByRegion(extended, "Kazan", 10);
            expect("Б: topSalesByRegion(Kazan, 10) → все 3 продажи региона [S6, S8, S4]",
                    ids(top).equals("[S6, S8, S4]"), ids(top));
        } catch (RuntimeException e) {
            unexpected("Б: Kazan", e);
        }
        try {
            List<Sale> top = SERVICE.topSalesByRegion(extended, "Ufa", 3);
            expect("Б: регион без продаж → пустой список, не null", top != null && top.isEmpty(), String.valueOf(top));
        } catch (RuntimeException e) {
            unexpected("Б: Ufa", e);
        }
        try {
            List<Sale> source = new ArrayList<>(extended);
            SERVICE.topSalesByRegion(source, "SPb", 1);
            expect("Б: исходный список не изменился (R1)", source.equals(extended), ids(source));
        } catch (RuntimeException e) {
            unexpected("Б: R1", e);
        }
    }

    private static String ids(List<Sale> sales) {
        List<String> result = new ArrayList<>();
        for (Sale s : sales) {
            result.add(s.id());
        }
        return result.toString();
    }

    private static boolean near(Double actual, double expected) {
        return actual != null && Math.abs(actual - expected) < EPS;
    }

    // ---------- Режим 2: data-driven по sample.csv ----------

    // expected: TOP:<место> в topSales по порогу 50000 без ограничения количества, SKIP — ниже порога,
    // ERROR:<фрагмент> — строка не превращается в Sale
    private static List<Sale> runDataChecks() {
        List<Sale> sales = new ArrayList<>();
        List<String> lines;
        try {
            lines = Files.readAllLines(Path.of(DATA_FILE), StandardCharsets.UTF_8);
        } catch (IOException e) {
            report("data: чтение " + DATA_FILE, false, e.getMessage());
            return sales;
        }

        // Проход 1: разбор строк в Sale (классический цикл), ошибки формата сверяются сразу
        List<String> records = new ArrayList<>();
        List<String> expectations = new ArrayList<>();
        List<Sale> parsed = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {   // строка 0 — заголовок
            String row = lines.get(i);
            if (row.isBlank() || row.startsWith("#")) {
                continue;
            }
            int lastSeparator = row.lastIndexOf(';');
            String record = row.substring(0, lastSeparator);
            String expected = row.substring(lastSeparator + 1);
            Sale sale;
            try {
                sale = parseSale(record.split(";", -1));
                sales.add(sale);
            } catch (IllegalArgumentException e) {
                sale = null;
                expected = expected + "|" + e.getMessage();
            }
            records.add(record);
            expectations.add(expected);
            parsed.add(sale);
        }

        // Проход 2: место каждой продажи в topSales по эталонному порогу (вариант 16, часть А)
        List<Sale> top = SERVICE.topSales(sales, sales.size());
        for (int k = 0; k < records.size(); k++) {
            String expected = expectations.get(k);
            Sale sale = parsed.get(k);
            String actual;
            boolean ok;
            if (sale == null) {
                String[] parts = expected.split("\\|", 2);
                expected = parts[0];
                actual = "ERROR:" + parts[1];
                ok = expected.startsWith("ERROR:") && actual.contains(expected.substring("ERROR:".length()));
            } else {
                int place = top.indexOf(sale);
                actual = place < 0 ? "SKIP" : "TOP:" + (place + 1);
                ok = actual.equals(expected);
            }
            report("data/" + (k + 1) + " (" + records.get(k) + ")", ok, "ожидалось " + expected + ", получено " + actual);
        }

        System.out.println("Итог sample.csv: продаж " + sales.size()
                + ", topSales(50000, 3) = " + ids(SERVICE.topSales(sales, 3))
                + ", maxSale = " + SERVICE.maxSale(sales).map(Sale::id).orElse("нет"));
        System.out.println("  totalsByManager = " + new TreeMap<>(SERVICE.totalsByManager(sales)));
        System.out.println("  averageByRegion(Moscow) = " + SERVICE.averageByRegion(sales, "Moscow")
                + ", topSalesByRegion(Moscow, 2) = " + ids(SERVICE.topSalesByRegion(sales, "Moscow", 2)));
        return sales;
    }

    // "id;manager;region;amount" → Sale; amount — число больше 0, пробелы по краям полей запрещены
    private static Sale parseSale(String[] parts) {
        if (parts.length != 4) {
            throw new IllegalArgumentException("ожидается 4 поля, получено " + parts.length);
        }
        String[] names = {"id", "manager", "region", "amount"};
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty()) {
                throw new IllegalArgumentException("поле " + names[i] + " пустое");
            }
            if (!parts[i].equals(parts[i].strip())) {
                throw new IllegalArgumentException("поле " + names[i] + " содержит пробелы по краям");
            }
        }
        double amount;
        try {
            amount = Double.parseDouble(parts[3]);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("amount не число: \"" + parts[3] + "\"");
        }
        if (!(amount > 0) || Double.isInfinite(amount)) {
            throw new IllegalArgumentException("amount должен быть > 0, получено " + parts[3]);
        }
        return new Sale(parts[0], parts[1], parts[2], amount);
    }

    // ---------- Режим 3: интерактивный ввод ----------

    private static void runInteractive(List<Sale> loaded) {
        // В окне консоли — её кодировка, при перенаправленном вводе — UTF-8
        Console console = System.console();
        Charset cs = console != null && console.isTerminal() ? console.charset() : StandardCharsets.UTF_8;
        Scanner sc = new Scanner(System.in, cs);
        List<Sale> sales = new ArrayList<>(loaded);

        System.out.println();
        System.out.println("Интерактивный режим: к " + sales.size() + " продажам из sample.csv добавляются введённые.");
        System.out.println("Введите продажу: id;manager;region;amount (или через пробел, если в полях нет пробелов). Выход — exit или пустая строка");
        while (true) {
            System.out.print("> ");
            if (!sc.hasNextLine()) {
                break;
            }
            String line = sc.nextLine().strip();
            if (line.isEmpty() || line.equals("exit")) {
                break;
            }
            Sale sale;
            try {
                sale = parseSale(line.contains(";") ? line.split(";", -1) : line.split("\\s+"));
            } catch (IllegalArgumentException e) {
                System.out.println("Ошибка: " + e.getMessage());
                continue;
            }
            sales.add(sale);
            List<Sale> top = SERVICE.topSales(sales, sales.size());
            int place = top.indexOf(sale);
            System.out.println("Добавлено: " + sale);
            System.out.println("  место в topSales (порог 50000): "
                    + (place < 0 ? "не входит, сумма ниже порога" : (place + 1) + " из " + top.size()));
            System.out.println("  topSales(50000, 3): " + ids(SERVICE.topSales(sales, 3)));
            System.out.println("  maxSale: " + SERVICE.maxSale(sales).map(Sale::id).orElse("нет"));
            System.out.println("  сумма менеджера " + sale.manager() + ": " + SERVICE.totalsByManager(sales).get(sale.manager()));
            System.out.println("  averageByRegion(" + sale.region() + "): " + SERVICE.averageByRegion(sales, sale.region()));
            System.out.println("  topSalesByRegion(" + sale.region() + ", 3): " + ids(SERVICE.topSalesByRegion(sales, sale.region(), 3)));
        }
    }

    // ---------- Помощники проверок ----------

    private static void expect(String name, boolean ok, String actual) {
        report(name, ok, "получено " + actual);
    }

    private static void expectNumber(String name, double expected, double actual) {
        report(name, Math.abs(actual - expected) < EPS, "ожидалось " + expected + ", получено " + actual);
    }

    private static void unexpected(String name, RuntimeException e) {
        report(name, false, "неожиданное исключение " + e);
    }

    private static void noError(String name) {
        report(name, false, "ожидалось IllegalArgumentException");
    }

    private static void checkMessage(String name, IllegalArgumentException e, String expectedPart) {
        boolean ok = e.getMessage() != null && e.getMessage().contains(expectedPart);
        report(name, ok, "ожидалось сообщение с \"" + expectedPart + "\", получено \"" + e.getMessage() + "\"");
    }

    private static void report(String name, boolean ok, String reason) {
        if (ok) {
            passed++;
            System.out.println("PASS " + name);
        } else {
            failed++;
            System.out.println("FAIL " + name + ": " + reason);
        }
    }
}
