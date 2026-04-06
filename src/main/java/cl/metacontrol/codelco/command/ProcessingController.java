package cl.metacontrol.codelco.command;

import cl.metacontrol.codelco.acl.login.LoginAconex;
import cl.metacontrol.codelco.domain.DataProcessingService;
import cl.metacontrol.codelco.dto.ProcessingReportDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/process")
@RequiredArgsConstructor
@Slf4j
public class ProcessingController {

    private final DataProcessingService dataProcessingService;
    private final LoginAconex loginAconex;

    @PostMapping("/run")
    public ResponseEntity<ProcessingReportDTO> runProcess(
            @RequestParam(defaultValue = "100") int limit,
            @RequestParam(defaultValue = "10") int batchSize) {
        var t1 = System.currentTimeMillis();
        ProcessingReportDTO report = dataProcessingService.processPendingData(limit, batchSize);
        long segundos = (System.currentTimeMillis() - t1) / 1000;
        log.info("Procesamiento completado en {} segundos", segundos);
        return ResponseEntity.ok(report);
    }

    @GetMapping("/login")
    public String obtenerToken(){

        String token = loginAconex.obtenerTokenAconex().block();
        System.out.println(token);
        return token;

    }


}
