# Creeper Client 0.4.2 - Reparacion de modulos, mixins y Freelook

## Estado de verificacion (leer primero)
- COMPILACION GRADLE: NO se ejecuto. El entorno donde se reviso no puede llegar a maven.fabricmc.net ni a
  plugins.gradle.org (Gradle no obtiene ni el plugin Loom) y solo tiene JDK 21 (hace falta JDK 25 + Gradle 9.6).
  No hay JAR generado. Compilalo con GitHub Actions (ver LEEME-GITHUB.md) o en local: `./gradlew build` con JDK 25;
  el JAR queda en build/libs/creeper-client-0.4.2.jar.
- PROBADO DE VERDAD: ciclo de vida de Module/Setting/ConfigManager (clases reales + stubs minimos de Minecraft):
  18 comprobaciones OK; las mismas pruebas contra el Module.java original dan 5 fallos (el bug reproducido).
- NO PROBADO dentro de Minecraft: todo lo que depende del juego (efectos reales, GUI, HUD, mixin).

## Errores encontrados y corregidos
1. Module: `enabled` arrancaba ya en defaultEnabled, asi que setEnabled(true) al cargar salia por `if (enabled == value)`
   y onEnable() no se ejecutaba. Ahora arranca en false y el valor por defecto se aplica con setEnabled().
2. Module.fromJson activaba el modulo ANTES de leer sus ajustes. Ahora lee ajustes/extras y despues activa.
3. Zoom: el mixin apuntaba a GameRenderer#getFov con require=0. En 26.x el FOV lo calcula Camera#calculateFov,
   asi que el hook no existia y fallaba en silencio. Nuevo CameraFovMixin sobre Camera#calculateFov, sin require=0.
4. creeperclient.mixins.json: `defaultRequire` 0 -> 1 (un hook roto ya no se oculta). Se quito el sistema Hooks
   ("HOOK INACTIVO"), que bloqueaba el boton de Zoom y ya no hace falta.
5. Freelook eliminado por completo: modulo, CameraMixin, EntityMixin (solo servia a Freelook), tecla Left Alt,
   icono y textos de idioma. Perfiles antiguos que lo mencionen se ignoran y se reescriben sin el.
6. ToggleSprint (modo Always): la tecla de sprint quedaba pulsada al soltar W o al desactivar; ahora se suelta.
7. Menu: el campo de busqueda seguia visible/activo en APPEARANCE y dentro de OPTIONS.
8. Menu: modulos sin ajustes (Toggle Sneak, Full Bright, N/A) mostraban OPTIONS vacio con un RESET MODULE sin efecto.
   Ahora esos modulos no muestran OPTIONS y su pagina lo indica.
9. Version 0.4.2, nombres del workflow y se anade el wrapper de Gradle 9.6.0 (gradlew).

## Limitaciones conocidas
- Camera#calculateFov esta confirmada por otros mods en 26.2/26.3, pero la firma exacta no se pudo comprobar
  contra el JAR. Si el nombre cambiara, el juego avisara al arrancar (ya no falla en silencio).
- ToggleSprint/ToggleSneak/Particles/RenderTweaks cambian opciones nativas de Minecraft y las restauran al
  desactivar o cerrar. Si abres las opciones de vanilla con el modulo activo, Minecraft puede guardar el valor
  modificado en options.txt hasta la siguiente restauracion.
