// Rutas de la aplicación en un único lugar, para no repetir strings en links y navegaciones
export const PATHS = {
  // Sin sesión
  login: '/',
  activar: '/activar', // US-01 (dirección del manual de instalación: no hay link desde el login)
  registro: '/registro', // US-02
  solicitarPerfil: '/solicitar-perfil', // US-03
  recuperarPassword: '/recuperar-contrasena', // US-06: pedir el enlace
  restablecerPassword: '/restablecer-contrasena', // US-06: el enlace del correo (?token=...). El backend arma esta dirección
  ping: '/ping', // prueba de conexión con el backend (T-02)
  // Con sesión
  inicio: '/inicio',
  cambiarPassword: '/cambiar-contrasena', // US-07
  estadoSolicitud: '/estado-solicitud', // US-08
  corregirSolicitud: '/corregir-solicitud', // US-09
  garita: '/garita', // US-37 a US-40 (Guardia)
  barrios: '/barrios', // US-10
  barrioNuevo: '/barrios/nuevo', // US-10
  barrioEditar: '/barrios/:id/editar', // US-11
  empresas: '/empresas', // US-18 (Admin: Empresas y Monotributistas)
  operadores: '/operadores', // US-15 (Admin: listado de Operadores)
  operadorNuevo: '/operadores/nuevo', // US-13
  operadorEditar: '/operadores/:id/editar', // US-16
  operadorPassword: '/operadores/:id/contrasena', // US-17
  empresasBarrio: '/barrio/empresas', // US-33, US-34 (Operador: Empresas y Monotributistas del barrio)
  guardias: '/guardias', // US-32 (Operador)
  guardiaNuevo: '/guardias/nuevo', // US-32
  guardiaEditar: '/guardias/:id/editar', // US-32
  historialAccesos: '/barrio/historial', // US-36 (Operador: Historial de accesos del barrio)
  trabajadores: '/trabajadores', // US-26
  trabajadorNuevo: '/trabajadores/nuevo', // US-25
  trabajadorEditar: '/trabajadores/:id/editar', // US-26
  datosPersonales: '/datos-personales', // US-24: Datos personales del Monotributista (RF-09, RN-07)
  historialPropio: '/historial', // US-31 (Empresa) y US-46 (Monotributista): historial de accesos propio
  barriosHabilitados: '/barrios-habilitados', // US-30: barrios activos donde Empresa o Monotributista está habilitado (RI-03)
} as const;
