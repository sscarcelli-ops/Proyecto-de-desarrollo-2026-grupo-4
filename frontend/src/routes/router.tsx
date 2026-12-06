import { createBrowserRouter } from 'react-router';
import { PATHS } from './paths';
import { NotFoundPage } from './NotFoundPage';
import {
  RedirectIfAuthenticated,
  RequireAuth,
  RequireRole,
  RequireRolAprobado,
  RequireSinRol,
  RequireSolicitud,
} from './guards';
import { AppLayout } from '../app/layout/AppLayout';
import { PublicLayout } from '../app/layout/PublicLayout';
import { LoginPage } from '../features/auth/pages/LoginPage';
import { RegistroPage } from '../features/auth/pages/RegistroPage';
import { ActivacionPage } from '../features/auth/pages/ActivacionPage';
import { InicioPage } from '../features/auth/pages/InicioPage';
import { CambiarPasswordPage } from '../features/auth/pages/CambiarPasswordPage';
import { RecuperarPasswordPage } from '../features/auth/pages/RecuperarPasswordPage';
import { RestablecerPasswordPage } from '../features/auth/pages/RestablecerPasswordPage';
import { SolicitarPerfilPage } from '../features/perfiles/pages/SolicitarPerfilPage';
import { EstadoSolicitudPage } from '../features/perfiles/pages/EstadoSolicitudPage';
import { PingPage } from '../features/health/pages/PingPage';
import { GaritaPage } from '../features/garita/pages/GaritaPage';
import { BarriosPage } from '../features/barrios/pages/BarriosPage';
import { BarrioNuevoPage } from '../features/barrios/pages/BarrioNuevoPage';
import { BarrioEditarPage } from '../features/barrios/pages/BarrioEditarPage';
import { EmpresasPage } from '../features/perfiles/pages/EmpresasPage';
import { EmpresasBarrioPage } from '../features/perfiles/pages/EmpresasBarrioPage';
import { HistorialAccesosPage } from '../features/reportes/pages/HistorialAccesosPage';
import { TrabajadoresPage } from '../features/trabajadores/pages/TrabajadoresPage';
import { TrabajadorNuevoPage } from '../features/trabajadores/pages/TrabajadorNuevoPage';
import { TrabajadorEditarPage } from '../features/trabajadores/pages/TrabajadorEditarPage';
import { OperadorNuevoPage } from '../features/operadores/pages/OperadorNuevoPage';
import { OperadoresPage } from '../features/operadores/pages/OperadoresPage';
import { OperadorEditarPage } from '../features/operadores/pages/OperadorEditarPage';
import { OperadorPasswordPage } from '../features/operadores/pages/OperadorPasswordPage';
import { GuardiasPage } from '../features/guardias/pages/GuardiasPage';
import { GuardiaNuevoPage } from '../features/guardias/pages/GuardiaNuevoPage';
import { GuardiaEditarPage } from '../features/guardias/pages/GuardiaEditarPage';
import { DatosPersonalesPage } from '../features/monotributista/pages/DatosPersonalesPage';
import { HistorialPropioPage } from '../features/reportes/pages/HistorialPropioPage';
import { BarriosHabilitadosPage } from '../features/reportes/pages/BarriosHabilitadosPage';

export const router = createBrowserRouter([
  // Pantallas sin sesión: login (US-04), activación del Administrador (US-01), registro (US-02)
  // y recuperar contraseña (US-06).
  {
    element: <PublicLayout presentacion />,
    children: [
      {
        element: <RedirectIfAuthenticated />,
        children: [
          { path: PATHS.login, element: <LoginPage /> },
          { path: PATHS.registro, element: <RegistroPage /> },
          { path: PATHS.activar, element: <ActivacionPage /> },
          { path: PATHS.recuperarPassword, element: <RecuperarPasswordPage /> },
        ],
      },
      // US-06: el enlace del correo se abre aunque haya una sesión abierta en el navegador (por ejemplo, de otra
      // cuenta): no redirige. Al guardar, el backend cierra las sesiones de la cuenta del enlace.
      { path: PATHS.restablecerPassword, element: <RestablecerPasswordPage /> },
    ],
  },
  // Mismo fondo y tarjeta, sin el panel de presentación
  {
    element: <PublicLayout />,
    children: [
      { path: PATHS.ping, element: <PingPage /> },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
  // Pantallas con sesión pero estilo público / registro (wireframes "Datos de Empresa" y "Datos de Monotributista"):
  // No llevan menú lateral oscuro ni "Inicio", tienen fondo gris y logo arriba a la izquierda.
  {
    element: <RequireAuth />,
    children: [
      {
        element: <PublicLayout />,
        children: [
          {
            element: <RequireSinRol />,
            children: [
              { path: PATHS.solicitarPerfil, element: <SolicitarPerfilPage /> },
              {
                element: <RequireSolicitud />,
                children: [
                  { path: PATHS.estadoSolicitud, element: <EstadoSolicitudPage /> },
                  // US-09: el mismo formulario de US-03, con los datos de la solicitud rechazada
                  { path: PATHS.corregirSolicitud, element: <SolicitarPerfilPage correccion /> },
                ],
              },
            ],
          },
          // US-07: acá y no en AppLayout porque la usan todos, también el Guardia y las cuentas sin rol, que no tienen menú
          { path: PATHS.cambiarPassword, element: <CambiarPasswordPage /> },
        ],
      },
    ],
  },
  // Pantallas autenticadas con menú lateral completo (AppLayout)
  {
    element: <RequireAuth />,
    children: [
      // Menú lateral para roles de administración / oficina. Sin rol aprobado no se entra (US-43).
      {
        element: <RequireRolAprobado />,
        children: [
          {
            element: <AppLayout />,
            children: [
              // Inicio: exclusivo del Administrador (US-10, US-11, US-18, US-20). El resto va a su pantalla inicial.
              {
                element: <RequireRole roles={['ADMIN']} />,
                children: [{ path: PATHS.inicio, element: <InicioPage /> }],
              },
              // Monotributista: Datos personales y documentación legal (US-24)
              {
                element: <RequireRole roles={['MONOTRIBUTISTA']} />,
                children: [{ path: PATHS.datosPersonales, element: <DatosPersonalesPage /> }],
              },
              // Administración: exclusivo del Administrador (US-10, US-11, US-18, US-20)
              {
                element: <RequireRole roles={['ADMIN']} />,
                children: [
                  { path: PATHS.barrios, element: <BarriosPage /> },
                  { path: PATHS.barrioNuevo, element: <BarrioNuevoPage /> },
                  { path: PATHS.barrioEditar, element: <BarrioEditarPage /> },
                  { path: PATHS.empresas, element: <EmpresasPage /> },
                  { path: PATHS.operadores, element: <OperadoresPage /> },
                  { path: PATHS.operadorNuevo, element: <OperadorNuevoPage /> },
                  { path: PATHS.operadorEditar, element: <OperadorEditarPage /> },
                  { path: PATHS.operadorPassword, element: <OperadorPasswordPage /> },
                ],
              },
              // US-30, US-31 (Empresa) y US-46 (Monotributista): reportes propios, misma pantalla para los dos
              {
                element: <RequireRole roles={['EMPRESA', 'MONOTRIBUTISTA']} />,
                children: [
                  { path: PATHS.historialPropio, element: <HistorialPropioPage /> },
                  { path: PATHS.barriosHabilitados, element: <BarriosHabilitadosPage /> },
                ],
              },
              // Trabajadores: exclusivo para rol EMPRESA (US-25, US-26)
              {
                element: <RequireRole roles={['EMPRESA']} />,
                children: [
                  { path: PATHS.trabajadores, element: <TrabajadoresPage /> },
                  { path: PATHS.trabajadorNuevo, element: <TrabajadorNuevoPage /> },
                  { path: PATHS.trabajadorEditar, element: <TrabajadorEditarPage /> },
                ],
              },
              // Operador: Empresas y Monotributistas de su barrio (US-33, US-34), Guardias (US-32) e Historial (US-36)
              {
                element: <RequireRole roles={['OPERADOR']} />,
                children: [
                  { path: PATHS.empresasBarrio, element: <EmpresasBarrioPage /> },
                  { path: PATHS.guardias, element: <GuardiasPage /> },
                  { path: PATHS.guardiaNuevo, element: <GuardiaNuevoPage /> },
                  { path: PATHS.guardiaEditar, element: <GuardiaEditarPage /> },
                  { path: PATHS.historialAccesos, element: <HistorialAccesosPage /> },
                ],
              },
            ],
          },
        ],
      },
      // Garita (Guardia): pantalla móvil dedicada sin sidebar (wireframe RNF-05)
      {
        element: <RequireRole roles={['GUARDIA']} />,
        children: [{ path: PATHS.garita, element: <GaritaPage /> }],
      },
    ],
  },
]);
