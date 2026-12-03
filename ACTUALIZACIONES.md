# Cambios en la navegación académica

- El panel del estudiante muestra los cursos y las tarjetas; el promedio y la cantidad de cursos activos se calculan a partir del periodo marcado ACTIVO. Si se desea trabajar con 2026-II, debe estar marcado como ACTIVO en la base de datos.
- El historial filtra por periodo. Para el docente primero se selecciona una sección propia y luego uno de sus estudiantes; solo aparecen resultados de esa sección.
- Desde cada sección se accede a contenido, calificaciones y sesiones con asistencia. Solo el administrador puede crear, editar o eliminar sesiones. Los docentes acceden exclusivamente a sus secciones asignadas.
- Matrículas muestra un grupo por estudiante y periodo. Los filtros de curso, sección y estado afectan a los cursos que aparecen en el detalle.
- Para ejecutar la aplicación se debe establecer la variable de entorno DB_PASSWORD con la contraseña de PostgreSQL. La contraseña que venía en el proyecto se ha retirado de la configuración incluida en este comprimido.

No se ha actualizado ni migrado la base de datos. Los datos del periodo activo, usuarios, secciones y sesiones deben existir en la base de datos usada por la aplicación. Las dependencias Maven deben estar disponibles en el equipo para compilar y ejecutar las pruebas.

## Ajustes de filtros
- Calificaciones: filtrar por tipo de evaluación dentro de la sección.
- Matrículas: buscar por nombre, apellido o DNI y periodo; el detalle muestra todos los cursos correspondientes.
- Historial: lista de estudiantes con búsqueda dinámica.
- Los estados académicos siguen la lógica existente; no se ha modificado la base de datos.

## Seguimiento y estado académico
- Una matrícula activa se muestra EN CURSO; las retiradas, RETIRADO. Las culminadas requieren nota final para mostrar APROBADO o DESAPROBADO. Las antiguas sin nota final indican SIN NOTA FINAL.
- En el periodo activo, con pesos de las evaluaciones sumando 100%, se calcula el promedio provisional ponderado con las notas registradas. Una nota 0 cuenta; una evaluación sin nota no cuenta.
- Promedio provisional inferior a 11: antes del 40% evaluado es Alerta temprana; desde el 40% es Riesgo académico. Con promedio de 11 o más: Sin alerta por notas.
- Los pesos y la nota se presentan redondeados a dos decimales y se usan así para clasificar; sin notas o si los pesos no suman 100%, no se asigna alerta. La asistencia no se incluye.
- El panel administrativo agrupa las alertas por estudiante; cada curso se calcula por separado. En la ficha del curso el estudiante ve su seguimiento provisional. No se modifican automáticamente datos históricos.
