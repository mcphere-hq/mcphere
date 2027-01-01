# Запуск MCPHere

Скачайте и распакуйте [исходники v0.3.0](https://github.com/mcphere-hq/mcphere/releases/tag/v0.3.0). Перед обновлением с 0.2.0 [сделайте резервную копию PostgreSQL](https://github.com/mcphere-hq/mcphere/blob/v0.3.0/docs/releases/v0.3.0.md#upgrade-from-v020).

Локальный каталог помогает сравнить права до подключения сервера. Для первого знакомства достаточно учебных данных, Bash и JDK 21. Выполните команды из корня проекта.

```sh
bash scripts/build-demo.sh
java -jar dist/mcphere-demo.jar
```

Откройте [каталог](http://127.0.0.1:8080/). В демо пять серверов и шесть профилей. Перед запуском Compose на том же порту остановите демо через Ctrl+C.

## Сохранение данных

Для установки с PostgreSQL нужны Docker Compose, BuildKit, OpenSSL и curl. При первом запуске загрузятся образы и зависимости.

```sh
bash scripts/start.sh
docker compose ps
```

Храните созданный файл .env в защищённом месте. Команда `docker compose down` останавливает сервисы с сохранением тома. Оставьте доступ только с локального компьютера.
