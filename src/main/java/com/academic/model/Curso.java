package com.academic.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "curso")
@Data
@NoArgsConstructor
public class Curso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JdbcTypeCode(SqlTypes.INTEGER)
    private Long id;

    @NotBlank(message = "El nombre del curso es obligatorio.")
    @Size(min = 3, max = 150, message = "El nombre debe tener entre 3 y 150 caracteres.")
    @Column(nullable = false, length = 150)
    private String nombre;

    @NotBlank(message = "El código es obligatorio.")
    @Pattern(regexp = "^[A-Za-z0-9\\-]{2,20}$", message = "Código inválido: usa de 2 a 20 letras, números o guiones.")
    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @NotNull(message = "Los créditos son obligatorios.")
    @Min(value = 1, message = "Los créditos deben estar entre 1 y 10.")
    @Max(value = 10, message = "Los créditos deben estar entre 1 y 10.")
    private Integer creditos;

    @NotNull(message = "El ciclo es obligatorio.")
    @Min(value = 1, message = "El ciclo debe estar entre 1 y 10.")
    @Max(value = 10, message = "El ciclo debe estar entre 1 y 10.")
    private Integer ciclo;

    @NotNull(message = "Las horas son obligatorias.")
    @Min(value = 1, message = "Las horas deben ser al menos 1.")
    @Max(value = 200, message = "Las horas no pueden superar 200.")
    private Integer horas;
}