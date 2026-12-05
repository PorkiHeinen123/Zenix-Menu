# Lulu Utility (Fabric, Minecraft 1.21.11)

Client-Mod. **Rechts-Shift** öffnet das Menü mit Schaltern für:
Player ESP, Ancient Finder, Block ESP, Stash Finder, Auto D-Tap, Auto Triple Tap.

## Jar bauen lassen (ohne lokales Java)
1. Neues GitHub-Repo anlegen und den Inhalt dieses Ordners hochladen (inkl. `.github`).
2. Im Repo auf **Actions → build** gehen (läuft automatisch bei jedem Push, oder "Run workflow").
3. Nach dem Lauf unten bei **Artifacts** die Datei herunterladen. Im ZIP liegt `lulu-utility-1.0.0.jar`
   (die Datei **ohne** `-sources`).
4. Jar in `.minecraft/mods`, dazu Fabric Loader und **Fabric API für 1.21.11**.

## Lokal bauen
`./gradlew build` (Java 21+; die Jar liegt danach in `build/libs/`).

## Hinweise
- Nur auf Servern benutzen, die solche Client-Mods erlauben.
- Block-ESP-Ziele ändern: `Finder.ESP_TARGETS`.
- Stash = mindestens 8 Container (Truhe/Fass/Shulker/Trichter) in einem Chunk (`Finder.STASH_THRESHOLD`).
- Auto D-/Triple-Tap: nach deinem Schlag auf einen End-Crystal wird auf demselben Block erneut ein
  Crystal gesetzt und zerstört (1 bzw. 2 Zusatzzyklen). End-Crystal muss in der Haupthand sein.
