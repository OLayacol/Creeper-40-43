# Auditoria de Creeper Client 0.4.0

## Estado de verificacion (lo que se hizo y lo que NO)
- COMPILACION REAL: NO realizada. El entorno donde se preparo este proyecto bloquea maven.fabricmc.net,
  plugins.gradle.org y repo.maven.apache.org (Gradle ni siquiera obtiene el plugin Loom) y solo tiene
  Gradle 8.14 / JDK 21 (hace falta Gradle 9.6+ / JDK 25). No hay JAR 0.4.0.
- Ejecutado de verdad: prueba unitaria de Setting (rango 10-50 %, pasos, alfa, JSON de ida y vuelta, perfil viejo).
- Revision de sintaxis con javac (sin librerias de Minecraft): sin errores propios.
- Comparacion con el original: 39 clases = 39 fuentes del jar 0.3.0; ningun archivo ni recurso eliminado.
- NADA se ejecuto dentro de Minecraft. Todo lo que dice "por lectura de codigo" esta SIN PROBAR en el juego.

## Las 5 preguntas
1. CPS y Armor: la logica ya existia en 0.3.0 y no se toco (solo cambio el fondo que dibuja HudModule).
   CPS (Metrics.onFrame): cuenta flancos de keyAttack/keyUse muestreados por fotograma. Armor: lee
   getItemBySlot + durabilidad. Las llamadas a la API existen en el jar compilado 0.3.0. Limite conocido de CPS:
   al ser por muestreo de fotograma, con pocos FPS puede contar menos clics de los reales. Sin probar en juego.
2. HUD independientes: FPS, Ping, Coordinates, Keystrokes, Clock, Potion Effects y Direction ya eran modulos
   separados en 0.3.0 (los registra ModuleManager). No se crearon en esta tarea; se conservan.
3. ENABLE propio: cada modulo tiene su interruptor (tarjeta del menu y chips del editor) y solo se dibuja si
   enabled(). Por lectura de codigo; sin probar en juego.
4. OPTIONS: abria la pagina de ajustes, NO el editor (corregido en 0.4.0 al revisar). Ahora, en la pagina de
   opciones de un HUD hay "MOVE ON SCREEN", que abre el editor con ese HUD seleccionado. El editor tambien se
   abre con "EDIT HUD LAYOUT" (barra lateral) y Right Shift. Arrastre: HudEditorScreen.mouseDragged. Sin probar.
5. Guardado: ConfigManager guarda 3 s despues del ultimo cambio, al soltar el raton en el editor y al cerrar
   el juego (CLIENT_STOPPING, antes de restaurar opciones). Posicion = fraccion x/y del modulo. La
   serializacion de ajustes SI se ejecuto en la prueba unitaria; el ciclo completo cerrar/abrir Minecraft no.

## Prueba manual sugerida en el juego
1. U abre el menu. FPS/CPS/Coordinates salen activados por defecto; activa Keystrokes, Armor, Clock, Ping...
2. Un modulo > OPTIONS > MOVE ON SCREEN: arrastra el HUD, suelta, cierra el juego, vuelve a abrir.
3. Cambia Background opacity (10-50 %), color, Border, Green accent line y Show icon; comprueba que persisten.
4. CPS: haz clic rapido; Armor: equipa armadura y comprueba durabilidad.
