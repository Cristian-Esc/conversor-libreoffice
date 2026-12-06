# Conversor LibreOffice

Aplicación de escritorio con **GTK 4.22 + libadwaita 1.9** (Java-GI 0.15) y **Java 25** que convierte
documentos de Word, Excel, PowerPoint, RTF, TXT, etc. a formatos de LibreOffice (ODT, ODS, ODP) o PDF.

## Características
- Interfaz moderna con libadwaita (HeaderBar, listas "boxed", toasts, diálogo "Acerca de", modo claro/oscuro automático)
- Arrastrar y soltar archivos, o elegirlos con el selector
- Conversión por lotes con barra de progreso
- Formato automático: .docx → ODT, .xlsx → ODS, .pptx → ODP (o forzar uno, o PDF)
- Carpeta de destino configurable (por defecto, junto al original)
- Usa `soffice --headless` con un perfil propio, así no choca con una instancia abierta de LibreOffice

## Versiones
| Componente | Versión |
|---|---|
| Java (JDK) | 25 |
| Java-GI | 0.15.0 |
| GTK | 4.22 (GNOME 50) |
| libadwaita | 1.9 |

GNOME 50 viene de serie en **Fedora 44**. En Fedora 43 (GNOME 49, GTK 4.20) también debería funcionar,
pero los bindings apuntan a GTK 4.22, así que lo ideal es Fedora 44 o superior.

## Tutorial para Fedora

### 1. Instalar dependencias
```bash
sudo dnf install java-25-openjdk-devel gradle \
                 libreoffice-writer libreoffice-calc libreoffice-impress \
                 gtk4 libadwaita
```
Verifica que el sistema use Java 25:
```bash
java -version
sudo alternatives --config java
```
Si `gradle` de los repos de Fedora es muy viejo para JDK 25 (se necesita Gradle 9.1 o superior),
instala uno reciente con [SDKMAN](https://sdkman.io): `sdk install gradle`.

### 2. Estructura del proyecto
```
conversor-libreoffice/
├── build.gradle
├── settings.gradle
└── src/main/java/mx/esserdi/conversor/ConversorApp.java
```

### 3. Ejecutar
```bash
cd conversor-libreoffice
gradle run
```

### 4. Generar un lanzador instalable
```bash
gradle installDist
build/install/conversor-libreoffice/bin/conversor-libreoffice
```

### 5. Acceso directo en el menú (opcional)
Crea `~/.local/share/applications/conversor-libreoffice.desktop`:
```ini
[Desktop Entry]
Type=Application
Name=Conversor LibreOffice
Comment=Convierte documentos a ODT, ODS, ODP y PDF
Exec=/RUTA/ABSOLUTA/conversor-libreoffice/build/install/conversor-libreoffice/bin/conversor-libreoffice
Icon=document-send-symbolic
Terminal=false
Categories=Office;Utility;
```

### Solución de problemas
- **"No se encontró LibreOffice"**: instala `libreoffice-writer` (y calc/impress); verifica con `which soffice`.
- **Error de librería nativa no encontrada (libgtk-4 / libadwaita)**: confirma `rpm -q gtk4 libadwaita`
  y que `-Djava.library.path=/usr/lib64` esté en `build.gradle`.
- **Gradle no soporta Java 25**: actualiza Gradle (9.1 o superior).
- **Warnings de "native access"**: ya se silencian con `--enable-native-access=ALL-UNNAMED`.

Créditos: Cristian Escobedo · 2026
