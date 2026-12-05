import { useEffect, useState } from 'react';
import { Select, Typography } from 'antd';
import {
  MINIMO_LETRAS_ENTIDAD,
  useBuscarEntidadesFiltro,
  useEntidadFiltro,
  type EntidadFiltro,
} from '../api/movimientos';

interface SelectorEntidadProps {
  // Entidad elegida (perfilId) o undefined para "Todos"
  value: number | undefined;
  onChange: (perfilId: number | undefined) => void;
  ancho?: number | string;
}

// Espera después de la última tecla antes de buscar, para no consultar por cada letra (GUIA-DESARROLLO.md §5.2)
const ESPERA_BUSQUEDA_MS = 300;

const etiqueta = (e: EntidadFiltro) => `${e.nombre} (${e.tipo === 'EMPRESA' ? 'Empresa' : 'Monotributista'})`;

// US-36: filtro "Empresa / Monotributista" del historial del barrio. Igual que el selector de Operadores: no trae todas
// las entidades; al abrirlo muestra las primeras en orden alfabético y, desde 3 letras, el backend busca por razón
// social, nombre, apellido o CUIT/CUIL y devuelve como mucho 20. Así anda igual con 10 o con miles de entidades.
export function SelectorEntidad({ value, onChange, ancho = 220 }: SelectorEntidadProps) {
  const [abierto, setAbierto] = useState(false);
  const [texto, setTexto] = useState('');
  const [busqueda, setBusqueda] = useState('');
  // La última elegida de la lista, para mostrar su nombre aunque una búsqueda nueva ya no la traiga
  const [elegida, setElegida] = useState<EntidadFiltro | null>(null);

  useEffect(() => {
    const espera = window.setTimeout(() => setBusqueda(texto), ESPERA_BUSQUEDA_MS);
    return () => window.clearTimeout(espera);
  }, [texto]);

  const { data, isFetching } = useBuscarEntidadesFiltro(busqueda, abierto);
  const entidades = data?.content ?? [];
  const total = data?.totalElements ?? 0;

  // Si la elegida vino en la URL (recargar o volver a la página), su nombre se pide aparte
  const conocida = elegida?.id === value ? elegida : entidades.find((e) => e.id === value);
  const { data: desdeUrl } = useEntidadFiltro(value !== undefined && !conocida ? value : undefined);
  const seleccionada = conocida ?? (desdeUrl && desdeUrl.id === value ? desdeUrl : null);

  const faltanLetras = texto.trim().length > 0 && texto.trim().length < MINIMO_LETRAS_ENTIDAD;
  const buscando = isFetching || texto !== busqueda;
  const conBusqueda = busqueda.trim().length >= MINIMO_LETRAS_ENTIDAD;

  // Arriba de la lista se dice si lo que se ve es todo o solo una parte, como en el selector de Operadores
  let ayuda: string | null = null;
  if (faltanLetras) {
    ayuda = `Escribí al menos ${MINIMO_LETRAS_ENTIDAD} letras para buscar`;
  } else if (!buscando && total > entidades.length) {
    ayuda = conBusqueda
      ? `Coinciden ${total}: se muestran las primeras ${entidades.length}. Escribí más para acotar.`
      : `Hay ${total} entidades: se muestran las primeras ${entidades.length}. Escribí razón social, nombre o CUIT para buscar el resto.`;
  }

  const opciones = [
    // "Todos" es una opción más, como en los otros filtros (no un valor vacío). Con una búsqueda escrita no se
    // muestra: la lista es solo lo que coincide
    ...(conBusqueda ? [] : [{ value: 'TODOS' as const, label: 'Todos' }]),
    // La elegida siempre está entre las opciones, para que el campo muestre su nombre y no el número
    ...(seleccionada && !entidades.some((e) => e.id === seleccionada.id)
      ? [{ value: seleccionada.id, label: etiqueta(seleccionada) }]
      : []),
    ...entidades.map((e) => ({ value: e.id, label: etiqueta(e) })),
  ];

  return (
    <Select<number | 'TODOS'>
      value={value ?? 'TODOS'}
      style={{ minWidth: ancho, width: ancho === '100%' ? '100%' : undefined }}
      loading={abierto && buscando}
      popupMatchSelectWidth={false}
      styles={{ popup: { root: { maxWidth: 'calc(100vw - 48px)' } } }}
      // El filtro lo hace el backend: el desplegable muestra tal cual lo que llega
      showSearch={{ onSearch: setTexto, filterOption: false, searchValue: texto }}
      notFoundContent={buscando ? 'Buscando…' : 'Ninguna Empresa o Monotributista coincide'}
      options={opciones}
      onChange={(val) => {
        if (val === 'TODOS') {
          setElegida(null);
          onChange(undefined);
          return;
        }
        setElegida(entidades.find((e) => e.id === val) ?? seleccionada);
        onChange(val);
      }}
      onOpenChange={(abrir) => {
        setAbierto(abrir);
        if (!abrir) {
          setTexto('');
          setBusqueda('');
        }
      }}
      popupRender={(lista) => (
        <>
          {/* Arriba, para leerlo antes de recorrer la lista: avisa que hay más de las que se ven */}
          {ayuda && (
            <Typography.Text
              type="secondary"
              style={{ display: 'block', padding: '4px 12px 6px', fontSize: 13, maxWidth: 360 }}
            >
              {ayuda}
            </Typography.Text>
          )}
          {lista}
        </>
      )}
    />
  );
}
