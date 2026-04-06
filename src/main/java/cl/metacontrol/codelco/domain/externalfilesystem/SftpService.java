package cl.metacontrol.codelco.domain.externalfilesystem;

import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.Optional;

public interface SftpService {
    /**
     * Verifica si un archivo existe en el servidor SFTP y lo descarga en Base64.
     * @param fileName Nombre del archivo a buscar.
     * @return El archivo codificado en Base64 si existe.
     */
    Optional<String> getFileAsBase64(String fileName);
    Optional<Long> getFileSize(String fileName);
    InputStream getFileStream(String nombreArchivo) throws FileNotFoundException;
    boolean deleteFileIfExists(String fileName);
}
