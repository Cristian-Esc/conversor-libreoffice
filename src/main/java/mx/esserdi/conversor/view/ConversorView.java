package mx.esserdi.conversor.view;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import org.gnome.adw.AboutDialog;
import org.gnome.adw.ActionRow;
import org.gnome.adw.Application;
import org.gnome.adw.ApplicationWindow;
import org.gnome.adw.Clamp;
import org.gnome.adw.HeaderBar;
import org.gnome.adw.StatusPage;
import org.gnome.adw.Toast;
import org.gnome.adw.ToastOverlay;
import org.gnome.adw.ToolbarView;
import org.gnome.gdk.DragAction;
import org.gnome.gio.File;
import org.gnome.glib.GLib;
import org.gnome.gtk.Align;
import org.gnome.gtk.Box;
import org.gnome.gtk.Button;
import org.gnome.gtk.DropDown;
import org.gnome.gtk.DropTarget;
import org.gnome.gtk.FileDialog;
import org.gnome.gtk.Image;
import org.gnome.gtk.ListBox;
import org.gnome.gtk.Orientation;
import org.gnome.gtk.ProgressBar;
import org.gnome.gtk.ScrolledWindow;
import org.gnome.gtk.SelectionMode;
import org.gnome.gtk.Stack;
import org.gnome.gtk.StackTransitionType;
import org.gnome.gtk.UriLauncher;
import org.javagi.base.GErrorException;

import mx.esserdi.conversor.service.ConversorService.Resultado;
import mx.esserdi.conversor.util.I18n;

/**
 * Interfaz gráfica del conversor.
 * GTK 4.22 + libadwaita 1.9 · Java-GI 0.15.
 */
public class ConversorView {

    // ---------- Formatos ----------

    private static final String[] OPCIONES = {
            I18n.t("formato.auto"),
            I18n.t("formato.odt"),
            I18n.t("formato.ods"),
            I18n.t("formato.odp"),
            I18n.t("formato.pdf")
    };

    private static final String[] EXT_OPCION = {
            null, "odt", "ods", "odp", "pdf"
    };

    // ---------- Comunicación con el controlador ----------

    public interface Listener {

        void onFilesSelected(List<Path> paths);

        void onFileRemoved(Path path);

        void onFolderSelected(Path path);

        void onConvert(String format);
    }

    private Listener listener;

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    // ---------- Estado de la interfaz ----------

    private ApplicationWindow window;
    private ToastOverlay toasts;
    private Stack stack;
    private ListBox listBox;
    private DropDown formato;
    private Button carpetaBtn;
    private Button convertBtn;
    private ProgressBar progress;

    private final Map<Path, Item> items = new LinkedHashMap<>();

    private Path outDir;
    private boolean ocupado;

    private String devNombre = "Cristian Escobedo";
    private String devWeb = "";
    private String devDonaciones = "";

    // ---------- Fila de archivo ----------

    private final class Item {

        final Path path;

        final ActionRow row = new ActionRow();

        final Image estado =
                Image.fromIconName("document-symbolic");

        Item(Path path) {

            this.path = path;

            row.setUseMarkup(false);
            row.setTitle(path.getFileName().toString());

            row.setSubtitle(
                    path.toAbsolutePath().getParent().toString()
            );

            row.addPrefix(
                    Image.fromIconName("x-office-document-symbolic")
            );

            var quitar = Button.fromIconName(
                    "edit-delete-symbolic"
            );

            quitar.addCssClass("flat");
            quitar.setValign(Align.CENTER);
            quitar.setTooltipText(I18n.t("ui.quitar"));

            quitar.onClicked(() -> {

                if (ocupado || listener == null) {
                    return;
                }

                listener.onFileRemoved(path);
            });

            estado.setMarginEnd(6);

            row.addSuffix(estado);
            row.addSuffix(quitar);
        }

        void trabajando() {

            row.setSubtitle(
                    I18n.t("estado.convirtiendo")
            );

            estado.setFromIconName(
                    "content-loading-symbolic"
            );
        }

        void mostrar(Resultado resultado) {

            row.setSubtitle(resultado.mensaje());

            estado.removeCssClass("success");
            estado.removeCssClass("error");

            if (resultado.ok()) {

                estado.setFromIconName(
                        "emblem-ok-symbolic"
                );

                estado.addCssClass("success");

            } else {

                estado.setFromIconName(
                        "dialog-error-symbolic"
                );

                estado.addCssClass("error");
            }
        }
    }

    // ---------- Construcción ----------

    public void construir(Application app) {

        cargarDesarrollador();

        window = new ApplicationWindow(app);

        window.setTitle(I18n.t("app.titulo"));
        window.setDefaultSize(760, 680);

        // Barra superior
        var header = new HeaderBar();

        var anadir = Button.fromIconName(
                "list-add-symbolic"
        );

        anadir.setTooltipText(
                I18n.t("ui.anadir")
        );

        anadir.onClicked(this::elegirArchivos);

        header.packStart(anadir);

        var acerca = Button.fromIconName(
                "help-about-symbolic"
        );

        acerca.setTooltipText(
                I18n.t("acerca.tooltip")
        );

        acerca.onClicked(this::mostrarAcerca);

        header.packEnd(acerca);

        var donar = Button.fromIconName(
                "xsi-emote-love-symbolic"
        );

        donar.setTooltipText(
                I18n.t("donar.tooltip")
        );

        donar.onClicked(() ->
                abrirEnlace(
                        devDonaciones,
                        I18n.t("acerca.donaciones")
                )
        );

        header.packEnd(donar);

        // Estado vacío
        var vacio = new StatusPage();

        vacio.setIconName("document-send-symbolic");
        vacio.setTitle(I18n.t("ui.vacioTitulo"));
        vacio.setDescription(I18n.t("ui.vacioDesc"));

        var elegir = Button.withLabel(
                I18n.t("ui.elegir")
        );

        elegir.addCssClass("suggested-action");
        elegir.addCssClass("pill");
        elegir.setHalign(Align.CENTER);

        elegir.onClicked(this::elegirArchivos);

        vacio.setChild(elegir);

        // Lista de documentos
        listBox = new ListBox();

        listBox.setSelectionMode(SelectionMode.NONE);
        listBox.addCssClass("boxed-list");

        var clampLista = new Clamp();

        clampLista.setMaximumSize(640);
        clampLista.setMarginTop(18);
        clampLista.setMarginBottom(18);
        clampLista.setMarginStart(12);
        clampLista.setMarginEnd(12);
        clampLista.setChild(listBox);

        var scroll = new ScrolledWindow();

        scroll.setVexpand(true);
        scroll.setChild(clampLista);

        // Stack
        stack = new Stack();

        stack.setTransitionType(
                StackTransitionType.CROSSFADE
        );

        stack.setVexpand(true);

        stack.addNamed(vacio, "vacio");
        stack.addNamed(scroll, "lista");

        // Arrastrar y soltar
        var drop = new DropTarget(
                File.getType(),
                DragAction.COPY
        );

        drop.onEnter((x, y) ->
                Set.of(DragAction.COPY)
        );

        drop.onDrop((valor, x, y) -> {

            try {

                var archivo = (File) valor.getObject();

                if (archivo != null
                        && archivo.getPath() != null
                        && listener != null) {

                    listener.onFilesSelected(
                            List.of(Path.of(archivo.getPath()))
                    );

                    return true;
                }

            } catch (Exception ignorada) {
                // Elemento no válido.
            }

            return false;
        });

        stack.addController(drop);

        // Barra inferior
        formato = DropDown.fromStrings(OPCIONES);

        formato.setValign(Align.CENTER);

        formato.setTooltipText(
                I18n.t("ui.formatoSalida")
        );

        carpetaBtn = Button.withLabel(
                I18n.t("ui.carpetaMisma")
        );

        carpetaBtn.setTooltipText(
                I18n.t("ui.carpetaDestino")
        );

        carpetaBtn.onClicked(this::elegirCarpeta);

        var restablecer = Button.fromIconName(
                "edit-undo-symbolic"
        );

        restablecer.addCssClass("flat");

        restablecer.setTooltipText(
                I18n.t("ui.junto")
        );

        restablecer.onClicked(() -> {

            outDir = null;

            carpetaBtn.setLabel(
                    I18n.t("ui.carpetaMisma")
            );

            if (listener != null) {
                listener.onFolderSelected(null);
            }
        });

        convertBtn = Button.withLabel(
                I18n.t("ui.convertir")
        );

        convertBtn.addCssClass("suggested-action");
        convertBtn.addCssClass("pill");
        convertBtn.setSensitive(false);

        convertBtn.onClicked(() -> {

            if (listener != null) {

                int indice = formato.getSelected();

                String extension = EXT_OPCION[indice];

                listener.onConvert(extension);
            }
        });

        var espacio = new Box(
                Orientation.HORIZONTAL,
                0
        );

        espacio.setHexpand(true);

        var fila = new Box(
                Orientation.HORIZONTAL,
                8
        );

        fila.append(formato);
        fila.append(carpetaBtn);
        fila.append(restablecer);
        fila.append(espacio);
        fila.append(convertBtn);

        progress = new ProgressBar();

        progress.setVisible(false);

        var barra = new Box(
                Orientation.VERTICAL,
                10
        );

        barra.setMarginTop(10);
        barra.setMarginBottom(12);
        barra.setMarginStart(12);
        barra.setMarginEnd(12);

        barra.append(progress);
        barra.append(fila);

        var clampBarra = new Clamp();

        clampBarra.setMaximumSize(640);
        clampBarra.setChild(barra);

        // Vista principal
        var vista = new ToolbarView();

        vista.addTopBar(header);
        vista.setContent(stack);
        vista.addBottomBar(clampBarra);

        toasts = new ToastOverlay();

        toasts.setChild(vista);

        window.setContent(toasts);

        refrescar();

        window.present();
    }

    // ---------- Actualización de la lista ----------

    public void refresh(List<Path> archivos) {

        // Eliminar filas que ya no existen en el controlador.
        var eliminar = items.keySet()
                .stream()
                .filter(path -> !archivos.contains(path))
                .toList();

        for (Path path : eliminar) {

            Item item = items.remove(path);

            listBox.remove(item.row);
        }

        // Agregar archivos nuevos.
        for (Path path : archivos) {

            if (!items.containsKey(path)) {

                Item item = new Item(path);

                items.put(path, item);

                listBox.append(item.row);
            }
        }

        refrescar();
    }

    private void refrescar() {

        stack.setVisibleChildName(
                items.isEmpty()
                        ? "vacio"
                        : "lista"
        );

        convertBtn.setSensitive(
                !items.isEmpty() && !ocupado
        );
    }

    public void setBusy(boolean busy) {

        ocupado = busy;

        refrescar();
    }

    public void setProgress(double fraction) {

        progress.setFraction(fraction);
    }

    public void setProgressVisible(boolean visible) {

        progress.setVisible(visible);
    }

    public void setFileWorking(Path path) {

        Item item = items.get(path);

        if (item != null) {
            item.trabajando();
        }
    }

    public void showFileResult(
            Path path,
            Resultado resultado
    ) {

        Item item = items.get(path);

        if (item != null) {
            item.mostrar(resultado);
        }
    }

    public void showFinished(int correctos, int total) {

        aviso(
                I18n.t("aviso.convertidos", correctos, total)
        );
    }

    public void showLibreOfficeMissing() {

        aviso(
                ConversorServiceMessage()
        );
    }

    private String ConversorServiceMessage() {

        return I18n.t(
                java.nio.file.Files.exists(Path.of("/.flatpak-info"))
                        ? "aviso.sinLOFlatpak"
                        : "aviso.sinLO"
        );
    }

    // ---------- Notificaciones ----------

    public void aviso(String texto) {

        toasts.addToast(
                new Toast(texto)
        );
    }

    // ---------- Acerca de ----------

    private void mostrarAcerca() {

        var acerca = new AboutDialog();

        acerca.setApplicationName(
                I18n.t("app.titulo")
        );

        acerca.setApplicationIcon(
                "mx.esserdi.Conversor"
        );

        acerca.setDeveloperName(devNombre);
        acerca.setVersion("1.0.0");

        acerca.setCopyright(
                "© 2026 " + devNombre + "\n\n" + I18n.t("acerca.license")
        );

        acerca.setComments(
                I18n.t("acerca.comentarios")
        );

        if (!devWeb.isEmpty()) {
            acerca.setWebsite(devWeb);
        }

        if (!devDonaciones.isEmpty()) {

            acerca.addLink(
                    I18n.t("acerca.donaciones"),
                    devDonaciones
            );
        }

        acerca.present(window);
    }

    /**
     * Lee desarrollador.properties.
     */
    private void cargarDesarrollador() {

        var props = new Properties();

        try (InputStream in =
                     ConversorView.class.getResourceAsStream(
                             "/mx/esserdi/conversor/desarrollador.properties"
                     )) {

            if (in != null) {

                props.load(
                        new InputStreamReader(
                                in,
                                StandardCharsets.UTF_8
                        )
                );
            }

        } catch (java.io.IOException ignorada) {
            // Se utilizan los valores predeterminados.
        }

        devNombre = props.getProperty(
                "nombre",
                "Cristian Escobedo"
        ).strip();

        devWeb = props.getProperty(
                "sitio_web",
                ""
        ).strip();

        devDonaciones = props.getProperty(
                "donaciones",
                ""
        ).strip();
    }

    // ---------- Enlaces externos ----------

    private void abrirEnlace(String url, String que) {

        if (url.isEmpty()) {

            aviso(
                    I18n.t("aviso.sinEnlace", que)
            );

            return;
        }

        new UriLauncher(url).launch(
                window,
                null,
                (origen, res, datos) -> { }
        );
    }

    // ---------- Selección de archivos ----------

    private void elegirArchivos() {

        var dialogo = new FileDialog();

        dialogo.setTitle(
                I18n.t("dialogo.documentos")
        );

        dialogo.openMultiple(
                window,
                null,
                (origen, res, datos) -> {

                    try {

                        var lista =
                                dialogo.openMultipleFinish(res);

                        var rutas = new ArrayList<Path>();

                        for (int i = 0; i < lista.getNItems(); i++) {

                            var archivo =
                                    (File) lista.getItem(i);

                            if (archivo != null
                                    && archivo.getPath() != null) {

                                rutas.add(
                                        Path.of(archivo.getPath())
                                );
                            }
                        }

                        if (listener != null) {
                            listener.onFilesSelected(rutas);
                        }

                    } catch (GErrorException cancelado) {
                        // El usuario cerró el diálogo.
                    }
                }
        );
    }

    // ---------- Selección de carpeta ----------

    private void elegirCarpeta() {

        var dialogo = new FileDialog();

        dialogo.setTitle(
                I18n.t("dialogo.carpeta")
        );

        dialogo.selectFolder(
                window,
                null,
                (origen, res, datos) -> {

                    try {

                        var archivo =
                                dialogo.selectFolderFinish(res);

                        outDir = Path.of(archivo.getPath());

                        carpetaBtn.setLabel(
                                outDir.getFileName() != null
                                        ? outDir.getFileName().toString()
                                        : "/"
                        );

                        if (listener != null) {
                            listener.onFolderSelected(outDir);
                        }

                    } catch (GErrorException cancelado) {
                        // Sin cambios.
                    }
                }
        );
    }

    // ---------- Hilo principal de GTK ----------

    /**
     * Ejecuta código en el hilo principal de GTK.
     */
    public void runOnUi(Runnable runnable) {

        GLib.idleAdd(
                GLib.PRIORITY_DEFAULT,
                () -> {

                    runnable.run();

                    return false;
                }
        );
    }
}
