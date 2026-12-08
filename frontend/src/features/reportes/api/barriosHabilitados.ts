import { useQuery } from '@tanstack/react-query';
import { httpClient } from '../../../shared/lib/httpClient';
import type { ApiSchema } from '../../../shared/api/types';

// Tipos generados desde los DTO del backend (npm run api:types)
export type BarrioHabilitado = ApiSchema<'BarrioHabilitadoResponse'>;
export type PaginaBarriosHabilitados = ApiSchema<'PageResponseBarrioHabilitadoResponse'>;

/** US-30: barrios privados activos en los que la Empresa o Monotributista está habilitado para operar. */
export function useMisBarriosHabilitados(pagina: number, tamano: number) {
  return useQuery({
    queryKey: ['barrios-habilitados', pagina, tamano],
    queryFn: async () => {
      const { data } = await httpClient.get<PaginaBarriosHabilitados>('/propio/barrios', {
        params: { page: pagina - 1, size: tamano },
      });
      return data;
    },
  });
}
