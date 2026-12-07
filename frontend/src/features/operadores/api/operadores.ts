import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { FormInstance } from 'antd';
import { httpClient } from '../../../shared/lib/httpClient';
import { getApiProblem, getErrorMessage } from '../../../shared/lib/apiError';
import type { ApiSchema } from '../../../shared/api/types';
import type { PageResponse } from '../../../shared/types/page';

// Tipos generados desde los DTO del backend (npm run api:types)
export type Operador = ApiSchema<'OperadorResponse'>;
export type OperadorRequest = ApiSchema<'OperadorRequest'>;
export type OperadorModificarRequest = ApiSchema<'OperadorModificarRequest'>;
export type OperadorPasswordRequest = ApiSchema<'OperadorPasswordRequest'>;

export const operadoresKeys = {
  all: ['operadores'] as const,
  detalle: (id: string) => ['operadores', 'detalle', id] as const,
};

// US-13: crea el Operador. Queda "Disponible" (sin barrio) hasta que se lo asigne (US-45).
async function crearOperador(request: OperadorRequest): Promise<Operador> {
  const { data } = await httpClient.post<Operador>('/operadores', request);
  return data;
}

export function useCrearOperador() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: crearOperador,
    // Para que el listado de Operadores (US-15) y el selector de disponibles (US-45) vuelvan a pedirse
    onSuccess: () => queryClient.invalidateQueries({ queryKey: operadoresKeys.all }),
  });
}

// US-16: datos de un Operador para el formulario de edición (el email se muestra y no se edita)
export function useOperador(id: string | undefined) {
  return useQuery({
    queryKey: operadoresKeys.detalle(id ?? ''),
    queryFn: async () => (await httpClient.get<Operador>(`/operadores/${id}`)).data,
    enabled: id !== undefined,
  });
}

// US-16: modifica nombre, apellido y teléfono (RF-32). El email no viaja: no se puede cambiar.
export function useModificarOperador(id: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (body: OperadorModificarRequest) => (await httpClient.put<Operador>(`/operadores/${id}`, body)).data,
    // operadoresKeys.all es prefijo: refresca el listado (US-15), los disponibles (US-45) y este detalle
    onSuccess: () => queryClient.invalidateQueries({ queryKey: operadoresKeys.all }),
  });
}

// US-17: el Administrador define una contraseña nueva para un Operador (RF-07). El backend la valida con la política
// de contraseñas (US-44), cierra las sesiones del Operador y responde 204 sin cuerpo.
export function useCambiarPasswordOperador(id: string) {
  return useMutation({
    mutationFn: async (body: OperadorPasswordRequest) => {
      await httpClient.put(`/operadores/${id}/password`, body);
    },
  });
}

/**
 * Marca en el formulario los errores que devuelve el backend: el email repetido va debajo del campo email
 * y el resto de las validaciones en su propio campo (también cuando el Operador viaja dentro de otra petición,
 * como en US-45, donde el backend los nombra "nuevoOperador.nombre"). Devuelve true si pudo marcar algo en
 * el formulario; si no, el que llama muestra el mensaje general (getErrorMessage).
 */
export function marcarErroresDeOperador(form: FormInstance, error: unknown): boolean {
  const problem = getApiProblem(error);
  if (problem?.code === 'EMAIL_DUPLICADO') {
    form.setFields([{ name: 'email', errors: [getErrorMessage(error)] }]);
    return true;
  }
  const fieldErrors = (problem?.errors ?? []).map(({ field, message }) => ({
    name: field.replace(/^nuevoOperador\./, ''),
    errors: [message],
  }));
  if (fieldErrors.length > 0) {
    form.setFields(fieldErrors);
    return true;
  }
  return false;
}

// US-15: listado paginado de Operadores (Administrador). Estado: Disponible = sin barrio, Ocupado = con barrio.
export type OperadorListado = ApiSchema<'OperadorListadoResponse'>;
export type EstadoOperador = 'DISPONIBLE' | 'OCUPADO';

export interface FiltrosOperadores {
  page: number; // desde 1, como la tabla; el backend cuenta desde 0
  size?: number;
  q?: string;
  estado?: EstadoOperador;
}

async function listarOperadores({ page, size = 10, q, estado }: FiltrosOperadores): Promise<PageResponse<OperadorListado>> {
  const params: Record<string, unknown> = { page: page - 1, size };
  if (q && q.trim()) params.q = q.trim();
  if (estado) params.estado = estado;
  const { data } = await httpClient.get<PageResponse<OperadorListado>>('/operadores', { params });
  return data;
}

export function useOperadores(
  filtros: FiltrosOperadores,
  { habilitado = true, vigenciaMs = 0 }: { habilitado?: boolean; vigenciaMs?: number } = {},
) {
  return useQuery({
    // operadoresKeys.all es prefijo: crear o asignar un Operador vuelve a pedir el listado
    queryKey: [...operadoresKeys.all, 'listado', filtros],
    queryFn: () => listarOperadores(filtros),
    placeholderData: (prev) => prev,
    enabled: habilitado,
    staleTime: vigenciaMs,
  });
}

/** Cuántos Operadores muestra el selector de "Asignar Operador" por búsqueda (US-45). */
export const OPERADORES_POR_BUSQUEDA = 20;
/** Desde cuántas letras busca el selector: con menos, muestra los primeros en orden alfabético. */
export const MINIMO_LETRAS_BUSQUEDA = 3;

/**
 * US-45: Operadores disponibles para el selector de "Asignar Operador". La búsqueda la hace el backend con el listado
 * paginado (US-15): llegan como mucho OPERADORES_POR_BUSQUEDA, aunque haya miles en la base. Solo se pide con el
 * desplegable abierto (habilitado), así el listado de barrios no consulta nada por cada fila sin Operador.
 */
export function useBuscarOperadoresDisponibles(texto: string, habilitado: boolean) {
  const q = texto.trim().length >= MINIMO_LETRAS_BUSQUEDA ? texto.trim() : undefined;
  return useOperadores(
    { page: 1, size: OPERADORES_POR_BUSQUEDA, estado: 'DISPONIBLE', q },
    // Reabrir el selector o repetir una búsqueda dentro de 30 segundos usa lo que ya llegó, sin consultar de nuevo.
    // Asignar, reemplazar o crear un Operador invalida operadoresKeys.all, así que lo propio se ve al instante; si
    // otro Administrador tomó al Operador mientras tanto, el backend rechaza la asignación y la lista se refresca.
    { habilitado, vigenciaMs: 30_000 },
  );
}
