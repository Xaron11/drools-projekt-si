# Projekt Drools - SI: How to choose a bottle of wine

System ekspercki, który w dialogu z użytkownikiem dobiera wino (na podstawie schematu Wine Folly, `docs/How to Choose A Bottle of Wine.jpg`).

Drools Runtime 7.46.0.Final, JDK 11, JavaFX 17. Projekt Maven dla Eclipse 2021-09 - 2023-09.

Reguły są w `src/main/resources/pl/put/si/wine/rules/` (`model.drl`, `questions.drl`, `recommendations.drl`), a treść pytań i odpowiedzi w `src/main/resources/i18n/messages.properties`.

## Windows + Eclipse

Wymagany JDK 11 w *Window > Preferences > Java > Installed JREs*. Wtyczka Drools nie jest potrzebna.

Biblioteki (Drools 7.46.0.Final, JavaFX 17.0.21, SLF4J 1.7.36) maven (m2e) pobiera z Maven Central przy imporcie, więc potrzebny jest internet. JavaFX 17 można też pobrać ręcznie: https://gluonhq.com/products/javafx/

1. *File > Import > Maven > Existing Maven Projects* i wskaż katalog z `pom.xml`.
2. Uruchomienie: prawy klik na `Main.launch` > *Run As > Main*.
