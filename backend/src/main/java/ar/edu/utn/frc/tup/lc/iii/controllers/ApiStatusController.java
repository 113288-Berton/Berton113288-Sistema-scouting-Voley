package ar.edu.utn.frc.tup.lc.iii.controllers;

import ar.edu.utn.frc.tup.lc.iii.dtos.ApiStatusDto;
import ar.edu.utn.frc.tup.lc.iii.services.ApiStatusService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ApiStatusController {

    private final ApiStatusService apiStatusService;

    public ApiStatusController(ApiStatusService apiStatusService) {
        this.apiStatusService = apiStatusService;
    }

    @GetMapping("/health")
    public ApiStatusDto getHealth() {
        return apiStatusService.getStatus();
    }
}
