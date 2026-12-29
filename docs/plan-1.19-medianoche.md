# 1.19: Inicio, Biblioteca y Ajustes con Medianoche

Orden de Shiro (27 dic, 21:42), textual: "Medianoche, trata de hacerla similar al tema
oficial de BitChord pero con los colores de medianoche y que se vea liquid glass y tipo
capsula. Es todo lo que te pido para ese tema porque va a ser un tema basico."

Traducido a trabajo:
1. Estructura y disposicion: las del tema oficial de BitChord, tal cual. No inventar layout.
2. Colores: la paleta de Medianoche (violeta profundo, rosa de contraste).
3. Acabado: liquid glass de verdad, con transparencias, desenfoque y bordes suaves.
4. Forma: capsulas, botones pastilla, barra flotante. Nada cuadrado.
5. Tema basico: sin animaciones raras ni pantallas nuevas.
6. Aplica a Inicio, Biblioteca y Ajustes.

## Punto de partida medido

- `sharedUi/.../screens/HomeScreen.kt` (1408 lineas): `LazyColumn` en la linea 249, usa
  `MaterialTheme.colorScheme` en 25 sitios y solo 5 colores fijos. El fondo lo pone
  `MainActivity` con `colorScheme.background` y el lienzo de portada.
- `sharedUi/.../screens/LibraryScreen.kt` (533 lineas): `LazyColumn` en la 130, 6 usos de
  `colorScheme`, cero colores fijos.
- `app/.../screens/SettingsSheet.kt` (3726 lineas): 48 usos de `colorScheme`, cero colores
  fijos. Ya es el mas limpio de los tres.

Los tres ya siguen el tema por color; lo que falta es el acabado: hoy son superficies
planas. El trabajo de la 1.19 es el sistema de superficie, no la estructura.

## Enfoque

1. Un sistema de superficie en `sharedUi`: `GlassSurface` (fondo translucido sobre el
   color de fondo del tema, desenfoque real con `Modifier.blur` sobre una capa capturada o
   `graphicsLayer` + `RenderEffect` cuando la API lo permite, borde de 1 dp con el color
   `outline` a baja opacidad, esquinas de capsula). Nada de sombras duras.
2. Formas: derivar las capsulas de `ThemeSpec.shapes` (Medianoche: small 10, medium 16,
   large 22) con radio completo donde la pieza sea pastilla (chips, botones, barra
   flotante, buscador).
3. Aplicarlo en este orden: Ajustes (ya limpio, mide el sistema), luego Inicio, luego
   Biblioteca.
4. La barra inferior flotante: capsula separada del borde inferior, con el color de
   superficie del tema y desenfoque del contenido que pasa por debajo.

## Criterio de entrega (no negociable)

- Tres capturas sacadas del APK instalado en su movil: Inicio, Biblioteca y Ajustes.
- El tema Medianoche puesto, con su paleta visible y el acabado de cristal.
- Nada se le manda antes de eso.

## Cambio de prioridad (28 dic, 00:36)

Orden del 28 dic: primero las PANTALLAS de Casete y Cuadrante dentro de la app (es lo que
Shiro reclama: "los temas de cassette y el otro no sirven para una mierda, solamente
cambian el color"), y después el repaso de Medianoche.

Hallazgo que lo cambia todo: la app YA tiene cristal liquido de verdad
(`app/src/main/java/com/music/bitchord/ui/components/LiquidGlass.kt` y `GlassNavBar.kt`:
desenfoque, refraccion y tinte del tema). Viene APAGADO por defecto
(`AppSettings.liquidGlass` arranca en false), por eso Shiro nunca lo ha visto.

Por eso "Medianoche con liquid glass" no se construye: se enciende. Hecho ya:
- `ThemeSpec.glass` + `glassAfterApply`, y `ThemeStore.apply` lo enciende al aplicar el
  tema, igual que la regla del mueble (`deckAfterApply`).
- `medianoche.json` trae `"glass": true`.
- Pruebas en `ThemeDeckRuleTest`.

Lo que falta de verdad, y es el trabajo grande:
- Las pantallas aprobadas de Casete (reproductor, letras, biblioteca en cajon y estante,
  inicio, ajustes) y de Cuadrante (ajustes, biblioteca, inicio, ruleta) no existen en la
  app. Solo existe el reproductor de Cuadrante (`CuadranteDeck`).
- Los puntos de entrada son `MainActivity.kt:3714` (`HomeScreen`) y `MainActivity.kt:4036`
  (`LibraryScreen`); Ajustes es `SettingsSheet.kt`.
