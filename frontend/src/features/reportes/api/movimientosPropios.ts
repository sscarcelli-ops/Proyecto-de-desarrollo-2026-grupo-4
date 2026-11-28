import { useQuery } from '@tanstack/react-query';
import { httpClient } from '../../../shared/lib/httpClient';
import type { ApiSchema } from '../../../shared/api/types';

// Tipos generados desde los DTO del backend (npm run api:types, con el backend corriendo)
export type MovimientoPropio = ApiSchema<'MovimientoPropioResponse'>;
export type BarrioFiltro = ApiSchema<'BarrioFiltroResponse'>;
export type PaginaMovimientosPropios = ApiSchema<'PageResponseMovimientoPropioResponse'>;

export interface FiltrosHistorialPropio {
  desde?: string;
  hasta?: string;
  dni?: string;
  barrioId?: number;
}

/** US-31 y US-46: historial de accesos propio (el perfil lo toma el backend de la sesión). */
export function useHistorialPropio(pagina: number, tamano: number, filtros: FiltrosHistorialPropio) {
  return useQuery({
    queryKey: ['historial-propio', pagina, tamano, filtros],
    queryFn: async () => {
      const params = new URLSearchParams();
      params.set('page', String(pagina - 1));
      params.set('size', String(tamano));
      if (filtros.desde) params.set('desde', filtros.desde);
      if (filtros.hasta) params.set('hasta', filtros.hasta);
      if (filtros.dni) params.set('dni', filtros.dni);
      if (filtros.barrioId) params.set('barrioId', String(filtros.barrioId));

      const { data } = await httpClient.get<PaginaMovimientosPropios>(`/propio/movimientos?${params.toString()}`);
      return data;
    },
  });
}

/** US-31: barrios donde la Empresa está habilitada, para el filtro. Solo se pide si se va a mostrar el filtro. */
export function useBarriosHabilitados(habilitado: boolean) {
  return useQuery({
    queryKey: ['historial-propio', 'barrios'],
    queryFn: async () => {
      const { data } = await httpClient.get<BarrioFiltro[]>('/propio/movimientos/barrios');
      return data;
    },
    enabled: habilitado,
  });
}
