import { useEffect } from 'react';
import { useLocation, useSearchParams } from 'react-router';

type Valor = string | number | boolean | null | undefined;

/**
 * Página, búsqueda y filtros de un listado guardados en la dirección (ej. /empresas?pagina=3&estado=PENDIENTE)
 * en lugar de en un useState. Así, al recargar o al volver con "Atrás" el listado sigue donde estaba, y el link
 * se puede copiar tal cual.
 *
 *   const url = useParametrosUrl();
 *   const pagina = url.numero('pagina', 1);
 *   const busqueda = url.texto('q');
 *   url.cambiar({ q: 'acme', pagina: null }); // null o '' borra el parámetro (la página vuelve a la 1)
 *
 * Varios cambios van en UNA llamada a cambiar(): dos llamadas seguidas en el mismo clic pueden pisarse, porque
 * la segunda puede leer la dirección antes de que la primera la haya cambiado.
 */
export function useParametrosUrl() {
  const [params, setParams] = useSearchParams();
  const { pathname, search } = useLocation();

  // Se anota dónde quedó el listado, para que Editar, Nuevo y Descartar vuelvan a la misma página y filtros
  useEffect(() => {
    recordarListado(pathname, search);
  }, [pathname, search]);

  /** Texto del parámetro, o '' si no está. */
  const texto = (nombre: string): string => params.get(nombre) ?? '';

  /** Número entero positivo del parámetro; si no está o es inválido (ej. ?pagina=abc), el valor por defecto. */
  const numero = (nombre: string, porDefecto: number): number => {
    const n = Number(params.get(nombre));
    return Number.isInteger(n) && n > 0 ? n : porDefecto;
  };

  /** Booleano del parámetro ('true' / 'false'); si no está, el valor por defecto. */
  const booleano = (nombre: string, porDefecto: boolean = false): boolean => {
    const val = params.get(nombre);
    if (val === null || val === undefined || val === '') return porDefecto;
    return val === 'true';
  };

  const cambiar = (cambios: Record<string, Valor>) => {
    // Se parte de la dirección de ESTE momento y no de `params`, que es la de cuando se dibujó la pantalla.
    // El buscador llama a cambiar() 300 ms después de la última tecla: si en ese rato el usuario eligió otro
    // estado u otra página, con `params` esa elección se perdería al guardar la búsqueda
    const nuevos = new URLSearchParams(window.location.search);
    for (const [nombre, valor] of Object.entries(cambios)) {
      if (valor === null || valor === undefined || valor === '') nuevos.delete(nombre);
      else nuevos.set(nombre, String(valor));
    }
    // replace: no suma una entrada al historial por cada letra o página; "Atrás" vuelve a la pantalla anterior
    setParams(nuevos, { replace: true });
  };

  return { texto, numero, booleano, cambiar };
}

export type ParametrosUrl = ReturnType<typeof useParametrosUrl>;

/**
 * Corrige la página de la dirección:
 * - si no es un número válido (?pagina=abc, ?pagina=-3), la saca: queda la página 1;
 * - si no existe, va a la última con datos en lugar de mostrar el listado vacío. Pasa si alguien escribe
 *   ?pagina=99 a mano, o si recarga en la página 3 y mientras tanto se fueron registros.
 *
 *   usePaginaValida(url, pagina, data?.totalPages);
 */
export function usePaginaValida(
  url: ReturnType<typeof useParametrosUrl>,
  pagina: number,
  totalPaginas: number | undefined,
) {
  const crudo = url.texto('pagina');
  const invalida = crudo !== '' && crudo !== String(pagina);
  const ultima = Math.max(1, totalPaginas ?? 1);
  const fueraDeRango = totalPaginas !== undefined && pagina > ultima;
  // En un efecto: cambiar la dirección mientras se dibuja la pantalla no está permitido
  useEffect(() => {
    if (fueraDeRango) url.cambiar({ pagina: ultima });
    else if (invalida) url.cambiar({ pagina: null });
  });
}

const CLAVE_LISTADOS = 'listados';

function leerListados(): Record<string, string> {
  try {
    return JSON.parse(sessionStorage.getItem(CLAVE_LISTADOS) ?? '{}') as Record<string, string>;
  } catch {
    return {};
  }
}

// sessionStorage: sobrevive a recargar la pantalla de edición y se borra al cerrar la pestaña
function recordarListado(pathname: string, search: string) {
  try {
    sessionStorage.setItem(CLAVE_LISTADOS, JSON.stringify({ ...leerListados(), [pathname]: search }));
  } catch {
    // Sin sessionStorage (modo privado estricto): se vuelve al listado sin filtros, como antes
  }
}

/**
 * Olvida la página y los filtros de todos los listados. Se llama al terminar o empezar una sesión: si no, en una
 * computadora compartida (la garita) la siguiente cuenta volvería a un listado con la búsqueda de la anterior.
 */
export function olvidarListados(): void {
  try {
    sessionStorage.removeItem(CLAVE_LISTADOS);
  } catch {
    // nada que limpiar
  }
}

/**
 * Dirección de un listado con la página y los filtros que tenía la última vez que se lo vio. Para volver desde
 * Editar o Nuevo (guardar, descartar o volver) sin perder dónde estaba el usuario.
 *
 *   navigate(rutaListado(PATHS.trabajadores)); // ej. /trabajadores?pagina=2&estado=VENCIDO
 */
export function rutaListado(path: string): string {
  return path + (leerListados()[path] ?? '');
}
