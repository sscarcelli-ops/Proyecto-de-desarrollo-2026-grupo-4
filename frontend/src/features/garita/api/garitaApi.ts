import { useEffect, useState } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { httpClient } from '../../../shared/lib/httpClient';
import type { ApiSchema } from '../../../shared/api/types';

// Tipos oficiales generados desde Swagger (OpenAPI)
export type BusquedaDniResponse = ApiSchema<'BusquedaDniResponse'>;
export type VinculoResultado = ApiSchema<'VinculoResultado'>;
export type IngresoActivoInfo = ApiSchema<'IngresoActivoInfo'>;
export type VerificacionResponse = ApiSchema<'VerificacionResponse'>;
export type MovimientoResponse = ApiSchema<'MovimientoResponse'>;
export type VerificacionRequest = ApiSchema<'VerificacionRequest'>;
export type IngresoRequest = ApiSchema<'IngresoRequest'>;
export type EgresoRequest = ApiSchema<'EgresoRequest'>;

// En la garita el Guardia no puede quedar esperando: si el servidor no responde en 10 s, se muestra el error.
// Va solo en estas consultas (no en el httpClient compartido) para no cortar subidas de archivos lentas.
const GARITA = { timeout: 10_000 };

async function buscarPorDni(dni: string): Promise<BusquedaDniResponse> {
  const { data } = await httpClient.get<BusquedaDniResponse>('/garita/buscar', { ...GARITA, params: { dni } });
  return data;
}

async function verificarAcceso(trabajadorId: number): Promise<VerificacionResponse> {
  const { data } = await httpClient.post<VerificacionResponse>('/garita/verificar', { trabajadorId }, GARITA);
  return data;
}

async function registrarIngreso(trabajadorId: number): Promise<MovimientoResponse> {
  const { data } = await httpClient.post<MovimientoResponse>('/garita/ingreso', { trabajadorId }, GARITA);
  return data;
}

async function registrarEgreso(trabajadorId: number): Promise<MovimientoResponse> {
  const { data } = await httpClient.post<MovimientoResponse>('/garita/egreso', { trabajadorId }, GARITA);
  return data;
}

/**
 * US-37: buscar trabajador por DNI. Se ejecuta como mutación al pulsar "Buscar Trabajador" (coincidencia exacta).
 */
export function useBuscarPorDni() {
  return useMutation({
    mutationFn: (dni: string) => buscarPorDni(dni),
  });
}

/** US-38: verificar habilitación del vínculo elegido. */
export function useVerificarAcceso() {
  return useMutation({ mutationFn: verificarAcceso });
}

/** US-39: registrar ingreso tras verificación positiva. */
export function useRegistrarIngreso() {
  return useMutation({ mutationFn: registrarIngreso });
}

/** US-40: registrar egreso de trabajador con ingreso activo. */
export function useRegistrarEgreso() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: registrarEgreso,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['garita'] }),
  });
}

/**
 * US-37: foto que cargó el vínculo que se está mostrando, para comparar la cara con la persona en la garita.
 * El backend la entrega solo si el id del vínculo corresponde al DNI buscado. La imagen pasa a una URL local
 * del navegador (el pedido lleva el token, así que no puede ir directo en el src) que se libera al cambiar de
 * vínculo o salir de la ficha. Si el vínculo no tiene foto no se pide nada.
 */
export function useFotoVinculo(dni: string, vinculo: VinculoResultado | undefined) {
  const trabajadorId = vinculo?.trabajadorId;
  const clave = vinculo?.tieneFoto && trabajadorId ? `${dni}-${trabajadorId}` : null;
  // El resultado guarda la clave a la que corresponde: si el vínculo cambió, el de antes no se muestra
  const [resultado, setResultado] = useState<{ clave: string; url?: string; error?: boolean } | null>(null);

  useEffect(() => {
    if (!clave) return;
    const controller = new AbortController();
    let url: string | undefined;
    httpClient
      .get<Blob>('/garita/foto', {
        ...GARITA,
        params: { dni, trabajadorId },
        responseType: 'blob',
        signal: controller.signal,
      })
      .then(({ data }) => {
        // La respuesta llegó justo cuando la ficha se cerraba o cambiaba de vínculo: la limpieza ya corrió y
        // no liberaría esta URL, así que ni se crea
        if (controller.signal.aborted) return;
        url = window.URL.createObjectURL(data);
        setResultado({ clave, url });
      })
      .catch(() => {
        if (!controller.signal.aborted) setResultado({ clave, error: true });
      });
    return () => {
      controller.abort();
      if (url) {
        window.URL.revokeObjectURL(url);
        // Si el efecto vuelve a correr para el mismo vínculo, la URL liberada no debe quedar en la imagen
        const liberada = url;
        setResultado((previo) => (previo?.url === liberada ? null : previo));
      }
    };
  }, [clave, dni, trabajadorId]);

  const actual = clave && resultado?.clave === clave ? resultado : null;
  return {
    url: actual?.url,
    // La foto existe pero no se pudo traer: el Guardia lo ve igual que si no tuviera
    error: actual?.error ?? false,
  };
}
