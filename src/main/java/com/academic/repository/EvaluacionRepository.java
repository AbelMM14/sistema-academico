package com.academic.repository;

import com.academic.model.Evaluacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EvaluacionRepository extends JpaRepository<Evaluacion, Long> {
    List<Evaluacion> findByMatriculaId(Long matriculaId);
    List<Evaluacion> findByMatriculaIdOrderByFechaAsc(Long matriculaId);

    @Query("select e from Evaluacion e join e.matricula m join m.cursoPeriodo cp where cp.docente.usuario.id = :usuarioId or exists (select a.id from AsignacionDocente a where a.cursoPeriodo = cp and a.docente.usuario.id = :usuarioId)")
    List<Evaluacion> findByDocenteUsuarioId(@Param("usuarioId") Long usuarioId);

}
