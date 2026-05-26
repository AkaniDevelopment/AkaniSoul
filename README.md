# AkaniSoul

Fairy-Souls System für das Akani Netzwerk. Builder verstecken Spielerköpfe auf der Welt, Spieler suchen und sammeln sie. Rein kosmetisch, kein Spielvorteil.

**Platform:** Purpur 1.21.1 · Paper-API · Java 21 · Maven  
**Paket:** `eu.akani.akanisoul`

---

## Features

- Spielerköpfe als sammelbare „Souls" auf der Welt platzieren
- Serverübergreifende Fortschrittsverfolgung via gemeinsamer MySQL-Datenbank
- GUI mit Übersicht über alle Server und Detail-Ansicht pro Server (mit Paginierung)
- Partikel- und Sound-Effekt beim Sammeln
- PlaceholderAPI-Integration
- Alle DB-Abfragen asynchron (kein Main-Thread-Blocking)

---

## Abhängigkeiten

| Abhängigkeit | Typ | Version |
|---|---|---|
| Paper-API | required | 1.21.1 |
| HikariCP | shaded | 5.1.0 |
| LuckPerms | softdepend | 5.4 |
| PlaceholderAPI | softdepend | 2.11.6 |

---

## Installation

1. JAR in den `plugins/`-Ordner des Servers legen
2. Server starten — `plugins/AkaniSoul/config.yml` wird automatisch erstellt
3. Datenbank-Credentials und `server-name` in der Config anpassen
4. `/souladmin reload` oder Server-Neustart

---

## Konfiguration

```yaml
# plugins/AkaniSoul/config.yml

server-name: "citybuild"   # Eindeutiger Name dieses Servers (lobby, citybuild, smp, farmwelt)

database:
  host: "172.18.0.1"
  port: 3306
  database: "s1_mcdata"
  username: "mc"
  password: "passwort"
  pool-size: 5
```

**Wichtig:** `server-name` muss auf jedem Backend-Server eindeutig sein. Er wird als Schlüssel in der DB verwendet.

---

## Datenbankschema

Die Tabellen werden beim ersten Start automatisch erstellt.

```sql
CREATE TABLE IF NOT EXISTS akani_soul_locations (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    server_name VARCHAR(32)  NOT NULL,
    world       VARCHAR(64)  NOT NULL,
    x           INT          NOT NULL,
    y           INT          NOT NULL,
    z           INT          NOT NULL,
    placed_by   VARCHAR(36)  NOT NULL,
    placed_at   TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY unique_pos (server_name, world, x, y, z)
);

CREATE TABLE IF NOT EXISTS akani_soul_collected (
    player_uuid  VARCHAR(36) NOT NULL,
    soul_id      INT         NOT NULL,
    collected_at TIMESTAMP   DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (player_uuid, soul_id),
    FOREIGN KEY (soul_id) REFERENCES akani_soul_locations(id) ON DELETE CASCADE
);
```

---

## Befehle & Permissions

| Befehl | Permission | Beschreibung |
|---|---|---|
| `/souls` | `akanisoul.use` | Haupt-GUI öffnen |
| `/soulplace` | `akanisoul.place` | Placement-Modus toggeln |
| `/soulremove` | `akanisoul.remove` | Angeschauten Soul löschen |
| `/souladmin reload` | `akanisoul.admin` | Config + DB neu laden |

### Permission-Empfehlung (LuckPerms)

```
akanisoul.use     → alle Spieler
akanisoul.place   → builder, staff
akanisoul.remove  → builder, staff
akanisoul.admin   → admin, owner
```

---

## Soul-Workflow

### Builder: Soul platzieren

1. `/soulplace` — Placement-Modus aktivieren
2. Spielerkopf (`PLAYER_HEAD`) auf der Welt platzieren
3. Soul wird automatisch in der DB registriert + ID zurückgemeldet
4. `/soulplace` erneut — Modus deaktivieren

### Builder: Soul entfernen

1. Soul-Kopf anschauen (max. 8 Blöcke)
2. `/soulremove` — Soul wird aus DB gelöscht, Block entfernt

### Spieler: Soul sammeln

- Rechtsklick auf einen registrierten Soul-Kopf
- Partikel-Effekt (SOUL_FIRE_FLAME, 30 Partikel) + Sound (UI_TOAST_CHALLENGE_COMPLETE)
- Fortschritt wird serverseitig gespeichert
- Block bleibt für andere Spieler stehen

---

## GUI

### Übersicht (`/souls`)

54-Slot Inventory · Titel: `✦ Souls ✦`

Zeigt 4 Server-Items (Slots 20, 22, 24, 26) mit gesammelten/gesamt Souls und Fortschritt in %. Klick öffnet die Detail-Ansicht.

### Detail-Ansicht

54-Slot Inventory · Titel: `✦ <Servername> — Souls`

| Item | Material | Bedeutung |
|---|---|---|
| Gefundene Soul | LIME_WOOL | Soul #ID + Funddatum |
| Nicht gefunden | GRAY_WOOL | `??? Soul #ID` |

- Sortierung nach ID aufsteigend
- Paginierung ab >45 Souls (Prev/Next in Zeile 6)
- Zurück-Button Slot 49

---

## PlaceholderAPI

| Placeholder | Beschreibung |
|---|---|
| `%akanisoul_found%` | Alle gefundenen Souls (alle Server) |
| `%akanisoul_found_<server>%` | Gefundene Souls auf `<server>` |
| `%akanisoul_total_<server>%` | Gesamtanzahl Souls auf `<server>` |

Beispiel: `%akanisoul_found_citybuild%`

---

## Projektstruktur

```
src/main/java/eu/akani/akanisoul/
├── AkaniSoul.java                        # Plugin-Hauptklasse
├── config/Config.java                    # Config-Wrapper
├── database/
│   ├── DatabaseManager.java              # HikariCP-Pool
│   └── SoulRepository.java              # Alle DB-Operationen (async)
├── model/Soul.java                       # Record: id, serverName, world, x, y, z
├── listener/
│   ├── SoulPlaceListener.java            # BlockPlaceEvent + Placement-Modus
│   └── SoulInteractListener.java         # Rechtsklick → Collect
├── command/
│   ├── SoulCommand.java                  # /souls
│   ├── SoulPlaceCommand.java             # /soulplace
│   ├── SoulRemoveCommand.java            # /soulremove
│   └── SoulAdminCommand.java             # /souladmin
├── gui/
│   ├── GuiUtil.java                      # Item-Helper
│   ├── SoulOverviewGui.java              # Haupt-GUI
│   └── SoulDetailGui.java               # Detail-GUI mit Paginierung
├── placeholder/SoulExpansion.java        # PlaceholderAPI-Expansion
└── util/Message.java                     # MiniMessage-Wrapper
```

---

## Nachrichten-Format

Alle Nachrichten laufen über `Message.java` mit MiniMessage:

```java
Message.info(player, "Text");     // [Akani] <gray>Text</gray>
Message.success(player, "Text");  // [Akani] <green>Text</green>
Message.error(player, "Text");    // [Akani] <red>Text</red>
```

---

## Build

```bash
mvn clean package
# → target/AkaniSoul-1.0.0.jar (HikariCP shaded + relocated)
```

---

## Server-Mapping (Akani Netzwerk)

| Server | `server-name` | Pelican-ID |
|---|---|---|
| Lobby | `lobby` | `de757287` |
| CityBuild | `citybuild` | `6691e421` |
| SMP | `smp` | `8362a9b3` |
| Bauserver | `bauserver` | `98355fb1` |
| Farmwelt | `farmwelt` | `b9a6018b` |
