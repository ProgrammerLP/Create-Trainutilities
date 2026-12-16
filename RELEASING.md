# Release auf Modrinth und CurseForge

`release.bat` baut alle drei JARs von Create: Train Doors (NeoForge 1.21.1, Forge und Fabric 1.20.1) und lädt sie direkt von deinem PC
hoch. GitHub wird dafür nicht gebraucht.

## Einmalig: Tokens eintragen

1. **Modrinth:** Auf <https://modrinth.com/settings/pats> einen Token mit den Rechten *Create versions* und
   *Read versions* erstellen. Lehnt Modrinth den Upload mit Fehler 401 ab, zusätzlich *Write versions* erlauben.
   Der Token läuft ab, also das Datum notieren.
2. **CurseForge:** Auf <https://legacy.curseforge.com/account/api-tokens> einen Token erstellen.
3. Beide in die Datei `C:\Users\<Name>\.gradle\gradle.properties` eintragen. Wenn es sie noch nicht gibt, neu anlegen:

   ```properties
   modrinthToken=...
   curseforgeToken=...
   ```

Das ist **nicht** die `gradle.properties` im Projekt. Die landet im Git, deshalb gehören Tokens dort nie hinein.
Steht dort trotzdem einer, bricht der Release ab. Die Tokens liegen unverschlüsselt in der Datei, also nicht
weitergeben oder in eine Cloud hochladen. Ist einer doch öffentlich geworden, sofort löschen und einen neuen erstellen.

## Release machen

1. `mod_version` in beiden Projekten erhöhen, z. B. auf `4.0.0-beta.2` (`Create-Trainutilities1211`) und
   `4.0.0-beta.2-C6` (`Create-Trainutilities`). Enthält die Version `beta` oder `alpha`, wird sie auf beiden
   Plattformen als Beta bzw. Alpha hochgeladen.
2. In der `CHANGELOG.md` in `Create-Trainutilities1211` ganz oben einen Abschnitt für die neue Version einfügen. Er wird für beide
   Plattformen und alle drei JARs verwendet. Ältere Abschnitte können darunter stehen bleiben.

   ```markdown
   # 4.0.0-beta.2
   ## New Features
   - ...

   ## Fixes
   - ...
   ```

   Hochgeladen wird alles unter `# 4.0.0-beta.2` bis zur nächsten Version, aber ohne die Zeile selbst. Die
   Überschrift ist die Version ohne `-C6`.
3. Alles committen. `Create-Trainutilities1211` muss auf dem Branch `1.21.1` sein, `Create-Trainutilities` auf
   `1.20.1_C6`.
4. `release.bat` in `Create-Trainutilities1211` doppelklicken:
   - **1 = Testen:** baut und prüft alles, lädt aber nichts hoch. Die JARs liegen danach in `build/publishMods`.
   - **2 = Veröffentlichen:** macht dasselbe, prüft dann beide Projekte noch einmal streng und zeigt an, was
     hochgeladen wird. Erst wenn du die Version eintippst, startet der Upload.

Hochgeladen wird auf beiden Plattformen in dieser Reihenfolge: Fabric 1.20.1, Forge 1.20.1, NeoForge 1.21.1.
CurseForge prüft neue Dateien noch, bevor sie öffentlich sind. Dort können sie deshalb in einer anderen Reihenfolge
erscheinen.

## Wann der Release abbricht

Vor dem ersten Upload werden **beide** Projekte geprüft. Nichts wird hochgeladen, wenn

- die Versionen nicht zusammenpassen,
- die Version schon auf Modrinth ist,
- der Abschnitt im Changelog fehlt oder leer ist,
- es nicht committete Änderungen gibt oder der Branch falsch ist,
- ein Token fehlt oder im Projekt steht.

## Wenn der Upload mittendrin abbricht

Nach jedem fertigen Upload wird in `.gradle/published/<Version>/` eine kleine Datei angelegt. Diese Dateien nicht löschen.

1. Auf Modrinth und CurseForge nachsehen, ob die Datei, bei der es abgebrochen ist, trotzdem angekommen ist.
   Das kann z. B. passieren, wenn die Verbindung genau beim Upload abreißt.
2. **Ist sie nicht da:** `release.bat` noch einmal starten. Es wird nur hochgeladen, was noch fehlt.
3. **Ist sie doch da:** sie dort löschen und dann `release.bat` noch einmal starten. Bei einer CurseForge-Datei ist
   dieser Schritt wichtig, denn doppelte Dateien kann das Skript dort nicht erkennen.

Zwischen den beiden Versuchen nichts committen. Sonst bricht der Release ab, damit unter derselben Version nicht
unterschiedliche Stände online landen. Wenn du noch etwas ändern musst, erhöhe die Version.

## Aufbau

| Datei | Zweck |
|---|---|
| `release.bat`, `release.ps1` | Startskript für beide Projekte, nur in `Create-Trainutilities1211`. Braucht ein JDK 21 und findet z. B. die aus IntelliJ selbst |
| `publish.gradle` | Upload und Prüfungen, in beiden Projekten gleich. Ohne `-Prelease=true` immer im Testmodus |
| `gradle.properties` | Projekt-IDs, Loader, Abhängigkeiten und Release-Branch. `release_with` ist der Pfad zum zweiten Projekt |
| `CHANGELOG.md` | Changelog für beide Projekte, nur in `Create-Trainutilities1211` |

Auf Modrinth wird Steam 'n' Rails als optionale Abhängigkeit eingetragen (`publish_optional_<loader>` in der
`gradle.properties`), auf CurseForge nicht.
