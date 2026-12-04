# Connected Textures (формат OptiFine) для Cleanroom / Forge 1.12.2

Мод читает правила `assets/<ns>/mcpatcher/ctm/**/*.properties` (и `optifine/ctm`) из активных ресурспаков и модов
и подменяет текстуры граней блоков **только указанных модов** (по умолчанию `miniaturia_mod`, `cocricotmod`).
OptiFine для этого не нужен. Нужен MixinBooter.

## Что поддержано (этап 1)
| Метод | Состояние |
|---|---|
| ctm (47 тайлов) | есть |
| ctm_compact (5 тайлов) | есть, 47 тайлов собираются из четвертей при загрузке |
| horizontal, vertical | есть |
| fixed, random (weights), repeat (width, height) | есть |
| matchTiles, matchBlocks (+ metadata), faces, connect=block/tile/material | есть |
| цепочки правил (`matchTiles=./файл.png`) | есть, глубина до 4 |
| overlay, top, biomes, heights, tintIndex, innerSeams, symmetry | пока нет |

Таблица тайлов выведена из тайлов набора и проверена: два независимых набора дали одинаковую таблицу, состояния
покрывают все 47 вариантов ровно по разу.

## Настройка
`config/connectedtex.cfg`: `modids` (какие моды получают соединяемые текстуры), `debug` (писать в лог, какие правила пропущены).

## Сборка
GitHub Actions: вкладка Actions, артефакт `connectedtex-jar`. Локально: `./gradlew build`.
Файлы `tools/*.java` это проверки чистой логики без Minecraft:
`javac -d out src/main/java/connectedtex/core/*.java tools/CoreCheck.java && java -cp out CoreCheck <папка ctm>`.

## Проверено / не проверено
Проверено: таблицы тайлов, разбор всех правил вашего пака, сборка композитов compact, геометрия осей.
**Не проверено в игре**: код слоя Minecraft (`client/`, `mixin/`) ни разу не компилировался и не запускался.
При ошибке сборки или вылете присылайте лог.
