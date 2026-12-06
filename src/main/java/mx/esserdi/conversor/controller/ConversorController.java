package mx.esserdi.conversor.controller;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.gnome.adw.Application;

import mx.esserdi.conversor.service.ConversorService;
import mx.esserdi.conversor.service.ConversorService.Resultado;
import mx.esserdi.conversor.view.ConversorView;

/**
 * Controlador principal de la aplicación.
 */
public class ConversorController {

    private final ConversorView view;
    private final ConversorService service;

    private final List<Path> archivos = new ArrayList<>();

    private Path outputDirectory;

    private boolean ocupado;

    public ConversorController(
            ConversorView view,
            ConversorService service
    ) {

        this.view = view;
        this.service = service;

        configurarEventos();
    }

    // ---------- Inicialización ----------

    public void start(Application app) {

        view.construir(app);
    }

    // ---------- Eventos de la interfaz ----------

    private void configurarEventos() {

        view.setListener(new ConversorView.Listener() {

            @Override
            public void onFilesSelected(List<Path> paths) {

                addFiles(paths);
            }

            @Override
            public void onFileRemoved(Path path) {

                if (ocupado) {
                    return;
                }

                archivos.remove(path);

                view.refresh(archivos);
            }

            @Override
            public void onFolderSelected(Path path) {

                outputDirectory = path;
            }

            @Override
            public void onConvert(String format) {

                convert(format);
            }
        });
    }

    // ---------- Archivos ----------

    private void addFiles(List<Path> paths) {

        if (ocupado) {
            return;
        }

        for (Path path : paths) {

            if (path == null || !Files.isRegularFile(path)) {
                continue;
            }

            if (!archivos.contains(path)) {
                archivos.add(path);
            }
        }

        view.refresh(archivos);
    }

    // ---------- Conversión ----------

    private void convert(String format) {

        if (ocupado || archivos.isEmpty()) {
            return;
        }

        ocupado = true;

        view.setBusy(true);
        view.setProgress(0);
        view.setProgressVisible(true);

        // Copia del lote para evitar cambios durante la conversión.
        final List<Path> lote = List.copyOf(archivos);

        final Path destino = outputDirectory;

        Thread hilo = new Thread(() -> {

            // Buscar LibreOffice una sola vez por lote.
            List<String> soffice = service.buscarSoffice();

            if (soffice == null) {

                view.runOnUi(() -> {

                    ocupado = false;

                    view.setBusy(false);
                    view.setProgressVisible(false);

                    view.showLibreOfficeMissing();
                });

                return;
            }

            int total = lote.size();

            int correctos = 0;

            for (int i = 0; i < total; i++) {

                final Path archivo = lote.get(i);

                final int actual = i + 1;

                final double fraccion =
                        (double) actual / total;

                // Mostrar estado de conversión.
                view.runOnUi(() ->
                        view.setFileWorking(archivo)
                );

                // Ejecutar conversión fuera del hilo GTK.
                Resultado resultado = service.convertirUno(
                        soffice,
                        archivo,
                        format,
                        destino
                );

                if (resultado.ok()) {
                    correctos++;
                }

                final Resultado resultadoFinal = resultado;

                // Actualizar resultado y progreso.
                view.runOnUi(() -> {

                    view.showFileResult(
                            archivo,
                            resultadoFinal
                    );

                    view.setProgress(fraccion);
                });
            }

            final int finalCorrectos = correctos;
            final int finalTotal = total;

            // Finalizar en el hilo principal de GTK.
            view.runOnUi(() -> {

                ocupado = false;

                view.setBusy(false);
                view.setProgressVisible(false);

                view.showFinished(
                        finalCorrectos,
                        finalTotal
                );
            });

        }, "conversion");

        hilo.setDaemon(true);
        hilo.start();
    }
}
