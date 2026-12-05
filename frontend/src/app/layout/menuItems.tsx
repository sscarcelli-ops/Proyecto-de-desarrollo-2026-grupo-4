import type { ReactNode } from 'react';
import {
  IconBriefcase,
  IconBuildingCommunity,
  IconHistory,
  IconHome,
  IconMapPinCheck,
  IconShieldCheck,
  IconUser,
  IconUserShield,
  IconUsers,
} from '@tabler/icons-react';
import type { Rol } from '../../shared/types/rol';
import { PATHS } from '../../routes/paths';

export interface AppMenuItem {
  path: string;
  label: string;
  icon: ReactNode;
  // Roles que ven la opción. Vacío = todos los usuarios autenticados.
  roles: Rol[];
}

// Íconos de Tabler en todo el menú (US-22): Ant Design no tiene íconos claros para barrio, empresa ni Operador, y
// mezclar las dos familias se notaba (trazos distintos). Mismo tamaño que los de Ant Design; el Inicio los repite en grande.
export const ICONO_TABLER = { size: 16, stroke: 1.75, className: 'anticon' } as const;

// Opciones del menú lateral según wireframes y rol del usuario
export const MENU_ITEMS: AppMenuItem[] = [
  // Inicio solo para el Admin: el Operador entra directo a Empresas y Monotributistas (wireframes de US-33 y US-34)
  { path: PATHS.inicio, label: 'Inicio', icon: <IconHome {...ICONO_TABLER} />, roles: ['ADMIN'] },
  { path: PATHS.barrios, label: 'Barrios privados', icon: <IconBuildingCommunity {...ICONO_TABLER} />, roles: ['ADMIN'] },
  // US-15: Operadores (Admin)
  { path: PATHS.operadores, label: 'Operadores', icon: <IconUserShield {...ICONO_TABLER} />, roles: ['ADMIN'] },
  // US-18, US-20: Empresas y Monotributistas (Admin)
  { path: PATHS.empresas, label: 'Empresas y Monotributistas', icon: <IconBriefcase {...ICONO_TABLER} />, roles: ['ADMIN'] },
  // US-33, US-34: Empresas y Monotributistas aprobados y su habilitación en el barrio (Operador)
  { path: PATHS.empresasBarrio, label: 'Empresas y Monotributistas', icon: <IconBriefcase {...ICONO_TABLER} />, roles: ['OPERADOR'] },
  // US-32: Guardias del barrio (Operador)
  { path: PATHS.guardias, label: 'Guardias', icon: <IconShieldCheck {...ICONO_TABLER} />, roles: ['OPERADOR'] },
  // US-36: Historial de accesos del barrio (Operador)
  { path: PATHS.historialAccesos, label: 'Historial de accesos', icon: <IconHistory {...ICONO_TABLER} />, roles: ['OPERADOR'] },
  // US-25, US-26: Trabajadores de la Empresa
  { path: PATHS.trabajadores, label: 'Trabajadores', icon: <IconUsers {...ICONO_TABLER} />, roles: ['EMPRESA'] },
  // US-24: Datos personales del Monotributista (RF-09, RN-07)
  { path: PATHS.datosPersonales, label: 'Datos personales', icon: <IconUser {...ICONO_TABLER} />, roles: ['MONOTRIBUTISTA'] },
  // US-31 (Empresa) y US-46 (Monotributista): Historial de accesos propio
  { path: PATHS.historialPropio, label: 'Historial de accesos', icon: <IconHistory {...ICONO_TABLER} />, roles: ['EMPRESA', 'MONOTRIBUTISTA'] },
  // US-30 (Empresa y Monotributista): barrios privados en los que está habilitado (ubicación con tilde)
  { path: PATHS.barriosHabilitados, label: 'Barrios habilitados', icon: <IconMapPinCheck {...ICONO_TABLER} />, roles: ['EMPRESA', 'MONOTRIBUTISTA'] },
];

/** Opciones visibles para los roles del usuario (RF-22). */
export function getMenuItemsFor(roles: Rol[]): AppMenuItem[] {
  return MENU_ITEMS.filter((item) => item.roles.length === 0 || item.roles.some((rol) => roles.includes(rol)));
}
