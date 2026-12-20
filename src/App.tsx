import {CheckCircle2, Download, FolderGit2, ShieldCheck, Smartphone, Swords, Wrench} from 'lucide-react';

const SKINS = [
  {name: 'Рыцарь', price: 0, main: '#3B82F6', dark: '#1E40AF', light: '#93C5FD'},
  {name: 'Демон', price: 150, main: '#EF4444', dark: '#7F1D1D', light: '#FCA5A5'},
  {name: 'Лучник', price: 300, main: '#22C55E', dark: '#14532D', light: '#86EFAC'},
  {name: 'Маг', price: 500, main: '#A855F7', dark: '#581C87', light: '#D8B4FE'},
  {name: 'Варвар', price: 800, main: '#F97316', dark: '#7C2D12', light: '#FDBA74'},
  {name: 'Паладин', price: 1200, main: '#EAB308', dark: '#713F12', light: '#FDE047'},
  {name: 'Ледяной', price: 1800, main: '#06B6D4', dark: '#164E63', light: '#67E8F9'},
  {name: 'Неон', price: 2500, main: '#EC4899', dark: '#831843', light: '#F9A8D4'},
];

const WEAPONS = [
  {name: 'Кулаки', dmg: 10, cooldown: 16, range: 26, price: 0, gun: false},
  {name: 'Нож', dmg: 18, cooldown: 14, range: 30, price: 100, gun: false},
  {name: 'Меч', dmg: 30, cooldown: 18, range: 38, price: 300, gun: false},
  {name: 'Пистолет', dmg: 45, cooldown: 22, range: 120, price: 700, gun: true},
  {name: 'Коса', dmg: 60, cooldown: 20, range: 44, price: 1200, gun: false},
  {name: 'Автомат', dmg: 35, cooldown: 7, range: 130, price: 2500, gun: true},
];

const FIXES = [
  'Game.java: устранена ошибка компиляции getWidth()/getHeight(), добавлено масштабирование экрана и мультитач-отпускание кнопки атаки.',
  'Sprites.java: добавлен альфа-канал 0xFF для всех 8 скинов игрока (раньше персонаж был полностью прозрачным).',
  'Game.java: исправлен вылет NullPointerException при открытии магазинов скинов и оружия до начала забега.',
  'Entity.java: добавлено повышение уровня, звук взрыва и тряска экрана при убийстве врагов пулями.',
  'Audio.java: потокобезопасная запись в AudioTrack и запуск SFX без зависаний игрового цикла.',
  'MainActivity.java и Dungeon.java: переход на AppCompatActivity, сохранение монет при выходе/смерти и защита генерации комнат.',
];

export default function App() {
  return (
    <div className="min-h-screen bg-[#0a0c18] text-slate-100 selection:bg-yellow-300/30 selection:text-yellow-200">
      <div className="mx-auto max-w-5xl px-6 py-12">
        <header className="mb-12 flex flex-col gap-4 border-b border-slate-800 pb-8 md:flex-row md:items-end md:justify-between">
          <div>
            <p className="mb-2 text-xs font-semibold tracking-[0.2em] text-blue-400 uppercase">
              Android (Java) · SDK 34 · Gradle 8.4
            </p>
            <h1 className="text-4xl font-extrabold tracking-tight text-white md:text-5xl">
              NEON <span className="text-blue-400">DUNGEON</span> v2.0
            </h1>
            <p className="mt-3 max-w-2xl text-sm leading-relaxed text-slate-400">
              Все ваши исходники собраны в готовый Android-проект в папке <code className="rounded bg-slate-800 px-1.5 py-0.5 text-slate-200">android/</code> с исправленными ошибками и настроенной автосборкой APK через GitHub Actions.
            </p>
          </div>
          <div className="flex items-center gap-2 rounded-lg border border-yellow-400/30 bg-yellow-400/10 px-4 py-2.5 text-xs font-semibold text-yellow-300">
            <Smartphone className="h-4 w-4 shrink-0" />
            <span>NeonDungeon-debug.apk (Android 7.0+)</span>
          </div>
        </header>

        <section className="mb-12 grid gap-4 md:grid-cols-3">
          <div className="rounded-xl border border-slate-800 bg-slate-900/70 p-6">
            <div className="mb-4 flex h-10 w-10 items-center justify-center rounded-lg bg-blue-500/15 text-blue-400">
              <FolderGit2 className="h-5 w-5" />
            </div>
            <h2 className="mb-1.5 text-base font-bold text-white">1. Отправьте в GitHub</h2>
            <p className="text-sm leading-relaxed text-slate-400">
              Нажмите кнопку GitHub в чате (или в верхней панели AI Studio) и выполните push в свой репозиторий.
            </p>
          </div>

          <div className="rounded-xl border border-slate-800 bg-slate-900/70 p-6">
            <div className="mb-4 flex h-10 w-10 items-center justify-center rounded-lg bg-amber-500/15 text-amber-300">
              <Wrench className="h-5 w-5" />
            </div>
            <h2 className="mb-1.5 text-base font-bold text-white">2. Дождитесь сборки</h2>
            <p className="text-sm leading-relaxed text-slate-400">
              GitHub Actions автоматически запустит <span className="text-slate-200">Build Android APK</span> и соберёт файл примерно за 2 минуты.
            </p>
          </div>

          <div className="rounded-xl border border-slate-800 bg-slate-900/70 p-6">
            <div className="mb-4 flex h-10 w-10 items-center justify-center rounded-lg bg-emerald-500/15 text-emerald-400">
              <Download className="h-5 w-5" />
            </div>
            <h2 className="mb-1.5 text-base font-bold text-white">3. Скачайте APK</h2>
            <p className="text-sm leading-relaxed text-slate-400">
              Прямая ссылка появится в разделе <span className="text-slate-200">Releases → latest</span> и в артефактах запуска <span className="text-slate-200">Actions</span>.
            </p>
          </div>
        </section>

        <section className="mb-12 rounded-xl border border-slate-800 bg-slate-900/60 p-6">
          <div className="mb-4 flex items-center gap-2">
            <ShieldCheck className="h-5 w-5 text-emerald-400" />
            <h2 className="text-lg font-bold text-white">Исправления перед сборкой</h2>
          </div>
          <ul className="grid gap-3 md:grid-cols-2">
            {FIXES.map((fix) => (
              <li key={fix} className="flex items-start gap-2.5 text-sm leading-relaxed text-slate-300">
                <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-400" />
                <span>{fix}</span>
              </li>
            ))}
          </ul>
        </section>

        <div className="grid gap-6 lg:grid-cols-2">
          <section className="rounded-xl border border-slate-800 bg-slate-900/60 p-6">
            <div className="mb-4 flex items-center gap-2">
              <Swords className="h-5 w-5 text-yellow-300" />
              <h2 className="text-lg font-bold text-white">Оружейная (6 видов)</h2>
            </div>
            <div className="space-y-2.5">
              {WEAPONS.map((w) => (
                <div
                  key={w.name}
                  className="flex items-center justify-between rounded-lg border border-slate-800 bg-slate-950/60 px-4 py-3"
                >
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-semibold text-white">{w.name}</span>
                      {w.gun && (
                        <span className="rounded bg-blue-500/20 px-1.5 py-0.5 text-[11px] font-medium text-blue-300">
                          огонь
                        </span>
                      )}
                    </div>
                    <p className="mt-0.5 text-xs text-slate-400">
                      Урон {w.dmg} · Скор. {(Math.round(600 / w.cooldown) / 10).toFixed(1)}/с · Дальн. {w.range}
                    </p>
                  </div>
                  <span className="text-sm font-bold text-yellow-300">
                    {w.price === 0 ? 'Бесплатно' : `${w.price} мон.`}
                  </span>
                </div>
              ))}
            </div>
          </section>

          <section className="rounded-xl border border-slate-800 bg-slate-900/60 p-6">
            <h2 className="mb-4 text-lg font-bold text-white">Скины (8 видов)</h2>
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4 lg:grid-cols-2">
              {SKINS.map((s) => (
                <div
                  key={s.name}
                  className="flex items-center gap-3 rounded-lg border border-slate-800 bg-slate-950/60 p-3"
                >
                  <div
                    className="h-9 w-9 shrink-0 rounded-md border"
                    style={{
                      background: `linear-gradient(135deg, ${s.light} 0%, ${s.main} 50%, ${s.dark} 100%)`,
                      borderColor: s.light,
                    }}
                  />
                  <div className="min-w-0">
                    <div className="truncate text-sm font-semibold text-white">{s.name}</div>
                    <div className="text-xs text-yellow-300">
                      {s.price === 0 ? 'Открыт' : `${s.price} мон.`}
                    </div>
                  </div>
                </div>
              ))}
            </div>
          </section>
        </div>
      </div>
    </div>
  );
}
