import { useState } from 'react';
import { Button, Card, DatePicker, Flex, Input, Modal, Pagination, Select, Typography } from 'antd';
import type { TableColumnsType } from 'antd';
import { PlusOutlined, SearchOutlined, ClearOutlined } from '@ant-design/icons';
import dayjs from 'dayjs';
import type { Dayjs } from 'dayjs';
import { ANCHO_COLUMNA_ESTADO, EstadoTag } from '../../../shared/components/EstadoTag';
import { getErrorMessage } from '../../../shared/lib/apiError';
import { useCurrentUser } from '../../auth/api/useCurrentUser';
import {
  useBarriosHabilitados,
  useHistorialPropio,
  type FiltrosHistorialPropio,
  type MovimientoPropio,
} from '../api/movimientosPropios';
import { palette } from '../../../app/theme';
import { EstadoVacio } from '../../../shared/components/EstadoVacio';
import { TablaResponsiva } from '../../../shared/components/TablaResponsiva';
import { EncabezadoPagina } from '../../../shared/components/EncabezadoPagina';
import { useParametrosUrl, usePaginaValida } from '../../../shared/hooks/useParametrosUrl';
import { useAncho } from '../../../shared/hooks/useAncho';
import { usePantalla } from '../../../shared/hooks/usePantalla';

const { RangePicker } = DatePicker;

// Fecha AAAA-MM-DD de la dirección; cualquier otra cosa se toma como "sin filtro"
const fechaValida = (valor: string) =>
  /^\d{4}-\d{2}-\d{2}$/.test(valor) && dayjs(valor).format('YYYY-MM-DD') === valor ? valor : undefined;

const estiloEtiqueta = { fontSize: 13, color: palette.textSecondary, fontWeight: 500 } as const;

/**
 * US-31 (Empresa) y US-46 (Monotributista): historial de accesos propio. Misma pantalla para los dos:
 * - Empresa: los ingresos y egresos de todos sus trabajadores, con filtros por fecha, DNI y barrio (solo los barrios
 *   donde está habilitada).
 * - Monotributista: es su propio trabajador, así que no tiene columnas ni filtro de trabajador y DNI; filtra por fecha.
 * Paginado y del más reciente al más antiguo; la consulta se hace al tocar "Filtrar". Mismo patrón que el historial
 * del barrio (US-36): filtros y página en la dirección, TablaResponsiva y EncabezadoPagina (T-07).
 */
export function HistorialPropioPage() {
  const user = useCurrentUser();
  const esMonotributista = Boolean(user?.roles.includes('MONOTRIBUTISTA'));

  const url = useParametrosUrl();

  // En el celular cada filtro ocupa su renglón entero y los botones van abajo, a todo el ancho
  const { esCelular } = usePantalla();
  // Lo que ocupan los filtros en una sola fila: fechas 260 + DNI 160 + barrio 220 (el Monotributista solo tiene fechas),
  // los botones (~196 con Limpiar) y 16 entre cada uno. Si no entra, los botones bajan a su fila y se estiran, como en el celular.
  const [refFiltros, anchoFiltros] = useAncho<HTMLDivElement>();
  const anchoEnUnaFila = esMonotributista ? 260 + 196 + 16 : 260 + 160 + 220 + 196 + 16 * 3;
  const botonesAbajo = esCelular || (anchoFiltros !== null && anchoFiltros < anchoEnUnaFila);
  const pagina = url.numero('pagina', 1);
  const tamano = 10;

  // Filtros desde la dirección. Un valor escrito a mano que no es válido se ignora, como en los demás listados.
  // El Monotributista solo filtra por fecha: DNI y barrio de la dirección no se usan.
  const desdeUrl = fechaValida(url.texto('desde'));
  const hastaUrl = fechaValida(url.texto('hasta'));
  const dniUrl = !esMonotributista && /^\d{1,10}$/.test(url.texto('dni')) ? url.texto('dni') : undefined;
  const barrioIdNumero = esMonotributista ? 0 : url.numero('barrioId', 0);
  const barrioIdUrl = barrioIdNumero > 0 ? barrioIdNumero : undefined;

  // Valores de los campos antes de tocar "Filtrar"
  const [rangoFechas, setRangoFechas] = useState<[Dayjs | null, Dayjs | null] | null>(
    desdeUrl && hastaUrl ? [dayjs(desdeUrl), dayjs(hastaUrl)] : null
  );
  const [dniInput, setDniInput] = useState(dniUrl ?? '');
  const [barrioIdInput, setBarrioIdInput] = useState<number | undefined>(barrioIdUrl);

  const filtrosAplicados: FiltrosHistorialPropio = {
    desde: desdeUrl,
    hasta: hastaUrl,
    dni: dniUrl,
    barrioId: barrioIdUrl,
  };

  const [motivoModal, setMotivoModal] = useState<string | null>(null);

  const { data: barrios } = useBarriosHabilitados(!esMonotributista);
  const { data, isLoading, error } = useHistorialPropio(pagina, tamano, filtrosAplicados);

  usePaginaValida(url, pagina, data?.totalPages);

  const hayFiltrosActivos = Boolean(desdeUrl || hastaUrl || dniUrl || barrioIdUrl);

  const onFiltrar = () => {
    url.cambiar({
      desde: rangoFechas?.[0] ? rangoFechas[0].format('YYYY-MM-DD') : null,
      hasta: rangoFechas?.[1] ? rangoFechas[1].format('YYYY-MM-DD') : null,
      dni: !esMonotributista && dniInput.trim() ? dniInput.trim() : null,
      barrioId: !esMonotributista ? (barrioIdInput ?? null) : null,
      pagina: null, // vuelve a la página 1
    });
  };

  const onLimpiar = () => {
    setRangoFechas(null);
    setDniInput('');
    setBarrioIdInput(undefined);
    url.cambiar({ desde: null, hasta: null, dni: null, barrioId: null, pagina: null });
  };

  const columnas: TableColumnsType<MovimientoPropio> = [
    {
      title: 'Fecha y Hora',
      dataIndex: 'fechaHora',
      width: 170,
      align: 'center',
      render: (fecha: string) => <span style={{ whiteSpace: 'nowrap' }}>{dayjs(fecha).format('DD/MM/YYYY HH:mm')}</span>,
    },
    {
      title: 'Tipo',
      dataIndex: 'tipo',
      width: ANCHO_COLUMNA_ESTADO,
      align: 'center',
      render: (tipo: string) => <EstadoTag estado={tipo as 'INGRESO' | 'EGRESO'} />,
    },
    // El Monotributista es su propio trabajador: no se repite su nombre y DNI en cada fila
    ...(esMonotributista
      ? []
      : ([
          {
            title: 'Trabajador',
            key: 'trabajador',
            render: (_: unknown, m: MovimientoPropio) => `${m.trabajadorNombre} ${m.trabajadorApellido}`,
          },
          {
            title: 'DNI',
            dataIndex: 'trabajadorDni',
            width: 110,
            align: 'center',
          },
        ] as TableColumnsType<MovimientoPropio>)),
    {
      title: 'Barrio Privado',
      dataIndex: 'barrioNombre',
      // Para el Monotributista es la única columna de texto: sin ancho propio ocuparía casi toda la tabla
      width: 260,
    },
    {
      title: 'Motivo',
      key: 'motivo',
      width: 90,
      align: 'center',
      render: (_, m) => {
        // Solo los egresos automáticos tienen motivo; el resto queda vacío (en el celular no muestra nada suelto)
        if (!m.motivo) return null;
        return (
          <Button
            size="small"
            shape="circle"
            icon={<PlusOutlined />}
            onClick={() => setMotivoModal(m.motivo || '')}
            title="Ver motivo del egreso automático"
            aria-label="Ver motivo del egreso automático"
          />
        );
      },
    },
  ];

  const mensajeSinMovimientos = esMonotributista
    ? 'Actualmente no posee Ingresos ni Egresos registrados'
    : 'Actualmente no existen Ingresos ni Egresos registrados para su Empresa';

  return (
    <div style={{ width: '100%', flex: 1, display: 'flex', flexDirection: 'column' }}>
      <EncabezadoPagina
        titulo="Historial de accesos"
        descripcion={
          esMonotributista
            ? 'Registro cronológico de sus ingresos y egresos en los barrios'
            : 'Registro cronológico de ingresos y egresos de sus trabajadores en los barrios'
        }
        filtros={
          <Card
            size="small"
            style={{ width: '100%', borderRadius: 8, backgroundColor: palette.surface, borderColor: palette.borderSoft }}
          >
            <Flex ref={refFiltros} wrap="wrap" gap={16} align="flex-end">
              <Flex vertical gap={4} style={{ width: esCelular ? '100%' : undefined }}>
                <Typography.Text style={estiloEtiqueta}>Rango de fechas</Typography.Text>
                <RangePicker
                  value={rangoFechas}
                  onChange={(fechas) => setRangoFechas(fechas as [Dayjs | null, Dayjs | null])}
                  format="DD/MM/YYYY"
                  placeholder={['Desde', 'Hasta']}
                  style={{ width: esCelular ? '100%' : 260 }}
                />
              </Flex>

              {!esMonotributista && (
                <>
                  <Flex vertical gap={4} style={{ width: esCelular ? '100%' : undefined }}>
                    <Typography.Text style={estiloEtiqueta}>DNI</Typography.Text>
                    <Input
                      placeholder="Buscar por DNI..."
                      value={dniInput}
                      onChange={(e) => setDniInput(e.target.value.replace(/\D/g, ''))}
                      onPressEnter={onFiltrar}
                      maxLength={10}
                      style={{ width: esCelular ? '100%' : 160 }}
                    />
                  </Flex>

                  <Flex vertical gap={4} style={{ width: esCelular ? '100%' : undefined }}>
                    <Typography.Text style={estiloEtiqueta}>Barrio privado</Typography.Text>
                    {/* "Todos" es una opción más, como en los otros filtros (no un valor vacío) */}
                    <Select<number | 'TODOS'>
                      value={barrioIdInput ?? 'TODOS'}
                      onChange={(val) => setBarrioIdInput(val === 'TODOS' ? undefined : val)}
                      style={{ minWidth: 220, width: esCelular ? '100%' : undefined }}
                      options={[
                        { value: 'TODOS', label: 'Todos' },
                        ...(barrios?.map((b) => ({ value: b.id, label: b.nombre })) ?? []),
                      ]}
                    />
                  </Flex>
                </>
              )}

              <Flex gap={8} style={botonesAbajo ? { width: '100%' } : { marginLeft: 'auto' }}>
                {hayFiltrosActivos && (
                  <Button icon={<ClearOutlined />} onClick={onLimpiar} style={botonesAbajo ? { flex: 1 } : undefined}>
                    Limpiar
                  </Button>
                )}
                <Button
                  type="primary"
                  icon={<SearchOutlined />}
                  onClick={onFiltrar}
                  style={botonesAbajo ? { flex: 1 } : undefined}
                >
                  Filtrar
                </Button>
              </Flex>
            </Flex>
          </Card>
        }
      />

      <div style={{ backgroundColor: palette.surface, boxShadow: '0 1px 2px 0 rgba(0, 0, 0, 0.03)', borderRadius: 8 }}>
        <TablaResponsiva<MovimientoPropio>
          columnaTitulo={esMonotributista ? 'fechaHora' : 'trabajador'}
          columnaAcciones="motivo"
          bordered
          className="tabla-redondeada"
          rowKey="id"
          columns={columnas}
          dataSource={data?.content ?? []}
          loading={isLoading}
          scroll={{ x: esMonotributista ? 600 : 860 }}
          locale={{
            emptyText: (
              <EstadoVacio error={Boolean(error)} mensaje={<>
                {error
                  ? getErrorMessage(error)
                  : hayFiltrosActivos
                    ? 'No se encontraron resultados con los filtros aplicados' // US-31 CA-3, igual que los otros listados
                    : mensajeSinMovimientos}
              </>} />
            ),
          }}
          pagination={false}
        />
      </div>

      <Flex justify="center" style={{ marginTop: 'auto', paddingTop: 20, paddingBottom: 8 }}>
        <Pagination
          current={pagina}
          pageSize={tamano}
          total={data?.totalElements ?? 0}
          showSizeChanger={false}
          hideOnSinglePage
          onChange={(p) => url.cambiar({ pagina: p })}
        />
      </Flex>

      <Modal
        title="Motivo del egreso automático"
        open={Boolean(motivoModal)}
        onCancel={() => setMotivoModal(null)}
        footer={[
          <Button key="cerrar" type="primary" onClick={() => setMotivoModal(null)}>
            Entendido
          </Button>,
        ]}
      >
        <Typography.Paragraph style={{ fontSize: 15, marginTop: 16 }}>{motivoModal}</Typography.Paragraph>
      </Modal>
    </div>
  );
}
