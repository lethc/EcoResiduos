<h1>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/logo-oscuro.png">
    <img src="docs/logo.png" alt="EcoResiduos" width="380">
  </picture>
</h1>

App de Android para registrar los residuos sólidos que recolecta una empresa de limpieza. Reemplaza las hojas de papel: quien recoge un residuo lo anota en el momento, la app hace las sumas y el reporte sale listo para enviar.

Nació como trabajo final del curso Diseño y Desarrollo de Aplicaciones Móviles (SENATI), con el caso de la empresa ECOLIM S.A.C. El código original se perdió: este repositorio es una **reconstrucción** hecha a partir del enunciado y de los nombres de pantallas y clases que quedaron en Android Studio.

| Panel | Registrar | Reportes |
|---|---|---|
| ![Panel con los contenedores llenos según lo recolectado en la semana](docs/panel.png) | ![Formulario con el contenedor de plástico elegido](docs/registrar.png) | ![Totales por tipo y por lugar](docs/reportes.png) |

## Qué hace

- **Identifica el residuo por su contenedor.** Los siete tipos usan los colores de la norma peruana NTP 900.058:2019 para el ámbito no municipal. Al elegir uno se ve qué va dentro, y con los peligrosos aparece un aviso de seguridad.
- **Calcula las cantidades.** Se escribe lo que pesa una bolsa y cuántas son. Acepta kg, g, t, L y m³, y nunca suma peso con volumen.
- **Funciona sin internet.** Todo se guarda en el celular con SQLite.
- **Genera reportes** por fecha, tipo, lugar, medida y cantidad mínima, y los comparte en PDF o CSV.
- **Envía los registros a un servidor** por una API REST, si se configura uno. Si no hay conexión, espera y lo hace solo.
- **Deja rastro.** Cada registro guarda quién lo hizo, cuándo, dónde y un código único.

| Registros | Detalle | Filtros | Envío |
|---|---|---|---|
| ![Lista de registros con buscador](docs/registros.png) | ![Detalle de un registro](docs/detalle.png) | ![Filtros del reporte](docs/filtros.png) | ![Envío al servidor](docs/envio.png) |

<details>
<summary>Ver el reporte en PDF</summary>

![Página del reporte con totales, barras y detalle](docs/pdf.png)
</details>

## Cómo abrirla

Con Android Studio: **File → Open**, elegir esta carpeta y tocar **Run**. Necesita Android 8.0 o superior; está probada en un celular con Android 16.

Desde la terminal, con el SDK de Android y `JAVA_HOME` apuntando al Java que trae Android Studio:

```bash
./gradlew assembleDebug
```

El instalador queda en `app/build/outputs/apk/debug/app-debug.apk`.

## Cómo está hecha

Java, layouts XML con ViewBinding, Material 3, SQLite, Retrofit y WorkManager.

```
app/src/main/java/com/edward00501/ecoresiduos/
├── MainActivity               quién va a registrar
├── DashboardActivity          panel de la semana
├── RegistrarResiduoActivity   formulario para crear y editar
├── ListaResiduosActivity      todos los registros, con buscador
├── DetalleResiduoFragment     hoja con un registro: editar o eliminar
├── ReportesActivity           totales, PDF y CSV
├── FiltrosFragment            hoja con los filtros del reporte
├── SincronizarActivity        servidor y envío
├── api/                       Retrofit y envío en segundo plano
├── database/                  DatabaseHelper (SQLiteOpenHelper)
├── modelo/                    tipos, unidades, cantidades, filtros y totales
├── reportes/                  creación del PDF y del CSV
└── vistas/                    contenedores, barras y lista
```

Las pantallas se comunican de tres formas: con extras en el `Intent` (del panel al formulario), con `FragmentResult` (del detalle a la lista) y con un `ViewModel` compartido (entre el reporte y sus filtros).

### Base de datos

```mermaid
erDiagram
    TRABAJADOR ||--o{ RESIDUO : registra
    TRABAJADOR {
        INTEGER id PK
        TEXT nombre UK
    }
    RESIDUO {
        INTEGER id PK
        TEXT codigo UK "UUID, igual en el servidor"
        TEXT tipo "papel, plastico, metal…"
        REAL cantidad "mayor que cero"
        TEXT unidad "kg, g, t, L, m³"
        TEXT fecha "AAAA-MM-DD"
        TEXT ubicacion
        TEXT observaciones
        INTEGER trabajador_id FK
        INTEGER version "sube con cada cambio"
        INTEGER estado "0 pendiente, 1 enviado, 2 borrado"
    }
```

### API

| Pedido | Qué hace | Respuesta |
|---|---|---|
| `POST /residuos` | Crea el registro, o lo reemplaza si el `codigo` ya existe | `201` o `200` con el registro |
| `DELETE /residuos/{codigo}` | Lo borra | `204`, o `404` si no estaba |

```json
{
  "codigo": "69fc7e63-93ed-4fcd-ac7a-7a1ea2ded574",
  "tipo": "papel",
  "cantidad": 24,
  "unidad": "kg",
  "fecha": "2026-09-14",
  "ubicacion": "Oficinas",
  "observaciones": "Cajas de archivo",
  "trabajador": "Rosa Pérez"
}
```

Como el código lo crea el celular, repetir un envío que se cortó a la mitad no duplica nada.

En `servidor/` hay un servidor de ejemplo que solo necesita Node:

```bash
HOST=0.0.0.0 node servidor/servidor.mjs
```

En la app, **Envío al servidor** → `http://` + la IP de la computadora + `:3000`, con el celular en la misma red. Los registros que lleguen se ven en `http://localhost:3000`. No tiene contraseñas: es solo para pruebas. La versión final de la app solo acepta direcciones `https`.

## Pruebas

```bash
./gradlew test
node --test servidor/
```

Las de la app recorren las pantallas con una base de datos real en Robolectric, sin emulador. Con `CAPTURAS=/una/carpeta` guardan además una imagen de cada pantalla. No cubren la escritura del archivo PDF, que Robolectric no simula: solo el dibujo de sus páginas.

## Para publicarla en Google Play

- **Permisos:** solo internet, para el envío. No pide ubicación, cámara ni archivos; los reportes se comparten con permiso de lectura para ese archivo.
- **Seguridad de los datos:** hay que declarar que guarda nombres de trabajadores y que los envía al servidor que configure la empresa.
- **Falta:** firmar la app con una clave propia, publicar una política de privacidad y agregar inicio de sesión en el servidor.

## Créditos

Tipografía [Lexend](https://github.com/googlefonts/lexend), con licencia [SIL Open Font License](licencias/Lexend-OFL.txt).
