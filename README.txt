PARAS ZOCKHILFE  -  Fabric Mod fuer Minecraft 26.2
=====================================================

So wird aus dem ZIP eine JAR (einmalig, ca. 5 Minuten):

1. Java 25 installieren (https://adoptium.net) - falls noch nicht vorhanden.
2. ZIP entpacken.
3. Im entpackten Ordner ein Terminal / CMD oeffnen und ausfuehren:
      Windows:   gradlew.bat build
      Mac/Linux: ./gradlew build
   (Beim ersten Mal wird Minecraft + Fabric heruntergeladen. Internet noetig.)
4. Fertige Mod: build/libs/paras-zockhilfe-1.0.0.jar
   (NICHT die Datei mit "-sources" im Namen.)
5. JAR in den mods-Ordner legen. Du brauchst Fabric Loader + Fabric API fuer 26.2.

Bedienung:
- Taste M oeffnet das Menue (im Spiel, ohne anderes Fenster offen).
- Taste aendern: Menue > Einstellungen > Menue-Taste (oder normal unter Steuerung).
- Hit Tweaks: Shockwave-Farbe (Presets, RGB, Regenbogen), Reichweite, Stil, Funken, Live-Vorschau.
- Drop Guard: Items anklicken = gesperrt. ALT halten = bewusst droppen.

Config: config/paras_zockhilfe.json
