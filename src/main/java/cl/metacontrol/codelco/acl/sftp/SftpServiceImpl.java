package cl.metacontrol.codelco.acl.sftp;

import cl.metacontrol.codelco.domain.externalfilesystem.SftpService;
import lombok.extern.slf4j.Slf4j;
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

    @Override
    public boolean deleteFileIfExists(String fullPath) {
        if (fullPath == null || fullPath.isBlank()) {
            log.warn("La ruta proporcionada está vacía o es nula");
            return false;
        }

        try {
            Path path = Path.of(fullPath);
            Path directory = path.getParent();
            String fileName = path.getFileName().toString();

            try (Stream<Path> stream = Files.list(directory)) {
                Optional<Path> match = stream
                        .filter(Files::isRegularFile)
                        .filter(p -> p.getFileName().toString().contains(fileName))
                        .findFirst();

                if (match.isPresent()) {
                    Files.delete(match.get());
                    log.info("Archivo eliminado exitosamente: {}", match.get().getFileName());
                    return true;
                }
            }
            return false;
        } catch (IOException e) {
            log.error("Error al intentar eliminar el archivo en '{}': {}", fullPath, e.getMessage());
            return false;
        }
    }

    @Override
    public InputStream getFileStream(String fullPath) throws FileNotFoundException {
        if (fullPath == null || fullPath.isBlank()) throw new FileNotFoundException("Ruta nula");

        try {
            Path path = Path.of(fullPath);
            Path directory = path.getParent();
            String fileName = path.getFileName().toString();

            // Usamos un Stream para buscar el archivo por coincidencia de nombre
            try (Stream<Path> stream = Files.list(directory)) {
                Optional<Path> match = stream
                        .filter(Files::isRegularFile)
                        .filter(p -> p.getFileName().toString().contains(fileName))
                        .findFirst();

                if (match.isEmpty()) {
                    throw new FileNotFoundException("Archivo no encontrado en la ruta: " + fullPath);
                }

                return Files.newInputStream(match.get());
            }
        } catch (IOException e) {
            log.error("Error al obtener stream para '{}': {}", fullPath, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    @Override
    public Optional<Long> getFileSize(String fullPath) {
        if (fullPath == null || fullPath.isBlank()) return Optional.empty();

        try {
            Path path = Path.of(fullPath);
            Path directory = path.getParent();
            String fileName = path.getFileName().toString();

            if (!Files.isDirectory(directory)) return Optional.empty();

            try (Stream<Path> stream = Files.list(directory)) {
                Optional<Path> match = stream
                        .filter(Files::isRegularFile)
                        .filter(p -> p.getFileName().toString().contains(fileName))
                        .findFirst();

                return match.isPresent() ? Optional.of(Files.size(match.get())) : Optional.empty();
            }
        } catch (IOException e) {
            log.warn("No se pudo obtener el tamaño para '{}': {}", fullPath, e.toString());
            return Optional.empty();
        }
    }

    @Override
    public Optional<String> getFileAsBase64(String fullPath) {
        if (fullPath == null || fullPath.isBlank()) return Optional.empty();

        try {
            Path path = Path.of(fullPath);
            Path directory = path.getParent();
            String fileName = path.getFileName().toString();

            if (!Files.isDirectory(directory)) return Optional.empty();

            try (Stream<Path> stream = Files.list(directory)) {
                Optional<Path> match = stream
                        .filter(Files::isRegularFile)
                        .filter(p -> p.getFileName().toString().contains(fileName))
                        .findFirst();

                if (match.isEmpty()) return Optional.empty();

                byte[] bytes = Files.readAllBytes(match.get());
                return Optional.of(Base64.getEncoder().encodeToString(bytes));
            }
        } catch (IOException e) {
            log.warn("Error leyendo archivo para Base64 en '{}': {}", fullPath, e.toString());
            return Optional.empty();
        }
    }
}