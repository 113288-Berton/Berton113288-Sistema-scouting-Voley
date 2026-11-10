package ar.edu.utn.frc.tup.lc.iii.services;

import ar.edu.utn.frc.tup.lc.iii.dtos.ApiStatusDto;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class ApiStatusService {

    public ApiStatusDto getStatus() {
        return new ApiStatusDto("disponible", "scouting-voley-api", Instant.now());
    }
}
