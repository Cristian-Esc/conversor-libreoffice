# Conversor LibreOffice

![Logo de Conversor LibreOffice](data/mx.esserdi.Conversor.svg)

**Aplicación de escritorio para convertir documentos de Word, Excel, PowerPoint, RTF, TXT y otros formatos a ODT, ODS, ODP o PDF.**

Desarrollada con **Java 25**, **Java-GI 0.15**, **GTK 4.22** y **libadwaita 1.9**.

## Captura de pantalla

![Captura de pantalla de Conversor LibreOffice](data/1.png)

## Características

- Interfaz moderna con libadwaita: HeaderBar, listas boxed, notificaciones Toast y diálogo Acerca de.
- Modo claro y oscuro automático.
- Arrastrar y soltar archivos o seleccionarlos mediante el explorador.
- Conversión por lotes con barra de progreso.
- Detección automática del formato de destino:
  - `.docx` → ODT
  - `.xlsx` → ODS
  - `.pptx` → ODP
- Posibilidad de seleccionar manualmente el formato de salida o convertir directamente a PDF.
- Carpeta de destino configurable. Por defecto, conserva los archivos junto al original.
- Utiliza `soffice --headless` con un perfil independiente para evitar conflictos con otras instancias de LibreOffice.

## Tecnologías

| Componente | Versión |
|---|---|
| Java (JDK) | 25 |
| Java-GI | 0.15.0 |
| GTK | 4.22 |
| libadwaita | 1.9 |

GNOME 50 incluye GTK 4.22 y libadwaita 1.9. Fedora 44 es el entorno de referencia. En Fedora 43 también podría funcionar, aunque utiliza versiones anteriores de estas bibliotecas.

## Ejecución

Desde la carpeta del proyecto, ejecuta:

```bash
gradle run
```

## Solución de problemas

- **No se encuentra LibreOffice:** comprueba que el comando `soffice` esté disponible con `which soffice`.
- **Error de bibliotecas nativas:** verifica que GTK 4 y libadwaita estén disponibles en el sistema.
- **Problemas con Java:** comprueba la versión activa mediante `java -version`. El proyecto requiere Java 25.
- **Advertencias de acceso nativo:** se utiliza `--enable-native-access=ALL-UNNAMED` para habilitar el acceso nativo requerido.

## Créditos

**Cristian Escobedo · 2026**