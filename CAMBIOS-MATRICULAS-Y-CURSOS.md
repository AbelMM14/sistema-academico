# Cambios en la navegación académica

- El panel del estudiante muestra los cursos y las tarjetas; el promedio y la cantidad de cursos activos se calculan a partir del periodo marcado ACTIVO. Si se desea trabajar con 2026-II, debe estar marcado como ACTIVO en la base de datos.
- El historial filtra por periodo. Para el docente primero se selecciona una sección propia y luego uno de sus estudiantes; solo aparecen resultados de esa sección.
- Desde cada sección se accede a contenido, calificaciones y sesiones con asistencia. Solo el administrador puede crear, editar o eliminar sesiones. Los docentes acceden exclusivamente a sus secciones asignadas.
- Matrículas muestra un grupo por estudiante y periodo. Los filtros de curso, sección y estado afectan a los cursos que aparecen en el detalle.
- Para ejecutar la aplicación se debe establecer la variable de entorno DB_PASSWORD con la contraseña de PostgreSQL. La contraseña que venía en el proyecto se ha retirado de la configuración incluida en este comprimido.

No se ha actualizado ni migrado la base de datos. Los datos del periodo activo, usuarios, secciones y sesiones deben existir en la base de datos usada por la aplicación. Las dependencias Maven deben estar disponibles en el equipo para compilar y ejecutar las pruebas.
