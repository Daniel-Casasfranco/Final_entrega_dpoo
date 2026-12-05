# Entrega 3 – Club Deportivo Séneca (Proyectos 2 y 3)

**Integrante:** Daniel Casasfranco

Esta entrega reúne los Proyectos 2 y 3 del Club Deportivo Séneca:

- **Proyecto 2:** torneos internos (recreativos y competitivos), interfaces de **consola** para los
  tres tipos de usuario y pruebas automatizadas con **JUnit 5**.
- **Proyecto 3:** interfaz gráfica en **Swing** que soporta todos los requerimientos (incluidos los
  torneos), con visualizaciones dibujadas en **Java2D**, sin librerías externas.

Todas las aplicaciones comparten los mismos datos: `datos/club/club.dat`.

## Documentos

En la carpeta [`Diagramas`](Diagramas):

| Documento | Contenido |
|-----------|-----------|
| [Proyecto 2 - Documento de diseno.pdf](Diagramas/Proyecto%202%20-%20Documento%20de%20diseno.pdf) | Diseño de los torneos, interfaces de consola, estrategia de pruebas y uso de IA |
| [Proyecto 2 - Historias de usuario.pdf](Diagramas/Proyecto%202%20-%20Historias%20de%20usuario.pdf) | Historias de usuario de los torneos internos |
| [Diagrama alto nivel interfaz.pdf](Diagramas/Diagrama%20alto%20nivel%20interfaz.pdf) | Diagrama de clases de alto nivel de la interfaz gráfica (Proyecto 3) |

## Cómo ejecutar

1. En Eclipse: *File > Import > General > Existing Projects into Workspace* y elija la carpeta del
   repositorio. JUnit 5 ya está en el *build path*.
2. Los datos se cargan automáticamente de `datos/club/club.dat` y los cambios se guardan en ese
   mismo archivo. Para empezar de cero, borre la carpeta `datos/`.

### Aplicación gráfica (Proyecto 3)

1. Abra `src/interfaz/AplicacionClub.java` y haga *Run As > Java Application*.
2. Si no hay datos guardados, la aplicación pregunta si desea cargar **datos de demostración**
   (equipos, competencias, partidos de las últimas semanas, prácticas, reservas, entrenamientos,
   ventas). Elija *Sí* para ver las gráficas con información.

### Aplicaciones de consola (Proyecto 2)

Hay un programa (`main`) por tipo de usuario, en `src/interfazconsola`:

| Programa | Usuarios | Ejemplo |
|----------|----------|---------|
| `ConsolaAdministrador` | administrador | admin / admin123 |
| `ConsolaEmpleado` | entrenadores y fisioterapeutas | carlos / 1234, mateo / 1234 |
| `ConsolaSocio` | socios | sofia / 1234 |

1. Clic derecho sobre el programa > *Run As > Java Application*.
2. Ingrese usuario y clave. Cada aplicación solo acepta usuarios de su rol.
3. Navegue con los números del menú. Todas las entradas se validan: si un dato no es válido, el
   programa lo vuelve a pedir; si una regla de negocio rechaza la operación, muestra el motivo.

### Usuarios de prueba

| Usuario | Clave    | Rol            |
|---------|----------|----------------|
| admin   | admin123 | Administrador  |
| carlos  | 1234     | Entrenador     |
| laura   | 1234     | Entrenadora    |
| mateo   | 1234     | Fisioterapeuta |
| sofia   | 1234     | Socia          |
| juan    | 1234     | Socio          |

Los socios creados por los datos de demostración usan el usuario `s<codigo>` (por ejemplo `s100`)
y la clave `1234`.

## Torneos internos (resumen de reglas)

- Tipos: **recreativo** (gratis; los socios del campeón reciben un **bono del 15 %** para la tienda o
  la cafetería, no acumulable con otros descuentos) y **competitivo** (tarifa de inscripción; el
  campeón recibe el **70 % de lo recaudado** en efectivo).
- Deportes de conjunto: se inscriben equipos completos de la categoría del torneo. Disciplinas
  individuales: se inscriben jugadores del nivel del torneo, o parejas en dobles.
- Pueden participar socios, estudiantes de la universidad y personas externas (estos dos los
  inscribe el administrador). Los empleados participan en torneos individuales si no están de
  turno ese día; en los competitivos no pagan y no reciben premio en efectivo.
- El **20 %** de los cupos (redondeado hacia arriba) se reserva para los mejores del ranking (o los
  equipos con mejor desempeño). Si no se llenan, se liberan como regulares dos días antes del inicio
  o cuando el administrador lo decida.
- Socios, empleados y estudiantes pueden retirarse antes del inicio; las personas externas no.
- Al iniciar, se genera un cuadro de eliminación directa sembrado por ranking. Estados: inscripciones
  abiertas, en curso y finalizado; el historial muestra participantes, encuentros y posiciones.

## Qué puede hacer cada rol

- **Administrador:** torneos internos, equipos y jugadores, competencias, instalaciones y reservas,
  inventario, sugerencias de productos, turnos y solicitudes de cambio, reportes y gráficas.
- **Entrenador:** torneos (inscribir equipos, registrar resultados), partidos internos con
  estadísticas, inscripción de equipos y partidos de competencia, sesiones de entrenamiento con
  asistencia y evaluación, desempeño de jugadores, turnos, sugerencias, tienda y gráficas.
- **Fisioterapeuta:** torneos individuales, desempeño de jugadores, turnos, sugerencias, tienda y
  gráficas.
- **Socio:** torneos (inscribirse, retirarse, bonos), reservas, inscripción en equipos, disciplinas
  individuales (ranking, prácticas y resultados), entrenamientos, tienda, cafetería, historial de
  compras y gráficas.

## Gráficas

Pestaña **Gráficas** de la aplicación Swing, disponible para todos los roles. Cada gráfica se
calcula con los datos actuales del sistema y tiene sus propios filtros:

| Gráfica | Qué muestra | Filtros |
|---------|-------------|---------|
| Pastel | Victorias / empates / derrotas de un equipo o de un jugador de disciplina individual | equipo, tipo de partido, competencia, disciplina, socio |
| Barras | Una estadística (goles, puntos, aces...) por jugador de un equipo, o los ingresos sin impuestos de tienda, cafetería y mensualidades en 5 días | equipo, estadística, tipo de partido, competencia, fecha inicial |
| Líneas | Evolución del ranking en una disciplina individual, o la asistencia semanal a entrenamientos | disciplina, socio, equipo, número de semanas |
| Mapa de calor (complementaria) | Horas ocupadas de las instalaciones por día de la semana y franja horaria | disciplina, rango de fechas |

Al pasar el mouse sobre una barra, porción o punto se ve su valor exacto.

## Estructura del código

```
src/
├── modelo/              Lógica de dominio. Club es la fachada: valida las reglas de negocio.
│                        Proyecto 2: Torneo, InscripcionTorneo*, EncuentroTorneo,
│                        Participante, BonoDescuento, TipoTorneo, EstadoTorneo...
├── persistencia/        Guardado y carga del club (serialización)
├── interfazconsola/     Proyecto 2: ConsolaAdministrador, ConsolaEmpleado, ConsolaSocio,
│                        ConsolaBase, Entrada (validación) y un Menu* por área
├── interfaz/            Proyecto 3: ventanas y paneles Swing
│   ├── AplicacionClub   Punto de entrada
│   ├── VentanaLogin     Inicio de sesión
│   ├── VentanaPrincipal Pestañas según el rol
│   ├── PanelClub        Base de todas las pestañas
│   ├── Panel*           Una pestaña por funcionalidad (incluye PanelTorneos y PanelMisTorneos)
│   ├── UI, Listas       Utilidades compartidas (formularios, tablas, combos)
│   └── DatosDemo        Datos de demostración
├── interfaz/graficas/
│   ├── Grafica          Base: título, ejes, leyenda, tooltips
│   ├── GraficaPastel, GraficaBarras, GraficaLineas, GraficaMapaCalor
│   ├── DatosGraficas    Calcula los datos de cada gráfica (sin Swing, probado con JUnit)
│   └── PanelGraficas    Pestaña con las cuatro gráficas y sus filtros
└── consola/             Pruebas JUnit 5
```

Las interfaces **no contienen reglas de negocio**: cada opción del menú o botón llama a un método
de `Club` y, si una regla lo rechaza (`ReglaNegocioException`), muestra el motivo.

## Pruebas

Clic derecho sobre la carpeta `src/consola` > *Run As > JUnit Test*.

| Clase de prueba | Qué verifica | Pruebas |
|-----------------|--------------|---------|
| `Prueba1` a `Prueba10` | Requerimientos base del club, un `@Test` por escenario, incluida la persistencia | 75 |
| `PruebaTorneosTest` | Una clase anidada por requerimiento de torneos (RF-T1 a RF-T12), con casos de éxito y de rechazo | 29 |
| `PruebaRequerimientosTest` | Requerimientos del banco oficial sin prueba propia (RF-04, 06, 07, 19, 25, 31, 32, 34, 40 y 41) | 6 |
| `PruebaGraficasTest` | Cálculo de los datos de las gráficas y carga de los datos de demostración | 8 |

**Total: 118 pruebas.** `PruebaBase` crea en cada prueba un club nuevo en una carpeta temporal
(`@TempDir`), así las pruebas no dependen entre sí y no dejan archivos.

## Uso de inteligencia artificial

Se usó Claude (Anthropic) como asistente de programación. El detalle de cómo se usó y los prompts
están en el anexo del documento de diseño.
