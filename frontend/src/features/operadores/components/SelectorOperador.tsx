import { useEffect, useState } from 'react';
import { Button, Divider, Select, Typography } from 'antd';
import { PlusOutlined } from '@ant-design/icons';
import {
  MINIMO_LETRAS_BUSQUEDA,
  useBuscarOperadoresDisponibles,
  type OperadorListado,
} from '../api/operadores';

interface SelectorOperadorProps {
  placeholder?: string;
  disabled?: boolean;
  loading?: boolean;
  // Ancho del desplegable: 190 en la columna "Op. Asignado" del listado; "100%" dentro de una ventana
  ancho?: number | string;
  // Se llama con el Operador elegido de la lista de disponibles
  onSeleccionar: (operador: OperadorListado) => void;
  // Se llama con la opción fija del final: "Crear un nuevo Operador"
  onCrearNuevo: () => void;
}

// Espera después de la última tecla antes de buscar, para no consultar por cada letra (GUIA-DESARROLLO.md §5.2)
const ESPERA_BUSQUEDA_MS = 300;

// Desplegable de Operadores disponibles con "Crear un nuevo Operador" al final.
// Se usa para asignar un Operador a un barrio sin Operador (US-45) y para reemplazarlo (US-14).
// No trae todos los Operadores: al abrirlo muestra los primeros en orden alfabético y, desde 3 letras, el backend
// busca por nombre, apellido o email y devuelve como mucho 20. Así anda igual con 10 o con 5000 Operadores.
export function SelectorOperador({
  placeholder = 'Asignar un Operador',
  disabled = false,
  loading = false,
  ancho = 190,
  onSeleccionar,
  onCrearNuevo,
}: SelectorOperadorProps) {
  const [abierto, setAbierto] = useState(false);
  const [texto, setTexto] = useState('');
  const [busqueda, setBusqueda] = useState('');

  useEffect(() => {
    const espera = window.setTimeout(() => setBusqueda(texto), ESPERA_BUSQUEDA_MS);
    return () => window.clearTimeout(espera);
  }, [texto]);

  const { data, isFetching } = useBuscarOperadoresDisponibles(busqueda, abierto);
  const disponibles = data?.content ?? [];
  const total = data?.totalElements ?? 0;
  const faltanLetras = texto.trim().length > 0 && texto.trim().length < MINIMO_LETRAS_BUSQUEDA;
  const buscando = isFetching || texto !== busqueda;

  // Arriba de la lista se dice siempre si lo que se ve es TODO o solo una parte: el selector trae como mucho 20, así
  // que sin este texto no hay forma de saber si quedan Operadores disponibles sin mostrar
  const conBusqueda = busqueda.trim().length >= MINIMO_LETRAS_BUSQUEDA;
  let ayuda: string | null = null;
  if (faltanLetras) {
    ayuda = `Escribí al menos ${MINIMO_LETRAS_BUSQUEDA} letras para buscar`;
  } else if (!buscando && total > disponibles.length) {
    ayuda = conBusqueda
      ? `Coinciden ${total}: se muestran los primeros ${disponibles.length}. Escribí más para acotar.`
      : `Hay ${total} Operadores disponibles: se muestran los primeros ${disponibles.length}. Escribí nombre, apellido o email para buscar el resto.`;
  } else if (!buscando && total > 0) {
    if (conBusqueda) ayuda = total === 1 ? 'Coincide uno solo.' : `Coinciden ${total}: se muestran todos.`;
    else ayuda = total === 1 ? 'Hay un solo Operador disponible.' : `Hay ${total} Operadores disponibles: se muestran todos.`;
  }

  return (
    <Select<number | null>
      // Siempre vuelve a mostrar el texto de ayuda: elegir un Operador dispara la acción, no queda seleccionado
      value={null}
      // Abierto, el campo invita a escribir: así se entiende que se puede buscar más allá de lo que se ve
      placeholder={abierto ? 'Escribí para buscar' : placeholder}
      style={{ width: ancho }}
      loading={loading || (abierto && buscando)}
      disabled={disabled}
      popupMatchSelectWidth={false}
      // En el celular la lista no entraba y se salía por la izquierda: así queda dentro de la pantalla y los
      // emails largos terminan en "…"
      styles={{ popup: { root: { maxWidth: 'calc(100vw - 48px)' } } }}
      // El filtro lo hace el backend: el desplegable muestra tal cual lo que llega
      showSearch={{ onSearch: setTexto, filterOption: false, searchValue: texto }}
      notFoundContent={
        buscando ? 'Buscando…' : busqueda.trim() ? 'Ningún Operador disponible coincide' : 'No hay Operadores disponibles'
      }
      options={disponibles.map((o) => ({ value: o.id, label: `${o.nombre} ${o.apellido} (${o.email})` }))}
      onChange={(id) => {
        const elegido = disponibles.find((o) => o.id === id);
        if (elegido) onSeleccionar(elegido);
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
          {/* Arriba, para leerlo antes de recorrer la lista: avisa que hay más de los que se ven */}
          {ayuda && (
            <Typography.Text
              type="secondary"
              style={{ display: 'block', padding: '4px 12px 6px', fontSize: 13, maxWidth: 360 }}
            >
              {ayuda}
            </Typography.Text>
          )}
          {lista}
          <Divider style={{ margin: '4px 0' }} />
          <Button type="text" block icon={<PlusOutlined />} onClick={onCrearNuevo} style={{ textAlign: 'left' }}>
            Crear un nuevo Operador
          </Button>
        </>
      )}
    />
  );
}
