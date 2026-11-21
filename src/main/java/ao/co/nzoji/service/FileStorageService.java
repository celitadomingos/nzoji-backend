package ao.co.nzoji.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FileStorageService {

    // =====================================
    // CONFIGURAÇÕES
    // =====================================

    private static final long MAX_IMAGE_SIZE =
            2 * 1024 * 1024;

    private static final long MAX_PDF_SIZE =
            5 * 1024 * 1024;

    private final Path rootDirectory;

    public FileStorageService(
            @Value("${nzoji.upload.dir:uploads}")
            String uploadDirectory) {

        this.rootDirectory = Paths.get(uploadDirectory)
                .toAbsolutePath()
                .normalize();
    }

    // =====================================
    // GUARDAR IMAGEM
    // =====================================

    public String saveImage(
            MultipartFile file,
            String folder) {

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selecciona uma imagem."
            );
        }

        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A imagem não pode ultrapassar 2 MB."
            );
        }

        String extension = detectImageExtension(file);

        Path directory = resolveFolder(folder);

        String filename =
                UUID.randomUUID() + "." + extension;

        Path destination = directory.resolve(filename);

        try {
            Files.createDirectories(directory);

            try (InputStream input = file.getInputStream()) {
                Files.copy(
                        input,
                        destination,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }

            return folder + "/" + filename;

        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Não foi possível guardar a imagem.",
                    e
            );
        }
    }

    // =====================================
    // GUARDAR DOCUMENTO PDF
    // =====================================

    public String savePdf(
            MultipartFile file,
            String folder) {

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selecciona um documento PDF."
            );
        }

        if (file.getSize() > MAX_PDF_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O documento não pode ultrapassar 5 MB."
            );
        }

        // Verificar a assinatura inicial do PDF
        try (InputStream input = file.getInputStream()) {

            byte[] header = input.readNBytes(5);

            if (header.length != 5
                    || header[0] != '%'
                    || header[1] != 'P'
                    || header[2] != 'D'
                    || header[3] != 'F'
                    || header[4] != '-') {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Formato inválido. Utiliza PDF."
                );
            }

        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Não foi possível ler o documento.",
                    e
            );
        }

        Path directory = resolveFolder(folder);

        String filename = UUID.randomUUID() + ".pdf";

        Path destination = directory.resolve(filename);

        try {
            Files.createDirectories(directory);

            try (InputStream input = file.getInputStream()) {
                Files.copy(
                        input,
                        destination,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }

            return folder + "/" + filename;

        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Não foi possível guardar o documento.",
                    e
            );
        }
    }

    // =====================================
    // CONSULTAR FICHEIRO
    // =====================================

    public Resource load(String storedPath) {

        Path path = resolveStoredPath(storedPath);

        try {
            Resource resource =
                    new UrlResource(path.toUri());

            if (!resource.exists()
                    || !resource.isReadable()) {

                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Ficheiro não encontrado."
                );
            }

            return resource;

        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Não foi possível consultar o ficheiro.",
                    e
            );
        }
    }

    // =====================================
    // ELIMINAR FICHEIRO
    // =====================================

    public void delete(String storedPath) {

        if (storedPath == null || storedPath.isBlank()) {
            return;
        }

        Path path = resolveStoredPath(storedPath);

        try {
            Files.deleteIfExists(path);

        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Não foi possível eliminar o ficheiro.",
                    e
            );
        }
    }

    // =====================================
    // VALIDAR PASTA
    // =====================================

    private Path resolveFolder(String folder) {

        if (folder == null
                || !folder.matches("[a-zA-Z0-9_-]+")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Pasta de armazenamento inválida."
            );
        }

        Path directory = rootDirectory
                .resolve(folder)
                .normalize();

        if (!directory.startsWith(rootDirectory)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Caminho inválido."
            );
        }

        return directory;
    }

    // =====================================
    // VALIDAR CAMINHO DO FICHEIRO
    // =====================================

    private Path resolveStoredPath(String storedPath) {

        if (storedPath == null ||
                !storedPath.matches(
                    "[a-zA-Z0-9_-]+/[a-fA-F0-9-]+\\.(jpg|png|webp|pdf)"
                )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Referência do ficheiro inválida."
            );
        }

        Path path = rootDirectory
                .resolve(storedPath)
                .normalize();

        if (!path.startsWith(rootDirectory)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Caminho inválido."
            );
        }

        return path;
    }

    // =====================================
    // IDENTIFICAR FORMATO DA IMAGEM
    // =====================================

    private String detectImageExtension(
            MultipartFile file) {

        try (InputStream input = file.getInputStream()) {

            byte[] header = input.readNBytes(12);

            // JPG
            if (header.length >= 3
                    && (header[0] & 0xFF) == 0xFF
                    && (header[1] & 0xFF) == 0xD8
                    && (header[2] & 0xFF) == 0xFF) {

                return "jpg";
            }

            // PNG
            if (header.length >= 8
                    && (header[0] & 0xFF) == 0x89
                    && header[1] == 0x50
                    && header[2] == 0x4E
                    && header[3] == 0x47
                    && header[4] == 0x0D
                    && header[5] == 0x0A
                    && header[6] == 0x1A
                    && header[7] == 0x0A) {

                return "png";
            }

            // WEBP
            if (header.length >= 12
                    && header[0] == 'R'
                    && header[1] == 'I'
                    && header[2] == 'F'
                    && header[3] == 'F'
                    && header[8] == 'W'
                    && header[9] == 'E'
                    && header[10] == 'B'
                    && header[11] == 'P') {

                return "webp";
            }

        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Não foi possível ler a imagem.",
                    e
            );
        }

        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Formato inválido. Utiliza JPG, PNG ou WEBP."
        );
    }
}