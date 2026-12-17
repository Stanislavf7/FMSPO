# FMSPO — конвейер отбора кандидатов (холодный старт)

Учебный проект по курсу «Формальные методы спецификации программного обеспечения». Предметная задача: отбор кандидатов для рекомендательной выдачи в режиме холодного старта (каталог разбивается на области, по запросу просматриваются ближайшие области, затем применяется фильтрация, дедупликация, квота на область и ограничение бюджета).

Репозиторий содержит код и формальную модель, которые нарабатывались по лабораторным работам ЛР1–ЛР6.

## Структура

* `pom.xml` — Maven-сборка (Java 21, JUnit 5, JaCoCo, SpotBugs, PMD, jqwik, PIT).
* `src/main/java/ru/tulareu/fmspo/candidates/` — реализация конвейера:
  * `Item.java` — элемент каталога (id, вектор признаков, расстояние до запроса).
  * `ColdStartQuery.java` — параметры запроса (`probe`, `budget`, `quotaPerRegion`, чёрный список).
  * `Index.java` — разбиение каталога на области по ближайшему центру, выбор `probe` областей.
  * `CandidateSelector.java` — отбор: просмотр областей, фильтр запрещённых, дедупликация, квота, бюджет.
  * `PipelineTrace.java` — трасса шагов отбора (события и счётчики).
  * `Invariants.java` — проверки инвариантов/свойств (I1–I4, S1–S2) для индекса и результата.
  * `Lab4Experiment.java` — консольный прогон сценариев N/B/V с трассой.
  * `Demo.java` — небольшой демонстрационный запуск.
* `src/test/java/ru/tulareu/fmspo/candidates/` — тесты:
  * `Fixtures.java`, `ModelTraces.java` — общие тестовые данные и опорные трассы.
  * `*Test.java` — модульные/параметризованные тесты для индекса, запроса, селектора, трассы, инвариантов.
  * `CounterexampleTest.java`, `BrokenIndexes.java`, `DefectiveSelectors.java` — негативные/контрпримерные проверки.
  * `ReferenceSelector.java` — эталонная реализация для дифференциального сравнения.
  * `CandidateProperties.java` — property-based тесты (jqwik).
  * `Lab6Experiment.java` — запускаемый эксперимент для сравнения реализаций.
* `tla/` — формальная модель TLA+:
  * `CandidatePipeline.tla` — модель конвейера (состояния, Init/Next, инварианты/свойства).
  * `CandidatePipeline.cfg` — основная конфигурация TLC.
  * `BugQuota.cfg`, `BugSplit.cfg` — конфигурации для демонстрации контрпримеров.

## Что сделано по ЛР

* **ЛР1** — базовая реализация: модель данных, индекс областей, селектор кандидатов, демонстрационный запуск.
* **ЛР2** — правки по результатам статического анализа (SpotBugs/PMD/-Xlint), защитное копирование данных.
* **ЛР3** — формальная модель `CandidatePipeline` на TLA+, конфигурации TLC, сценарии с нарушениями для контрпримеров.
* **ЛР4** — трасса выполнения (`PipelineTrace`), проверки инвариантов в коде (`Invariants`), экспериментальный прогон.
* **ЛР5** — модульные и параметризованные тесты JUnit 5, отчёт покрытия JaCoCo.
* **ЛР6** — property-based тесты (jqwik), мутационное тестирование (PIT), дифференциальное сравнение с эталонной реализацией.

## Сборка и проверки

Требования: JDK 21, Maven.

```bash
# компиляция
mvn clean compile

# тесты + отчёт покрытия JaCoCo
mvn clean verify
# отчёт: target/site/jacoco/index.html

# статический анализ
mvn -DskipTests compile spotbugs:check
mvn -DskipTests pmd:check

# мутационное тестирование (PIT)
mvn -DskipTests test-compile org.pitest:pitest-maven:mutationCoverage
# отчёт: target/pit-reports/
```

Запуск демонстрации/эксперимента:

```bash
mvn -DskipTests compile exec:java -Dexec.mainClass=ru.tulareu.fmspo.candidates.Demo
mvn -DskipTests compile exec:java -Dexec.mainClass=ru.tulareu.fmspo.candidates.Lab4Experiment
mvn -DskipTests test-compile exec:java -Dexec.classpathScope=test -Dexec.mainClass=ru.tulareu.fmspo.candidates.Lab6Experiment
```

## Проверка модели TLA+

Модель проверяется TLC (TLA+ Toolbox или `tla2tools.jar`).

```bash
# пример запуска TLC из каталога tla
java -cp tla2tools.jar tlc2.TLC -config CandidatePipeline.cfg CandidatePipeline.tla
```

Конфигурации `BugQuota.cfg` и `BugSplit.cfg` используются для воспроизведения контрпримеров на намеренно нарушенных вариантах модели.
