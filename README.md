# AXEL 2.0.0 — сайт и лаунчер (при поддержке Bust MC)

Minecraft **1.21.1** • NeoForge **21.1.268** • 66 модов • Владелец: **Васильев Леонель Алексеевич**.
Проект не принадлежит Mojang AB.

## Структура репозитория
- `axel-website/` — сайт проекта, личный кабинет (скин/плащ), заявка с живым чатом, гайд со скриншотами, каталог 66 модов, техподдержка, админка и Supabase backend (`supabase/schema.sql`).
- `axel-launcher/` — десктоп-лаунчер на **Java 21 + JavaFX 21 + Gradle** (Modrinth-style UI, снегопад, вшитый `Axel-2.0.0.mrpack`, шейдер `Sildur's Vibrant Lite`, скин/плащ, Supabase REST клиент) + исходник установщика `installer/SetupInstaller.cs`.

## Быстрый старт
- Сайт: открой `axel-website/index.html` (для облака см. `axel-website/SUPABASE_SETUP.md`).
- Лаунчер:
  ```powershell
  cd axel-launcher
  gradle run
  ```
- Готовый `.exe` установщик (`AXEL-Launcher-Setup.exe`, ~42.5 МБ) лучше прикреплять в **GitHub Releases**.
