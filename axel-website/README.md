# AXEL 2.0.0 — сайт и лаунчер (при поддержке Bust MC)

## Что нового
- **Единый установщик `AXEL-Launcher-Setup.exe` (42.5 МБ)** — полностью устраняет ошибку `Error opening app\AXEL-Launcher.cfg`. Ставится в `%LOCALAPPDATA%\Programs\AXEL-Launcher` без прав администратора, создаёт ярлыки на рабочем столе и в меню «Пуск», содержит встроенную Java 21, `Axel 2.0.0.mrpack` (66 модов) и шейдер **Sildur's Vibrant Lite** (включён по умолчанию).
- **Регистрация в стиле Avilix** на сайте + **Личный кабинет** с загрузкой своего **скина (PNG 64×64 / 64×32, Classic/Slim)** и **плаща (PNG 64×32 / HD 2:1)** с живым пиксельным 2D-превью и экспортом PNG.
- **4-шаговый онбординг**, плавные анимации появления при скролле, плашка **«При поддержке Bust MC»**.
- **Техподдержка** (`leonelvasilev@gmail.com` через FormSubmit + fallback `mailto:`) и локальный режим админа.

## Как сделать публичную ссылку на `AXEL-Launcher-Setup.exe`
Локально кнопка скачивания уже работает по пути `downloads/AXEL-Launcher-Setup.exe` (файл лежит рядом в папке сайта).
Для публичного интернета (бесплатно и быстро):
1. Открой свой репозиторий на GitHub → **Releases** → **Create a new release**.
2. Прикрепи файл `AXEL-Launcher-Setup.exe` (42.5 МБ — спокойно влезает в лимит GitHub Releases 2 ГБ).
3. Нажми **Publish release** и скопируй прямую ссылку вида:
   `https://github.com/ilya200000/bust-launcher-fra/releases/latest/download/AXEL-Launcher-Setup.exe`
4. В [index.html](index.html) замени одну строку:
   ```js
   const LAUNCHER_SETUP_URL = 'downloads/AXEL-Launcher-Setup.exe';
   ```
   на твою GitHub Releases ссылку!

## Важно про аккаунты (демо-режим)
В статическом `index.html` аккаунты, солёные SHA-256 хеши паролей, скины и плащи хранятся в `localStorage` текущего браузера. Для публичного сервиса с общей базой аккаунтов подключи backend (например, Supabase / Authlib-injector / собственный API).
