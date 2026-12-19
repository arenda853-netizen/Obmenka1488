# Neon Dungeon

Рогалик-подземелье. Две версии в одном репозитории:

- **Android** (корень проекта, папка `app/`) — сенсорное управление, APK собирается GitHub Actions.
- **Desktop** (`desktop/`) — исходная Java Swing версия (`desktop/README.txt`).

## Скачать APK

https://github.com/arenda853-netizen/obmenka1488/releases/download/latest/NeonDungeon.apk

(APK debug-подписанный: при установке разрешите «установку из неизвестных источников».)

## Управление на Android
Левая половина экрана — джойстик, **АТАКА** и **ЗЕЛЬЕ** — кнопки справа, `||` — пауза.

## Сборка вручную
`gradle assembleDebug` (JDK 17, Android SDK 34) → `app/build/outputs/apk/debug/app-debug.apk`
