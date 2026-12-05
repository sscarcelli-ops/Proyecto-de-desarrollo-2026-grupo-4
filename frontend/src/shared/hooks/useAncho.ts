import { useLayoutEffect, useRef, useState } from 'react';

/**
 * Ancho de un elemento, medido en vivo (cambia al girar la tablet o achicar la ventana).
 * Sirve para decidir el diseño por el espacio que realmente hay, no solo por el tamaño de la pantalla:
 * el menú lateral y los márgenes cambian cuánto le queda a cada parte.
 *
 *   const [ref, ancho] = useAncho<HTMLDivElement>();
 *   <div ref={ref}>…</div>
 */
export function useAncho<T extends HTMLElement>() {
  const ref = useRef<T>(null);
  const [ancho, setAncho] = useState<number | null>(null);
  // useLayoutEffect: mide antes de que se vea la pantalla, así no aparece un instante con el diseño equivocado
  useLayoutEffect(() => {
    const elemento = ref.current;
    if (!elemento) return;
    setAncho(elemento.getBoundingClientRect().width);
    const observador = new ResizeObserver(([entrada]) => setAncho(entrada.contentRect.width));
    observador.observe(elemento);
    return () => observador.disconnect();
  }, []);
  return [ref, ancho] as const;
}
