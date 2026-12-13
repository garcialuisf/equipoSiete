# Verificación de HU 2.0 · SCRUM-66

Revisión del 13 de diciembre de 2026 sobre la implementación integrada en `f650794` y el cambio C6 de `d28ba89`. Los resultados siguientes corresponden a revisión de código. Las comprobaciones indicadas en dispositivo quedan pendientes.
## C3 · Tarjetas y turno (SCRUM-92)

Se revisaron `item_cita.xml`, `CitaViewHolder.kt` y `CitaAdapter.kt`. El layout usa una tarjeta blanca redondeada y elevada, y enlaza nombre, síntoma y turno numérico desde `Cita.turno`. Glide aplica recorte circular y usa un placeholder cuando se carga la imagen, no existe URL o falla la descarga. DiffUtil compara el ID del documento. Pendiente comprobar dos turnos no consecutivos y una imagen ausente con citas de prueba.

## C5 · Selección de una cita (SCRUM-93)

Se siguió el click desde `CitaViewHolder` a `HomeFragment.abrirDetalleCita()`. El callback entrega `Cita.id`, Home lo agrega al Bundle mediante `putString` y el grafo declara `citaId` de tipo `string`. Detalle carga la cita con el ID recibido. Pendiente abrir dos citas cuyos IDs alfanuméricos sean distintos de sus turnos y comprobar el contenido de ambas.
