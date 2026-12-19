# Облачная сборка с телефона (GitHub Actions)

1. Создайте репозиторий на https://github.com/new (например, `DecepticonMobileLite`).
2. Распакуйте архив проекта и загрузите **содержимое папки** `DecepticonMobileLite` в корень репозитория. В корне должны лежать `settings.gradle`, `build.gradle`, `gradle.properties` и папка `app`.
3. Убедитесь, что папка `.github/workflows` с файлом `android.yml` тоже загружена.
4. На GitHub откройте репозиторий → **Actions** → workflow **Build Decepticon Mobile APK** → **Run workflow** (или дождитесь сборки после загрузки файлов).
5. Когда появится зелёная галочка, откройте завершённый запуск → раздел **Artifacts** → `DecepticonMobileLite-debug` → скачайте ZIP.
6. На телефоне откройте ZIP в «Загрузках» и извлеките `app-debug.apk`. Нажмите APK и разрешите установку из этого источника, если Android спросит.

Сборка создаёт отладочный APK. Он подходит для установки и тестирования; это не подписанный релиз для публикации в Google Play.
