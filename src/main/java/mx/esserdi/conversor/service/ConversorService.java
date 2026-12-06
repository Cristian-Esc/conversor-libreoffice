
package mx.esserdi.conversor.service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import mx.esserdi.conversor.util.I18n;

/**
 * Servicio encargado de realizar las conversiones
 * utilizando LibreOffice.
 */
public class ConversorService {

    private static final Set<String> TEXTO = Set.of(
            "doc", "docx", "dot", "dotx", "rtf",
            "txt", "html", "htm", "wpd", "wps"
    );

    private static final Set<String> HOJA = Set.of(
            "xls", "xlsx", "xlsm", "csv", "tsv"
    );

    private static final Set<String> PRESENTACION = Set.of(
            "ppt", "pptx", "pps", "ppsx"
    );

    private static final String PERFIL_LO =
            Path.of(
                    System.getProperty("java.io.tmpdir"),
                    "conversor-lo-perfil"
            ).toUri().toString();

    private static final boolean EN_FLATPAK =
            Files.exists(Path.of("/.flatpak-info"));

    public record Resultado(boolean ok, String mensaje) { }

    /**
     * Indica si la aplicación se ejecuta dentro de Flatpak.
     */
    public boolean isFlatpak() {
        return EN_FLATPAK;
    }

    /**
     * Busca LibreOffice y devuelve el comando necesario
     * para ejecutarlo.
     */
    public List<String> buscarSoffice() {

        if (EN_FLATPAK) {

            List<String> host = List.of(
                    "flatpak-spawn",
                    "--host"
            );

            for (String nombre : List.of("soffice", "libreoffice")) {

                if (funciona(unir(
                        host,
                        "sh",
                        "-c",
                        "command -v " + nombre
                ))) {
                    return unir(host, nombre);
                }
            }

            if (funciona(unir(
                    host,
                    "flatpak",
                    "info",
                    "org.libreoffice.LibreOffice"
            ))) {
                return unir(
                        host,
                        "flatpak",
                        "run",
                        "--command=soffice",
                        "org.libreoffice.LibreOffice"
                );
            }

            return null;
        }

        var candidatos = new ArrayList<String>();

        String path = System.getenv("PATH");

        if (path != null) {

            for (String dir : path.split(File.pathSeparator)) {

                candidatos.add(dir + "/soffice");
                candidatos.add(dir + "/libreoffice");
            }
        }

        candidatos.add("/usr/lib/libreoffice/program/soffice");
        candidatos.add("/opt/libreoffice/program/soffice");

        for (String candidato : candidatos) {

            if (Files.isExecutable(Path.of(candidato))) {
                return List.of(candidato);
            }
        }

        return null;
    }

    /**
     * Convierte un documento individual.
     *
     * @param soffice comando de LibreOffice
     * @param entrada documento original
     * @param forzado extensión seleccionada; null significa automático
     * @param outDir carpeta de salida; null significa carpeta original
     */
    public Resultado convertirUno(
            List<String> soffice,
            Path entrada,
            String forzado,
            Path outDir
    ) {

        String ext = forzado != null
                ? forzado
                : destinoAuto(entrada);

        if (ext == null) {
            return new Resultado(
                    false,
                    I18n.t("res.noCompatible")
            );
        }

        Path dir = outDir != null
                ? outDir
                : entrada.toAbsolutePath().getParent();

        Path salida = dir.resolve(
                nombreSinExtension(entrada) + "." + ext
        );

        if (salida.equals(entrada.toAbsolutePath())) {
            return new Resultado(
                    false,
                    I18n.t("res.sobrescribe")
            );
        }

        try {

            Files.createDirectories(dir);

            var pb = new ProcessBuilder(
                    unir(
                            soffice,
                            "-env:UserInstallation=" + PERFIL_LO,
                            "--headless",
                            "--norestore",
                            "--convert-to",
                            ext,
                            "--outdir",
                            dir.toString(),
                            entrada.toAbsolutePath().toString()
                    )
            );

            pb.redirectErrorStream(true);
            pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);

            Process proceso = pb.start();

            if (!proceso.waitFor(180, TimeUnit.SECONDS)) {

                proceso.destroyForcibly();

                return new Resultado(
                        false,
                        I18n.t("res.tiempo")
                );
            }

            if (proceso.exitValue() == 0 && Files.exists(salida)) {

                return new Resultado(
                        true,
                        I18n.t(
                                "res.guardado",
                                salida.getFileName(),
                                dir
                        )
                );
            }

            return new Resultado(
                    false,
                    I18n.t("res.falloLO")
            );

        } catch (Exception e) {

            return new Resultado(
                    false,
                    I18n.t("res.error", e.getMessage())
            );
        }
    }

    /**
     * Determina el formato de destino según la extensión original.
     */
    private String destinoAuto(Path path) {

        String ext = extension(path);

        if (TEXTO.contains(ext)) {
            return "odt";
        }

        if (HOJA.contains(ext)) {
            return "ods";
        }

        if (PRESENTACION.contains(ext)) {
            return "odp";
        }

        return null;
    }

    private String extension(Path path) {

        String nombre = path.getFileName().toString();

        int indice = nombre.lastIndexOf('.');

        return indice < 0
                ? ""
                : nombre.substring(indice + 1).toLowerCase(Locale.ROOT);
    }

    private String nombreSinExtension(Path path) {

        String nombre = path.getFileName().toString();

        int indice = nombre.lastIndexOf('.');

        return indice <= 0
                ? nombre
                : nombre.substring(0, indice);
    }

    /**
     * Une el comando base con sus argumentos adicionales.
     */
    private List<String> unir(
            List<String> base,
            String... extra
    ) {

        var lista = new ArrayList<>(base);

        lista.addAll(List.of(extra));

        return lista;
    }

    /**
     * Comprueba si un comando se puede ejecutar.
     */
    private boolean funciona(List<String> comando) {

        try {

            Process proceso = new ProcessBuilder(comando)
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .start();

            if (!proceso.waitFor(20, TimeUnit.SECONDS)) {

                proceso.destroyForcibly();

                return false;
            }

            return proceso.exitValue() == 0;

        } catch (Exception e) {
            return false;
        }
    }
}
