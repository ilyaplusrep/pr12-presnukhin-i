# Практическая работа №12: Stream API, Comparator, Optional и функциональная обработка коллекций

Преснухин Илья, ЭФБО-12-25, вариант 16.

Аналитика по списку продаж `Sale` через Stream API: топ-N продаж, максимальная продажа, суммы по менеджерам, средняя сумма по региону. Исходный список не меняется, а каждый метод возвращает новую коллекцию или значение, собранные терминальной операцией. Правила R1–R5 и решения по варианту описаны в [DECISIONS.md](DECISIONS.md), отчёт лежит в [REPORT.docx](REPORT.docx).

Пакет `ru.edu.pr09` сохранён по требованию задания (исторический номер).

| Метод | Цепочка | Правило |
|---|---|---|
| `topSales(sales, min, limit)` | filter(amount >= min) → sorted(BY_AMOUNT_DESC) → limit → collect | R1, R3, R5 |
| `maxSale(sales)` | max(comparingDouble(Sale::amount)) → `Optional<Sale>` | R2 |
| `totalsByManager(sales)` | collect(groupingBy(Sale::manager, summingDouble(Sale::amount))) | R4 |
| `averageByRegion(sales, region)` | filter(region) → mapToDouble → average → orElse(0.0) | R1, R5 |
| `topSales(sales, limit)` (вариант 16, А) | topSales с порогом `LARGE_DEAL_THRESHOLD = 50000` | R1, R3 |
| `topSalesByRegion(sales, region, limit)` (вариант 16, Б) | filter(region) → sorted(BY_AMOUNT_DESC) → limit → collect | R1, R3, R5 |

`BY_AMOUNT_DESC = Comparator.comparingDouble(Sale::amount).reversed().thenComparing(Sale::manager)`: сначала по сумме по убыванию, при равной сумме — по менеджеру по возрастанию.

## Вариант 16

- Часть А: базовый порог крупной сделки 50000 зафиксирован как эталонное поведение `topSales`. Это константа `LARGE_DEAL_THRESHOLD` и перегрузка `topSales(sales, limit)`. Граница включается.
- Часть Б: `topSalesByRegion(List<Sale> sales, String region, int limit)` возвращает не более `limit` продаж региона по убыванию суммы. Для региона без продаж возвращается пустой список.

## Структура

```
src/ru/edu/pr09/
  Sale.java                    record продажи (готов)
  SalesAnalyticsService.java   4 метода каркаса + вариант 16
  SelfCheck.java               unit-проверки, data-driven по sample.csv, интерактивный режим
data/sample.csv                id;manager;region;amount;expected
diagrams/                      activity.dot/.png, class.dot/.png
```

## Сборка и запуск (Java 21+, без Maven)

Windows:
```
run_selfcheck.bat       проверки
run_interactive.bat     проверки, затем ввод продаж с консоли
```

Вручную:
```bash
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out ru.edu.pr09.SelfCheck                 # проверки
java -cp out ru.edu.pr09.SelfCheck --interactive   # + интерактивный режим (можно -i)
```

В интерактивном режиме продажа вводится как `id;manager;region;amount`, например `S-01;Иванов;Москва;50000`. Если в полях нет пробелов, можно через пробел. Продажа добавляется к данным из sample.csv, после чего печатаются её место в топе, `topSales`, `maxSale`, сумма менеджера, среднее и топ по её региону. Выход — `exit` или пустая строка.

`expected` в sample.csv: `TOP:<место>` — место продажи в `topSales` по порогу 50000 без ограничения количества; `SKIP` — сумма ниже порога; `ERROR:<фрагмент>` — строка не превращается в `Sale`.
