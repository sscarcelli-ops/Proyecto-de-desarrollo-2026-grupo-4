import { useQuery } from '@tanstack/react-query';
import { httpClient } from '../../../shared/lib/httpClient';
import type { ApiSchema } from '../../../shared/api/types';

// Tipo generado desde InformeGeneralResponse del backend (npm run api:types)
export type InformeGeneral = ApiSchema<'InformeGeneralResponse'>;

// US-22 (RI-04): totales de barrios, Empresas y Monotributistas y Operadores para el Inicio del Administrador.
export function useInformeGeneral() {
  return useQuery({
    queryKey: ['informe-general'],
    queryFn: async () => (await httpClient.get<InformeGeneral>('/reportes/informe-general')).data,
    // Al volver al Inicio después de aprobar o asignar algo se ven los números nuevos
    refetchOnMount: 'always',
  });
}
