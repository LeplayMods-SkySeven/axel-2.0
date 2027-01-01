# Подключение Supabase к AXEL 2.0.0 (сайт + лаунчер)

За **3 минуты** переводит весь проект на настоящий облачный backend:
- реальная **регистрация и вход** между любыми компьютерами;
- загрузка **скинов и плащей** в облачный Storage (`cosmetics`);
- **заявки на сервер и живой чат** с мгновенным обновлением (**Supabase Realtime**);
- кнопка **«✓ Одобрить заявку»** в админке, которая **в реальном времени** меняет статус у игрока на его ПК;
- вход в **AXEL Launcher** напрямую под аккаунтом сайта (с подтягиванием ника, статуса заявки, скина и плаща!).

## Шаг 1. Создай бесплатный проект Supabase
1. Зайди на https://supabase.com → **Start your project** → создай новый проект.
2. Подожди ~1 минуту, пока поднимется база Postgres.

## Шаг 2. Примени схему базы данных
1. В левом меню открой **SQL Editor → New query**.
2. Скопируй всё содержимое файла [supabase/schema.sql](supabase/schema.sql) и нажми **Run**.
   *(Создадутся таблицы `profiles`, `applications`, `application_messages`, `support_tickets`, `clans`, строгие политики безопасности RLS, Storage-бакет `cosmetics` и Realtime.)*

## Шаг 3. Вставь 2 ключа в `supabase-config.js`
1. В Supabase перейди в **Project Settings → API**.
2. Скопируй **Project URL** и **anon public / publishable key**.
3. Вставь их в [supabase-config.js](supabase-config.js):
   ```js
   window.AXEL_SUPABASE = {
     url: 'https://ТВОЙ_ID.supabase.co',
     anonKey: 'ТВОЙ_ANON_KEY'
   };
   ```
   *(Важно: НИКОГДА не вставляй туда `service_role` ключ! Только `anon` / `publishable`.)*

## Шаг 4. Сделай себя администратором
1. Зарегистрируйся на своём сайте под почтой `leonelvasilev@gmail.com`.
2. Выполни в **SQL Editor** одну строчку:
   ```sql
   update public.profiles set role = 'admin' where lower(email) = 'leonelvasilev@gmail.com';
   ```
3. Готово! После этого твой аккаунт получает права админа на сервере (даже в RLS на уровне базы Postgres — никто другой не сможет одобрять заявки или читать чужие переписки).

## Шаг 5. Подключи лаунчер
В **AXEL Launcher → Настройки** заполни поля:
- **Supabase URL**: `https://ТВОЙ_ID.supabase.co`
- **Supabase Anon Key**: твой публичный ключ

После этого на экране входа в лаунчер заработает **прямой облачный вход по Email + паролю** с сайта (со скачиванием скина, плаща и статуса заявки прямо из облака!).

*(Совет по email-подтверждению: для тестов на старте в Supabase можно временно выключить **Authentication → Providers → Email → Confirm email**, чтобы новые игроки сразу попадали в кабинет.)*
