import { useCallback, useEffect, useRef } from 'react';

/**
 * Evita que un formulario se envíe dos veces con un doble clic o con Enter dos veces seguidas.
 *
 * El formulario valida antes de llamar a onFinish y eso tarda un instante: si llegan dos clics en ese tiempo, los
 * dos llegan a onFinish antes de que el botón se muestre "cargando", y preguntar por isPending no alcanza porque
 * todavía vale false en los dos. Por eso se marca el envío en una referencia, que cambia en el momento.
 *
 * Uso: `const puedeEnviar = useEnvioUnico(crear.isPending);` y en onFinish, justo antes de mutate,
 * `if (!puedeEnviar()) return;`. Se libera cuando el envío termina (enCurso vuelve a false), salga bien o mal.
 */
export function useEnvioUnico(enCurso: boolean) {
  const enviando = useRef(false);

  useEffect(() => {
    if (!enCurso) enviando.current = false;
  }, [enCurso]);

  return useCallback(() => {
    if (enviando.current) return false;
    enviando.current = true;
    return true;
  }, []);
}
