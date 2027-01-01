Muse to Beat wandelt eine MuseScore-Datei (`.mscz`) in eine BeatCoach-Datei (`.beatcoach`) um. Die Desktop-Anwendung kann Audiodateien und Dokumente aus ausgewählten Ordnern in das Ergebnis übernehmen.

### Anwendung verwenden

1. Starte die Anwendung wie unter [Desktop-Anwendung starten](#desktop-anwendung-starten) beschrieben.
2. Lade eine `.mscz`-Datei über **MSCZ Datei auswählen** oder per Drag-and-drop in das erste Feld. Nach erfolgreichem Import zeigt die Anwendung den Titel und die Stückteile an.
3. Optional: Wähle einen Audio-Ordner über **Audio Ordner auswählen** oder ziehe ihn in das Audio-Feld. Beim Laden der MSCZ-Datei erkennt die Anwendung `EXPORT/_Audios` oder `EXPORT/_Audio` automatisch, sofern einer dieser Ordner vorhanden ist.
4. Optional: Wähle einen Dokumente-Ordner über **Dokumente Ordner auswählen** oder ziehe ihn in das Dokumente-Feld. Der Ordner `EXPORT` wird beim Import automatisch als Dokumente-Ordner verwendet, falls vorhanden.
5. Prüfe die angezeigten Audio- und Dokumentdateien und klicke auf **Speichern**. Die `.beatcoach`-Datei wird im selben Ordner wie die MSCZ-Datei abgelegt; anschließend öffnet sich dieser Ordner.

Über **Auswahl zurücksetzen** kannst du die jeweilige Datei- oder Ordnerauswahl unabhängig von den anderen Feldern zurücksetzen. Automatisch erkannte Audio- und Dokumente-Ordner sind optional und lassen sich manuell ersetzen. Eine kurze Anleitung ist auch direkt in der Anwendung über die Fragezeichen-Schaltfläche oben rechts im Header erreichbar.

### Desktop-Anwendung starten

Starte die Entwicklungs-Version über die Run-Konfiguration in deiner IDE oder direkt im Terminal:

- macOS/Linux
  ```shell
  ./gradlew :composeApp:run
  ```
- Windows
  ```shell
  .\gradlew.bat :composeApp:run
  ```

### GitHub Release erstellen

Starte im Projektverzeichnis das Release-Skript:

```shell
./release.sh
```

Das Skript zeigt die höchste gültige Versionsnummer auf dem konfigurierten Push-Ziel an oder weist ausdrücklich darauf hin, wenn es dort noch keine gibt. Gib anschließend die neue Version im Format `MAJOR.MINOR.PATCH` ein (zum Beispiel `1.2.3`); alternativ kannst du sie direkt übergeben, etwa `./release.sh 1.2.3`. Nach deiner Bestätigung wird ein annotierter Tag erstellt und ausschließlich dieser Tag gepusht. Schlägt der Push fehl, bleibt der lokale Tag erhalten und kann nach Behebung des Fehlers erneut gepusht werden.

Das Skript benötigt Bash und Git, ein sauberes Arbeitsverzeichnis sowie genau ein eindeutig konfiguriertes Push-Ziel. Es überschreibt keine bereits existierenden Tags. Die Versionskomponenten müssen für Windows-MSI `MAJOR` und `MINOR` höchstens `255` sowie `PATCH` höchstens `65535` sein; führende Nullen sind nicht erlaubt.

GitHub Actions führt die JVM-Tests aus und baut anschließend native Installer für macOS (Apple Silicon und Intel), Windows (x64) und Linux (x64). Nach erfolgreichen Builds werden die `.dmg`-, `.msi`- und `.deb`-Dateien als Assets eines GitHub Releases veröffentlicht.

Die Installer werden derzeit nicht signiert oder notarisiert.

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…

