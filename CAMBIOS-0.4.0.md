# Creeper Client 0.4.0 - Transparencia y apariencia de los HUD

Archivos modificados respecto a 0.3.0 (por si quieres copiarlos a tu proyecto):

- config/Setting.java              -> Setting.Color admite paleta propia (DARK_PALETTE para fondos)
- hud/HudModule.java               -> ajustes de aspecto + dibujo con alfa real, borde fino y linea verde
- hud/TextHudModule.java           -> icono verde 8x8 opcional delante del texto
- hud/KeystrokesModule.java        -> cada tecla con su fondo translucido (sin caja contenedora)
- gui/HudEditorScreen.java         -> panel con opacidad, color de fondo, BG/BORDER/LINE/ICON y APPLY TO ALL
- gui/CreeperMenuScreen.java       -> las filas de color usan la paleta del ajuste

Ajustes nuevos por HUD (menu U > modulo > opciones, y editor de HUD con Right Shift):
Size, Text color, Text shadow, Background, Background opacity (10-50 %), Background color,
Border, Green accent line, Show icon. Todo se guarda solo (3 s despues del ultimo cambio).
El ajuste antiguo "Opacity" desaparece; los perfiles viejos siguen cargando (se ignora esa clave).

Añadido tras la auditoria: boton "MOVE ON SCREEN" (menu > OPTIONS de un HUD) que abre el editor con ese HUD
seleccionado; el interruptor LINE tambien afecta a las teclas de Keystrokes. Ver AUDITORIA-0.4.0.md.
