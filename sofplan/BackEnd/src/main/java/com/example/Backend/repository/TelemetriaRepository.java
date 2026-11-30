package com.example.Backend.repository;

import com.example.Backend.model.Telemetria;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelemetriaRepository extends JpaRepository<Telemetria, Long> {

    List<Telemetria> findTop20ByOrderByDataHoraDesc(); // últimos eventos de upload/processamento
}
