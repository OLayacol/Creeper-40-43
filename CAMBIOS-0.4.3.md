# Creeper Client 0.4.3 - menus dinamicos

## Nuevo
- **Panel OPTIONS por modulo** (ventana flotante animada): interruptor ENABLED/DISABLED grande, estado real
  (`liveStatus`), VISTA PREVIA en vivo, ajustes con animacion (switch, selector, slider, colores), RESET MODULE,
  MOVE ON SCREEN (HUD), DONE. Clic fuera / ESC cierra. Los cambios se aplican y guardan al instante.
- **Ventana HUD CONFIGURATION** (boton "HUD CONFIG" en el menu): lista de HUD con ENABLED, escala, posicion,
  EDIT ON SCREEN, APPLY CHANGES y BACK TO GAME. Se arrastra por el titulo y se puede colapsar.
- **Editor de HUD**: rejilla de 8 px con snap (GRID), botones HUD CONFIG / GRID.
- Cada toggle escribe en `latest.log`: `[CreeperClient] toggle <id> -> ENABLED/DISABLED | <estado>`.
- Los toggles guardan el perfil al momento.

## Verificado (solo con pruebas sinteticas)
- 47 comprobaciones de clics con clases de Minecraft simuladas (panel y ventana HUD): TODAS OK.
  Encontro y corrigio un fallo real: la ventana HUD se abria sin animacion.
- javac sobre todo el arbol: unicamente simbolos externos sin resolver (Minecraft/Fabric/Mixin).

## NO verificado
- No se ha compilado con Gradle ni ejecutado dentro de Minecraft. El aspecto visual real
  (posiciones, colores) debe comprobarse en el juego.
