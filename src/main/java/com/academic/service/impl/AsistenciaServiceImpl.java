package com.academic.service.impl;

import com.academic.model.Asistencia;
import com.academic.model.Matricula;
import com.academic.model.Sesion;
import com.academic.repository.AsistenciaRepository;
import com.academic.service.AsistenciaService;
import com.academic.service.Validaciones;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AsistenciaServiceImpl implements AsistenciaService {

    @Autowired
    private AsistenciaRepository repository;

    @Override
    public List<Asistencia> listar() {
        return repository.findAll();
    }

    @Override
    public List<Asistencia> listarPorSesion(Long sesionId) {
        return repository.findBySesionId(sesionId);
    }

    @Override
    public Map<Long, Long> contarPorSesion() {
        return repository.contarAgrupadoPorSesion().stream()
                .collect(Collectors.toMap(fila -> (Long) fila[0], fila -> (Long) fila[1]));
    }

    @Override
    public Optional<Asistencia> buscarPorId(Long id) {
        return repository.findById(id);
    }

    @Override
    public Asistencia guardar(Asistencia asistencia) {
        Validaciones.exigir(asistencia.getEstado() != null && ESTADOS.contains(asistencia.getEstado()),
                "El estado debe ser PRESENTE, AUSENTE o TARDANZA.");
        return repository.save(asistencia);
    }

    @Override
    public void eliminar(Long id) {
        repository.deleteById(id);
    }

    @Override
    @Transactional
    public void registrarMasivo(Sesion sesion, List<Matricula> matriculas, Map<Long, String> estados) {
        Map<Long, Asistencia> existentes = repository.findBySesionId(sesion.getId()).stream()
                .collect(Collectors.toMap(a -> a.getMatricula().getId(), Function.identity()));

        for (Matricula matricula : matriculas) {
            String estado = estados.get(matricula.getId());
            if (estado == null) continue;
            Asistencia asistencia = existentes.get(matricula.getId());
            if (asistencia == null) {
                asistencia = new Asistencia();
                asistencia.setSesion(sesion);
                asistencia.setMatricula(matricula);
            }
            asistencia.setEstado(estado);
            guardar(asistencia);
        }
    }
}