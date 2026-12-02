# Smart Blind Controller — лабораторна №7

Варіант 19. Застосунок моделює кут падіння світла за нахилом телефона. Dashboard показує результат локальної моделі TFLite, останні записи Room і стан синхронізації та Mock BLE.

Файл моделі `.tflite` виконується локально через Interpreter API у LiteRT.

## Структура

- `domain` містить моделі, інтерфейси, фільтр сенсора, розрахунок кута, логіку тривоги та політику запису.
- `data` містить Room, Android-сенсор і актуатори, Mock BLE, TFLite та хмарні клієнти.
- `presentation` містить окремі MVI-пакети `monitor` і `analytics`. Компоненти Compose та їхні Preview розташовані в підпакетах `components`.
- `di/AppModule.kt` реєструє залежності та ViewModel у Koin.

Поріг від 5 до 85° набуває чинності після натискання «Зберегти поріг». Поле приймає крапку або кому як десятковий роздільник. Тривога активується один раз при вході в критичний стан. Критичний кут або ML-аномалія відкриває жалюзі на 100% і запускає вібрацію та команду підключеному Mock BLE. Ручний режим має пріоритет над автоматичним відкриттям.

## Збірка та тести

```powershell
.\gradlew.bat :app:assembleDebug :app:createDebugUnitTestCoverageReport :app:bundleRelease
.\tools\sign_release.ps1 -Jdk 'ПОВНИЙ_ШЛЯХ_ДО_JDK'
```

Звіт покриття відкривається у `app/build/reports/coverage/test/debug/index.html`. Скрипт перевіряє підпис і записує `app/build/outputs/bundle/release/app-release-signed.aab`. Окремий навчальний ключ зберігається у `.signing`, пароль захищено Windows DPAPI для поточного користувача.

## Firebase

Для живої бази зареєструй пакет `com.example.lr_1` у Firebase, увімкни **Anonymous** у Firebase Auth та розгорни правила з `database.rules.json`. Помісти `google-services.json` у `app`. Якщо у файлі відсутнє `project_info.firebase_url`, додай `FIREBASE_DATABASE_URL=https://...` у `local.properties`. За відсутності Firebase-конфігурації використовується попередній REST endpoint.

Звіти потрапляють у `reports/{uid}/{timestamp}-{id}`. Room зберігає локальний запис до підтвердження хмарного запису. Команду для конкретної анонімної сесії можна задати в консолі за шляхом `commands/{uid}/19`, наприклад об’єктом `{"command":"SET_OPENING|50"}`.

Для відтворюваної локальної перевірки з Android Emulator:

```powershell
firebase emulators:start --project demo-smart-blind --only auth,database
```

В іншому терміналі:

```powershell
.\gradlew.bat :app:assembleDebug '-PFIREBASE_EMULATOR_HOST=10.0.2.2'
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell pm grant com.example.lr_1 android.permission.ACCESS_LOCAL_NETWORK
```

Локальна Realtime Database доступна у Firebase Emulator UI за адресою `http://127.0.0.1:4000/database`. Команда `pm grant` потрібна на Android 17 або новішому. Дозвіл на локальну мережу, конфігурація адреси емулятора та розширене логування доступні в debug.
