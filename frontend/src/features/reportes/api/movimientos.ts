import { useQuery } from '@tanstack/react-query';
import { httpClient } from '../../../shared/lib/httpClient';
import type { ApiSchema } from '../../../shared/api/types';

// Tipos generados desde los DTO del backend (npm run api:types, con el backend corriendo)
export type MovimientoHistorial = ApiSchema<'MovimientoHistorialResponse'>;
export type EntidadFiltro = ApiSchema<'EntidadFiltroResponse'>;
export type PaginaMovimientos = ApiSchema<'PageResponseMovimientoHistorialResponse'>;
export type PaginaEntidades = ApiSchema<'PageResponseEntidadFiltroResponse'>;

export interface FiltrosHistorial {
  desde?: string;
  hasta?: string;
  dni?: string;
  perfilId?: number;
}

export function useHistorialAccesos(pagina: number, tamano: number, filtros: FiltrosHistorial) {
  return useQuery({
    queryKey: ['historial-accesos', pagina, tamano, filtros],
    queryFn: async () => {
      const params = new URLSearchParams();
      params.set('page', String(pagina - 1));
      params.set('size', String(tamano));
      if (filtros.desde) params.set('desde', filtros.desde);
      if (filtros.hasta) params.set('hasta', filtros.hasta);
      if (filtros.dni) params.set('dni', filtros.dni);
      if (filtros.perfilId) params.set('perfilId', String(filtros.perfilId));

      const { data } = await httpClient.get<PaginaMovimientos>(`/barrio/movimientos?${params.toString()}`);
      return data;
    },
  });
}

/** Cuántas entidades muestra el filtro "Empresa / Monotributista" por búsqueda. */
export const ENTIDADES_POR_BUSQUEDA = 20;
/** Desde cuántas letras busca el filtro: con menos, muestra las primeras en orden alfabético. */
export const MINIMO_LETRAS_ENTIDAD = 3;

async function listarEntidadesFiltro(params: { q?: string; id?: number; size: number }) {
  const { data } = await httpClient.get<PaginaEntidades>('/barrio/movimientos/entidades', { params });
  return data;
}

/**
 * US-36: entidades para el filtro del historial. No se traen todas: el backend busca por razón social, nombre,
 * apellido o CUIT/CUIL (sin distinguir tildes) y devuelve como mucho ENTIDADES_POR_BUSQUEDA, con el total. Solo se
 * pide con el desplegable abierto; repetir una búsqueda dentro de 30 segundos usa lo que ya llegó.
 */
export function useBuscarEntidadesFiltro(texto: string, habilitado: boolean) {
  const q = texto.trim().length >= MINIMO_LETRAS_ENTIDAD ? texto.trim() : undefined;
  return useQuery({
    queryKey: ['entidades-filtro-barrio', 'busqueda', q ?? ''],
    queryFn: () => listarEntidadesFiltro({ q, size: ENTIDADES_POR_BUSQUEDA }),
    placeholderData: (prev) => prev,
    enabled: habilitado,
    staleTime: 30_000,
  });
}

/** El nombre de la entidad elegida cuando el filtro llega en la URL (al recargar o volver a la página). */
export function useEntidadFiltro(id: number | undefined) {
  return useQuery({
    queryKey: ['entidades-filtro-barrio', 'id', id],
    queryFn: async () => (await listarEntidadesFiltro({ id, size: 1 })).content[0] ?? null,
    enabled: id !== undefined,
    staleTime: Infinity,
  });
}
