package com.academic.service;

/**
 * Reglas de formato compartidas por los servicios.
 * Repiten en el servidor las validaciones que los formularios hacen en el navegador.
 * Las que pertenecen a un campo lanzan {@link ValidacionException} para mostrarse junto a ese campo.
 */
public final class Validaciones {

    public static final String SOLO_LETRAS = "^[A-Za-záéíóúÁÉÍÓÚñÑ\\s]+$";
    public static final String DNI = "^\\d{8}$";
    public static final String TELEFONO = "^\\d{9}$";
    public static final String EMAIL_INSTITUCIONAL = "^[a-zA-Z0-9._%+\\-]+@academico\\.com$";

    private Validaciones() {
    }

    public static void exigir(boolean condicion, String mensaje) {
        if (!condicion) throw new IllegalArgumentException(mensaje);
    }

    /** Igual que {@link #exigir}, pero el error queda asociado a un campo del formulario. */
    public static void exigir(boolean condicion, String campo, String mensaje) {
        if (!condicion) throw new ValidacionException(campo, mensaje);
    }

    public static boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

    public static boolean coincide(String valor, String regex) {
        return !vacio(valor) && valor.matches(regex);
    }

    /** Un valor nulo se considera válido: el campo es opcional. */
    public static boolean enRango(Integer valor, int min, int max) {
        return valor == null || (valor >= min && valor <= max);
    }

    /** Quita espacios al inicio y al final; un texto vacío queda como null. */
    public static String limpiar(String valor) {
        return vacio(valor) ? null : valor.trim();
    }

    public static void nombreYApellido(String nombre, String apellido) {
        exigir(coincide(nombre, SOLO_LETRAS) && nombre.length() <= 100, "nombre",
                "El nombre solo puede contener letras y espacios.");
        exigir(coincide(apellido, SOLO_LETRAS) && apellido.length() <= 100, "apellido",
                "El apellido solo puede contener letras y espacios.");
    }

    /** Datos comunes de estudiantes y docentes. */
    public static void persona(String nombre, String apellido, String dni, String email, String telefono) {
        nombreYApellido(nombre, apellido);
        exigir(coincide(dni, DNI), "dni", "El DNI debe tener exactamente 8 dígitos numéricos.");
        exigir(coincide(email, EMAIL_INSTITUCIONAL) && email.length() <= 150, "email",
                "El email debe tener el formato nombre@academico.com");
        exigir(vacio(telefono) || telefono.matches(TELEFONO), "telefono",
                "El teléfono debe tener exactamente 9 dígitos numéricos.");
    }
}