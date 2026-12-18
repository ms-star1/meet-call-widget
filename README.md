# Meet Call Widget

Eine schlanke Android-App (ab Android 8.0 / API 26), mit der du beliebige Kontakte als **Homescreen-Widget** hinzufügen kannst. Ein einziger Tipp auf das Widget startet direkt einen **Google Meet Video- oder Audioanruf** mit dem ausgewählten Kontakt.

## Features

- **Direktes Widget-Hinzufügen aus der App**: Kontakt antippen → Video- oder Audioanruf wählen → per Klick direkt auf dem Homescreen anheften (`requestPinAppWidget`).
- **Standard-Homescreen-Widget**: Alternativ wie gewohnt über *Homescreen gedrückt halten → Widgets → „Google Meet Kontakt“* hinzufügen und jederzeit neu konfigurieren.
- **Video- oder Audioanruf pro Widget wählbar**: Jedes Widget zeigt am Kontaktfoto sofort über das grüne Kamera-Badge (Video) oder blaue Hörer-Badge (Audio) an, welcher Anruftyp gestartet wird.
- **Kontakt-Suche & Google-Meet-Filter**: Kontakte blitzschnell durchsuchen oder direkt nach Kontakten mit hinterlegtem Google-Meet-Eintrag filtern.
- **Test-Anruf direkt in der App**: Vor dem Hinzufügen kannst du den Direktanruf direkt ausprobieren.
- **100 % lokal & datenschutzfreundlich**: Keine Internet-Berechtigung, kein Tracking – alle Kontakt- und Widget-Daten bleiben ausschließlich auf deinem Gerät.

## APK herunterladen & installieren

Die fertige, signierte Android-APK findest du direkt unter [**Releases**](https://github.com/ms-star1/meet-call-widget/releases/latest):

1. Lade `MeetCallWidget-v1.0.0.apk` auf dein Android-Smartphone herunter.
2. Öffne die Datei und erlaube ggf. die Installation aus dieser Quelle.
3. Öffne **Meet Call Widget**, erlaube den Kontakte-Zugriff, tippe auf einen Kontakt und wähle **„Auf Homescreen hinzufügen“**.

## Wie der Google-Meet-Direktanruf funktioniert

Beim Tipp auf das Widget nutzt die App eine mehrstufige Strategie für maximale Kompatibilität mit Google Meet (`com.google.android.apps.tachyon`):

1. **Nativ über Android ContactsContract**: Sucht den zugehörigen Google-Meet-Kontaktdatensatz (`vnd.android.cursor.item/com.google.android.apps.tachyon.phone` bzw. `.audio`) und startet exakt denselben `ACTION_VIEW`-Intent wie die Google-Kontakte-App.
2. **Direkter Meet-Call-Intent**: Falls noch kein Meet-Eintrag im Kontakt synchronisiert ist, wird `com.google.android.apps.tachyon.action.CALL` mit der Rufnummer (`tel:`) und dem Flag `IS_AUDIO_ONLY` gestartet.
3. **Fallback**: Startet die Meet-Aktivität über den Telefon-Datensatz oder öffnet Google Meet direkt.

## Selbst bauen

```bash
gradle assembleRelease
```

Automatische Builds & Releases laufen über GitHub Actions (`.github/workflows/build-apk.yml`).
