# Практическая работа № 4

Kotlin/JVM 2.0.21, JDK 21, Gradle Wrapper 8.13. Проект открывается в IntelliJ IDEA как Gradle-проект. Для построения рисунков используется Java2D из JDK. Apache Commons Math 3.6.1 используется для сравнения с методом наименьших квадратов, Gradle получает зависимость из Maven Central.

Выберите JDK 21 как Gradle JVM в IDEA или укажите путь к нему в JAVA_HOME в Windows. Из папки проекта запустите в PowerShell:

```powershell
.\gradlew.bat run
```

При запуске используются данные варианта 6 (z = 27, g = 9) из `Variant.kt`. Задача `run` сохраняет в `out` текстовый протокол, CSV всех траекторий и три рисунка в PNG.
