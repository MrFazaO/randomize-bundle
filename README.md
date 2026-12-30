# Statistic Merge (Fabric 26.3, только клиент)

Нужны Fabric Loader и Fabric API.

## Сборка через GitHub (на компьютере ничего ставить не надо)
1. Создай репозиторий на github.com.
2. Распакуй архив и загрузи в репозиторий СОДЕРЖИМОЕ папки statisticmerge
   (Add file -> Upload files), включая папку .github.
3. Открой вкладку Actions, дождись зелёной галочки.
4. В этом запуске внизу скачай Artifacts; внутри лежит .jar. Положи его в mods.

Локально: нужна Java 25, команда `gradlew build`, результат в build/libs.

## Команды
/statistic new <id> "<название>"
/statistic addworld <id>
/statistic removeworld <id>
/statistic remove <id>   (повторить или нажать [Удалить])
/statistic rename <id> "<название>"
/statistic rename world "<название>"
/statistic rename world   (без названия: сброс)

ID пишется латиницей и цифрами, название любое.
