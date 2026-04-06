package cl.metacontrol.codelco.domain;

import cl.metacontrol.codelco.dto.ProcessErrorDTO;
import cl.metacontrol.codelco.dto.ProcessingReportDTO;
import cl.metacontrol.codelco.repository.MetadataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DataProcessingService {

    private final MetadataRepository metadataRepository;
    private final ProcessDataCommand processDataCommand;

    private boolean isNullOrBlank(String s) {
        return s == null || s.isBlank();
    }


    public ProcessingReportDTO processPendingData(int limit, int batchSize) {
        log.info("Iniciando procesamiento de datos, limite {} y batchSize {}...", limit, batchSize);

        List<ProcessErrorDTO> errors = new ArrayList<>();
        int successfulCount = 0;
        int failedCount = 0;
        int processedTotal = 0;
        int ignoredCount = 0;

        while (processedTotal < limit) {
            int currentBatchSize = Math.min(batchSize, limit - processedTotal);
            List<MetadataRecord> pendingData = metadataRepository.findRecordsToProcess(currentBatchSize);

            if (pendingData.isEmpty()) {
                log.info("No se encontraron mas registros pendientes.");
                break;
            }

            for (MetadataRecord data : pendingData) {

                try {
                    boolean success = processDataCommand.execute(data);
                    if (success) {
                        successfulCount++;
                    } else {
                        failedCount++;
                        errors.add(ProcessErrorDTO.builder()
                                .id(data.getId())
                                .fileName(data.getNoDocumento())
                                .error("Error durante la ejecucion del comando")
                                .build());
                    }
                } catch (Exception e) {
                    failedCount++;
                    errors.add(ProcessErrorDTO.builder()
                            .id(data.getId())
                            .fileName(data.getNoDocumento())
                            .error(e.getMessage())
                            .build());
                }

                processedTotal++;
                if (processedTotal >= limit) break;
            }
        }

        log.info("Procesamiento terminado. Exitosos: {}, Fallidos: {}, Ignorados: {}",
                successfulCount, failedCount, ignoredCount);

        return ProcessingReportDTO.builder()
                .totalProcessed(processedTotal)
                .successful(successfulCount)
                .failed(failedCount)
                .errors(errors)
                .build();
    }
}