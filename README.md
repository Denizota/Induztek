Archivo [ ReadMe ] Induztek

Induztek es una aplicacion movil de Android que maneja y gestiona usuarios, equipos, instrmentos, visitas y protocolos ! La funcionalidad de Induztek es servir como un sistema de protocolos, implementando una solucion orientada al cliente que le ayude con la transparencia de los datos.

1.- Nombre de la app: Induztek

2.- Integrantes: Denise Puebla
3.- Grupo: 06

4.- Funcionalidades
* Inicio de sesion con cuenta en la app o google.
* Solicitudes de acceso para crear una nueva cuenta.
* Gestion de usuarios..
* Consulta y administracion de equipos, instalaciones e instumentos.
* Registro y consulta de visitas de trabajo y sus participantes (clientes y tecnicos)
* Creacion y seguimiento de protocolos y pruebas.
* Cierre de visitas y actas.
* Se guarda de forma local con y sin conexion a internet. Si hay internet, se sincroniza con el servidor.

5.- Endpoints usados (son muchos... :c)
ROLES-SERVICE
* GET - /api/roles
* GET - /api/roles/{id}
* GET - /api/roles/codigo/{codigo}

USUARIOS-SERVICE
* GET - /api/usuarios
* GET - /api/usuarios/{id}
* GET - /api/usuarios/rol/{idRol}
* GET - /api/usuarios/activo/{activo}
* POST - /api/usuarios
* POST - /api/usuarios/login
* PUT - /api/usuarios/{id}
* PUT - /api/usuarios/{id}/contrasena
* PUT - /api/usuarios/{id}/activo
* DELETE - /api/usuarios/{id}

EQUIPOS-SERVICE
* GET - /api/instalaciones
* GET - /api/tipos-equipo
* GET - /api/instrumentos
* GET - /api/instrumentos/vencidos
* GET - /api/equipos
* GET - /api/equipos/{id}
* POST - /api/equipos
* PUT - /api/equipos/{id}
* DELETE - /api/equipos/{id}

SOLICITUDES-SERVICE
* GET - /api/solicitudes
* GET - /api/solicitudes/{id}
* GET - /api/solicitudes/pendientes/total
* POST - /api/solicitudes
* PUT - /api/solicitudes/{id}/estado
* DELETE - /api/solicitudes/{id}

PROTOCOLOS-SERVICE
* GET - /api/tipos-prueba
* GET - /api/tipos-equipo/{id}/pruebas
* GET - /api/protocolos
* GET - /api/protocolos/{id}
* GET - /api/protocolos/{id}/detalle
* GET - /api/protocolos/{id}/historial
* POST - /api/protocolos
* PUT - /api/protocolos/{id}/ambientes
* POST - /api/protocolos/{id}/pruebas
* PUT - /api/protocolos/{id}/estado

TAREAS-SERVICE
* GET - /api/visitas
* GET - /api/visitas/abiertas
* GET - /api/visitas/{id}
* GET - /api/visitas/{id}/detalle
* POST - /api/visitas
* GET - /api/visitas/{id}/participantes
* POST - /api/visitas/{id}/participantes
* DELETE - /api/visitas/{id}/participantes/{idUsuario}
* PUT - /api/visitas/{id}/participantes/{idUsuario}
* GET - /api/visitas/{id}/acta



6.- Instrucciones para ejecutar el proyecto
* Posicionandonos dentro de la carpeta de los microservicios donde se encuentra el archivo de Docker, entrar en la terminal CMD y ejecutar el siguiente comando ! "docker compose up --build". De esta forma, los microservicios quedan disponibles.
* Posicionandonos dentro de la carpeta del Frontend de Induztek, abrir primero en android Studio... Posicionandonos dentro del archivo build.gradle.kts debemos ubicar la linea donde se especifica la direccion IP... Para extraer la direccion IP del equipo, debemos ir a cualquier CMD e ingresar el comando "ipconfig" y buscar nuestra IP LAN... Luego, teniendo la IP del computador y su conexion a internet, ingresar aquella IP dentro de nuestro build.gradle.kts... Finalmente, podremos ejecutar el programa.

7.- APK firmado y ubicación del archivo .jks.
* Todos los archivos, almacen de claves, estan dentro de la carpeta de Distribucion - app.

8.- Código fuente de microservicios y app móvil.
* La aplicacion movil esta dentro de: Induztek
* Los microservicios estan dentro de: Microservicios - Induztek

9.- Evidencia de trabajo colaborativo (commits por persona).
* Debido a que Joaquin Dupre abandono el grupo de forma semi voluntaria, el unico integrante es Denise Puebla (yo), quien ha hecho mas de la mitad de los commits. Joaquin ha hecho 15, mientras que Denise ha hecho mas de 40. 
