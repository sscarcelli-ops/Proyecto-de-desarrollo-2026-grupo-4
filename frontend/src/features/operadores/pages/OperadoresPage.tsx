import { useEffect, useRef, useState } from 'react';
import { Button, Dropdown, Flex, Input, Pagination, Select } from 'antd';
import type { MenuProps, TableColumnsType } from 'antd';
import { MoreOutlined, SearchOutlined } from '@ant-design/icons';
import { generatePath, useNavigate } from 'react-router';
import { palette } from '../../../app/theme';
import { ANCHO_COLUMNA_ESTADO, EstadoTag } from '../../../shared/components/EstadoTag';
import { EncabezadoPagina } from '../../../shared/components/EncabezadoPagina';
import { EstadoVacio } from '../../../shared/components/EstadoVacio';
import { TablaResponsiva } from '../../../shared/components/TablaResponsiva';
import { usePaginaValida, useParametrosUrl } from '../../../shared/hooks/useParametrosUrl';
import { getErrorMessage } from '../../../shared/lib/apiError';
import { PATHS } from '../../../routes/paths';
import { useOperadores, type EstadoOperador, type OperadorListado } from '../api/operadores';

const TAMANO_PAGINA = 10;

const ESTADOS: EstadoOperador[] = ['DISPONIBLE', 'OCUPADO'];

const OPCIONES_ESTADO: { value: EstadoOperador | 'TODOS'; label: string }[] = [
  { value: 'TODOS', label: 'Todos los estados' },
  { value: 'DISPONIBLE', label: 'Disponibles' },
  { value: 'OCUPADO', label: 'Ocupados' },
];

// US-15: Operadores del Administrador, con el barrio a cargo. Paginado y en orden alfabético (RNF-08).
// Página, búsqueda y estado van en la dirección (?pagina=2&q=olga&estado=OCUPADO): al recargar el listado sigue igual.
// El buscador busca solo, 300 ms después de la última tecla (o al instante con Enter), igual que los demás listados;
// el filtro por estado cambia al instante.
// Las acciones por fila van en el menú "⋯": "Editar" (US-16) y "Cambiar contraseña" (US-17).
export function OperadoresPage() {
  const navigate = useNavigate();
  const url = useParametrosUrl();
  const pagina = url.numero('pagina', 1);
  // Mismo límite que el buscador y el backend (100): un texto más largo pegado en la dirección se corta
  const busqueda = url.texto('q').slice(0, 100);
  const estadoUrl = url.texto('estado');
  // Solo valores conocidos: un ?estado=cualquiera se ignora
  const estado = ESTADOS.includes(estadoUrl as EstadoOperador) ? (estadoUrl as EstadoOperador) : undefined;

  const [texto, setTexto] = useState(busqueda); // lo que se escribe
  const [busquedaPrevia, setBusquedaPrevia] = useState(busqueda);
  // Si la búsqueda cambia desde afuera (el menú, atrás del navegador, un enlace), el campo la muestra. Si la mandó
  // este mismo campo no se toca: quizás ya se siguió escribiendo y se perdería esa letra.
  const [enviada, setEnviada] = useState(busqueda);
  if (busqueda !== busquedaPrevia) {
    setBusquedaPrevia(busqueda);
    if (busqueda !== enviada) {
      setEnviada(busqueda);
      setTexto(busqueda);
    }
  }
  const buscar = (valor: string) => {
    const q = valor.trim();
    setEnviada(q);
    url.cambiar({ q: q || null, pagina: null });
  };
  const espera = useRef<number | undefined>(undefined);
  // Al salir de la pantalla se cancela la búsqueda pendiente
  useEffect(() => () => window.clearTimeout(espera.current), []);

  const { data, error, isLoading, isPlaceholderData } = useOperadores({
    page: pagina,
    size: TAMANO_PAGINA,
    q: busqueda,
    estado,
  });
  // Mientras corre la espera de 300 ms o llega la respuesta, la tabla muestra que está buscando:
  // si no, quedan a la vista los resultados anteriores sin ningún aviso
  const buscando = isLoading || isPlaceholderData || texto.trim() !== busqueda.trim();
  // Una página inexistente (?pagina=99) va a la última con datos
  usePaginaValida(url, pagina, data?.totalPages);

  const hayFiltros = busqueda !== '' || estado !== undefined;

  // US-16 y US-17: menú "⋯" de cada fila
  const menu = (operador: OperadorListado): MenuProps => ({
    items: [
      { key: 'editar', label: 'Editar' },
      { key: 'password', label: 'Cambiar contraseña' },
    ],
    onClick: ({ key }) => {
      const id = String(operador.id);
      if (key === 'editar') navigate(generatePath(PATHS.operadorEditar, { id }));
      if (key === 'password') navigate(generatePath(PATHS.operadorPassword, { id }));
    },
  });

  const columnas: TableColumnsType<OperadorListado> = [
    {
      title: 'Nombre y Apellido',
      key: 'nombre',
      ellipsis: true,
      render: (_, o) => `${o.nombre} ${o.apellido}`,
    },
    { title: 'Email', dataIndex: 'email', ellipsis: true },
    { title: 'Teléfono', dataIndex: 'telefono', width: 150 },
    {
      title: 'Barrio',
      dataIndex: 'barrioNombre',
      ellipsis: true,
      render: (barrio: string | null) => barrio ?? 'Sin barrio asignado',
    },
    {
      title: 'Estado',
      dataIndex: 'estado',
      width: ANCHO_COLUMNA_ESTADO,
      align: 'center',
      render: (valor: EstadoOperador) => <EstadoTag estado={valor} />,
    },
    {
      title: 'Acciones',
      key: 'acciones',
      width: 110,
      align: 'center',
      render: (_, o) => (
        <Dropdown menu={menu(o)} trigger={['click']}>
          <Button type="text" icon={<MoreOutlined />} aria-label="Acciones" />
        </Dropdown>
      ),
    },
  ];

  return (
    <Flex vertical gap={16}>
      <EncabezadoPagina
        titulo="Operadores"
        style={{ marginBottom: 0 }}
        accion={<Button type="primary" onClick={() => navigate(PATHS.operadorNuevo)}>Crear Operador</Button>}
        filtros={
          <Flex gap={12} wrap>
            <Input
              value={texto}
              maxLength={100}
              allowClear
              placeholder="Buscar Operador..."
              aria-label="Buscar Operador por nombre o email"
              prefix={<SearchOutlined style={{ color: palette.textSecondary }} />}
              onChange={(e) => {
                const valor = e.target.value;
                setTexto(valor);
                window.clearTimeout(espera.current); // cada tecla reinicia la espera
                espera.current = window.setTimeout(() => buscar(valor), 300);
              }}
              onPressEnter={() => {
                window.clearTimeout(espera.current);
                buscar(texto);
              }}
              style={{ flex: '1 1 220px', maxWidth: 360 }}
            />
            <Select<EstadoOperador | 'TODOS'>
              aria-label="Filtrar por estado"
              value={estado ?? 'TODOS'}
              options={OPCIONES_ESTADO}
              onChange={(valor) => url.cambiar({ estado: valor === 'TODOS' ? null : valor, pagina: null })}
              style={{ width: 200 }}
            />
          </Flex>
        }
      />

      <div style={{ backgroundColor: palette.surface, borderRadius: 8 }}>
        <TablaResponsiva<OperadorListado>
          columnaTitulo="nombre"
          columnaAcciones="acciones"
          bordered
          className="tabla-redondeada"
          rowKey="id"
          columns={columnas}
          dataSource={data?.content ?? []}
          loading={buscando}
          scroll={{ x: 860 }}
          pagination={false}
          locale={{
            // US-15 CA-5
            emptyText: (
              <EstadoVacio error={Boolean(error)} mensaje={<>
                {error
                  ? getErrorMessage(error)
                  : hayFiltros
                    ? 'No se encontraron resultados con los filtros aplicados'
                    : 'Todavía no hay Operadores creados'}
              </>} />
            ),
          }}
        />
      </div>

      <Flex justify="center">
        <Pagination
          current={pagina}
          pageSize={TAMANO_PAGINA}
          total={data?.totalElements ?? 0}
          showSizeChanger={false}
          hideOnSinglePage
          onChange={(page) => url.cambiar({ pagina: page })}
        />
      </Flex>
    </Flex>
  );
}
