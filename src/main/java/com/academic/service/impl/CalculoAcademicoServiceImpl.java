package com.academic.service.impl;

import com.academic.model.ComponenteEvaluacion;
import com.academic.repository.ComponenteEvaluacionRepository;
import com.academic.repository.EvaluacionRepository;
import com.academic.service.CalculoAcademicoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class CalculoAcademicoServiceImpl implements CalculoAcademicoService {

    @Autowired
    private ComponenteEvaluacionRepository componentes;

    @Autowired
    private EvaluacionRepository calificaciones;

    @Override
    public Double promedio(Long matriculaId, Long seccionId, boolean cierre) {
        List<ComponenteEvaluacion> lista = componentes.findByCursoPeriodoIdOrderByNombreAsc(seccionId);
        var notas = calificaciones.findByMatriculaId(matriculaId);
        double total = 0;
        double pesoConNotas = 0;

        for (ComponenteEvaluacion c : lista) {
            var e = notas.stream()
                    .filter(n -> n.getComponente() != null && c.getId().equals(n.getComponente().getId()))
                    .findFirst();
            if (e.isPresent()) {
                total += e.get().getNota() * c.getPeso();
                pesoConNotas += c.getPeso();
            }
        }

        if (pesoConNotas == 0) {
            return cierre ? 0.0 : null;
        }

        double divisor = cierre ? 100 : pesoConNotas;
        return BigDecimal.valueOf(total / divisor).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}