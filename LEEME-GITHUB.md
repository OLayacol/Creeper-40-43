# Compilar Creeper Client 0.4.3 con GitHub Actions (sin instalar nada)

1. Crea una cuenta en github.com y un repositorio nuevo (puede ser privado).
2. Descomprime el zip en tu PC. En el repositorio: "Add file" > "Upload files" y arrastra TODO el contenido de la
   carpeta creeper-client (build.gradle, gradle.properties, settings.gradle, src, .github...). Confirma con "Commit changes".
   - La carpeta .github es la que contiene el workflow. En Mac las carpetas con punto estan ocultas (Cmd+Shift+. para verlas).
   - Si .github no se sube: "Add file" > "Create new file", escribe como nombre  .github/workflows/build.yml
     y pega el contenido de ese archivo.
3. Abre la pestaña "Actions". El workflow "Build Creeper Client" arranca solo al subir los archivos
   (o pulsa "Run workflow" para lanzarlo a mano).
4. Cuando termine con check verde, entra en la ejecucion y baja a "Artifacts": descarga "creeper-client-0.4.3"
   (es un zip que contiene el JAR). Ponlo en .minecraft/mods junto con Fabric API 0.169.0+26.3 o superior.
5. Si falla (X roja): abre la ejecucion. El resumen muestra cada error con archivo y linea, y el artifact
   "build-log" trae el log completo. Mandame ese resumen y lo corrijo.

Requisitos que instala el workflow: Java 25 (Temurin) y Gradle 9.6.0. La primera compilacion tarda varios minutos
porque descarga Minecraft y Fabric.
