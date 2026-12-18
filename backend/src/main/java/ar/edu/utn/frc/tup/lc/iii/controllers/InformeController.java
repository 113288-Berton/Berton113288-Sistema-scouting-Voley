package ar.edu.utn.frc.tup.lc.iii.controllers;

import ar.edu.utn.frc.tup.lc.iii.services.InformeExcelService;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/scouting/partidos")
public class InformeController {
    private final InformeExcelService informes;
    public InformeController(InformeExcelService informes){this.informes=informes;}
    @GetMapping("/{id}/informe.xlsx")
    public ResponseEntity<byte[]> descargar(@PathVariable Long id){
        byte[] archivo=informes.generar(id);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\"seis-en-juego-partido-"+id+".xlsx\"")
            .body(archivo);
    }
}
