import { Alert, Flex, Pagination, Typography } from 'antd';
import type { TableColumnsType } from 'antd';
import { palette } from '../../../app/theme';
import { EncabezadoPagina } from '../../../shared/components/EncabezadoPagina';
import { EstadoVacio } from '../../../shared/components/EstadoVacio';
import { TablaResponsiva } from '../../../shared/components/TablaResponsiva';
import { usePaginaValida, useParametrosUrl } from '../../../shared/hooks/useParametrosUrl';
import { getErrorMessage } from '../../../shared/lib/apiError';
import { textoUbicacion } from '../../ubicaciones/api/ubicaciones';
import { useMisBarriosHabilitados, type BarrioHabilitado } from '../api/barriosHabilitados';

const TAMANO_PAGINA = 10;

/**
 * US-30: barrios privados activos en los que la Empresa o el Monotributista autenticado
 * está habilitado para operar (RI-03). Pantalla compartida para ambos roles.
 */
export function BarriosHabilitadosPage() {
  const url = useParametrosUrl();
  const pagina = url.numero('pagina', 1);

  const { data, isLoading, isError, error } = useMisBarriosHabilitados(pagina, TAMANO_PAGINA);
  usePaginaValida(url, pagina, data?.totalPages);

  const columnas: TableColumnsType<BarrioHabilitado> = [
    {
      title: 'Barrio',
      dataIndex: 'nombre',
      key: 'nombre',
      ellipsis: true,
    },
    {
      title: 'Localidad',
      key: 'ubicacion',
      ellipsis: true,
      render: (_, barrio) =>
        textoUbicacion(barrio.provincia, barrio.localidad) ?? (
          <Typography.Text type="secondary">Sin cargar</Typography.Text>
        ),
    },
    {
      title: 'Dirección',
      dataIndex: 'direccion',
      key: 'direccion',
      ellipsis: true,
    },
  ];

  return (
    <div style={{ width: '100%', flex: 1, display: 'flex', flexDirection: 'column' }}>
      <EncabezadoPagina titulo="Barrios en los que estoy habilitado" />

      {isError && (
        <Alert
          type="error"
          showIcon
          title="No se pudieron cargar los barrios habilitados"
          description={getErrorMessage(error)}
          style={{ marginBottom: 16, borderRadius: 8 }}
        />
      )}

      <div
        style={{
          backgroundColor: palette.surface,
          boxShadow: '0 1px 2px 0 rgba(0, 0, 0, 0.03)',
          borderRadius: 8,
        }}
      >
        <TablaResponsiva<BarrioHabilitado>
          columnaTitulo="nombre"
          bordered
          className="tabla-redondeada"
          rowKey="id"
          tableLayout="fixed"
          scroll={{ x: 650 }}
          columns={columnas}
          dataSource={data?.content ?? []}
          loading={isLoading}
          pagination={false}
          locale={{
            emptyText: (
              <EstadoVacio
                error={isError}
                mensaje={
                  isError
                    ? 'No se pudieron cargar los barrios habilitados'
                    : 'Todavía no tenés barrios privados habilitados'
                }
              />
            ),
          }}
        />
      </div>

      <Flex justify="center" style={{ marginTop: 'auto', paddingTop: 20, paddingBottom: 8 }}>
        <Pagination
          current={pagina}
          pageSize={TAMANO_PAGINA}
          total={data?.totalElements ?? 0}
          showSizeChanger={false}
          hideOnSinglePage
          onChange={(p) => url.cambiar({ pagina: p === 1 ? null : p })}
        />
      </Flex>
    </div>
  );
}
