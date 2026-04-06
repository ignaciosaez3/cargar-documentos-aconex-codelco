package cl.metacontrol.codelco.acl.sftp;

import cl.metacontrol.codelco.domain.externalfilesystem.SftpService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Optional;
import java.util.stream.Stream;

@Slf4j
@Service
public class SftpServiceImpl implements SftpService {

    private final Path baseDir;

    public SftpServiceImpl(@Value("${sftp.path}") String path) {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("sftp.path must not be null/blank");
        }
        this.baseDir = Path.of(path).toAbsolutePath().normalize();
    }

    @Override
    public boolean deleteFileIfExists(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            log.warn("El nombre del archivo proporcionado esta vacio o es nulo");
            return false;
        }

        try (Stream<Path> stream = Files.list(baseDir)) {
            Optional<Path> match = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().contains(fileName))
                    .findFirst();

            if (match.isPresent()) {
                Path fileToDelete = match.get();
                Files.delete(fileToDelete);
                log.info("Archivo eliminado exitosamente: {}", fileToDelete.getFileName());
                return true;
            }

            log.debug("No se encontro coincidencia para eliminar: {}", fileName);
            return false;

        } catch (IOException e) {
            log.error("Error al intentar eliminar el archivo '{}' en {}: {}", fileName, baseDir, e.getMessage());
            return false;
        }
    }
    @Override
    public InputStream getFileStream( String nombreArchivo) throws FileNotFoundException {

        try (Stream<Path> stream = Files.list(baseDir)) {

            Optional<Path> match = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().contains(nombreArchivo))
                    .findFirst();

            if (match.isEmpty()) {
                throw new FileNotFoundException("Archivo no encontrado: " + nombreArchivo);
            }

            return Files.newInputStream(match.get());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Optional<Long> getFileSize(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return Optional.empty();
        }

        if (!Files.isDirectory(baseDir)) {
            log.warn("Configured sftp.path is not a directory: {}", baseDir);
            return Optional.empty();
        }

        try (Stream<Path> stream = Files.list(baseDir)) {
            Optional<Path> match = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().contains(fileName)) // substring match
                    .findFirst();

            if (match.isEmpty()) {
                return Optional.empty();
            }

            return Optional.of(Files.size(match.get()));

        } catch (IOException e) {
            log.warn("Failed checking file size from {} for token '{}': {}", baseDir, fileName, e.toString());
            return Optional.empty();
        }
    }



    @Override
    public Optional<String> getFileAsBase64(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return Optional.empty();
        }

        if (!Files.isDirectory(baseDir)) {
            log.warn("Configured sftp.path is not a directory: {}", baseDir);
            return Optional.empty();
        }

        try (Stream<Path> stream = Files.list(baseDir)) {
            Optional<Path> match = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().contains(fileName)) // substring match
                    .findFirst();

            if (match.isEmpty()) {
                return Optional.empty();
            }

            byte[] bytes = Files.readAllBytes(match.get());
            return Optional.of(Base64.getEncoder().encodeToString(bytes));
        } catch (IOException e) {
            log.warn("Failed reading file from {} for token '{}': {}", baseDir, fileName, e.toString());
            return Optional.empty();
        }
    }
}
