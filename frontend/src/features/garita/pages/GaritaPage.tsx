import { useState } from 'react';
import {
  Alert,
  App,
  Avatar,
  Button,
  Card,
  ConfigProvider,
  Flex,
  Form,
  Input,
  Radio,
  Spin,
  Tag,
  Typography,
} from 'antd';
import {
  ExclamationCircleOutlined,
  SearchOutlined,
  UserOutlined,
  CheckCircleOutlined,
  LoginOutlined,
} from '@ant-design/icons';
import { garitaTheme, palette, estadoTonos } from '../../../app/theme';
import {
  useBuscarPorDni,
  useVerificarAcceso,
  useRegistrarIngreso,
  useRegistrarEgreso,
  useFotoVinculo,
  type BusquedaDniResponse,
  type VinculoResultado,
} from '../api/garitaApi';
import { getErrorMessage } from '../../../shared/lib/apiError';
import { useCurrentUser } from '../../auth/api/useCurrentUser';
import { BotonCambiarPassword } from '../../auth/components/BotonCambiarPassword';
import { BotonCerrarSesion } from '../../auth/components/BotonCerrarSesion';
import { Logo } from '../../../shared/components/Logo';

const { Title, Text, Paragraph } = Typography;

type PasoGarita = 'BUSQUEDA' | 'SELECCION_EMPRESA' | 'HABILITADO' | 'DENEGADO' | 'REGISTRAR_EGRESO';

/* ========================================================================= */
/* COMPONENTES REUTILIZABLES DE GARITA                                       */
/* ========================================================================= */

/** Barra superior fija del guardia (misma paleta azul institucional del menú general) */
function GaritaHeader({ nombreGuardia }: { nombreGuardia: string }) {
  return (
    <header
      style={{
        width: '100%',
        // El padding va dentro del 100%: si no, el encabezado es 32 px más ancho que la pantalla (scroll horizontal)
        boxSizing: 'border-box',
        backgroundColor: palette.sidebar,
        borderBottom: '1px solid rgba(255, 255, 255, 0.1)',
        padding: '12px 16px',
        display: 'flex',
        justifyContent: 'center',
        boxShadow: '0 2px 4px rgba(0,0,0,0.12)',
        position: 'sticky',
        top: 0,
        zIndex: 100,
      }}
    >
      <div
        style={{
          width: '100%',
          // A lo ancho de la pantalla: logo y nombre a la izquierda, cerrar sesión a la derecha
          maxWidth: 1200,
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
        }}
      >
        <Logo size={32} sobreOscuro />

        <div
          style={{
            width: 1,
            height: 24,
            backgroundColor: 'rgba(255, 255, 255, 0.25)',
            margin: '0 12px',
          }}
        />

        <Text
          strong
          style={{
            fontSize: 15,
            color: palette.sidebarTextActive,
            flex: 1,
            textAlign: 'left',
            overflow: 'hidden',
            textOverflow: 'ellipsis',
            whiteSpace: 'nowrap',
          }}
        >
          Guardia: {nombreGuardia}
        </Text>

        <div
          style={{
            width: 1,
            height: 24,
            backgroundColor: 'rgba(255, 255, 255, 0.25)',
            margin: '0 12px',
          }}
        />

        {/* US-05: el mismo botón y la misma confirmación que el menú lateral de los demás roles */}
        <BotonCerrarSesion ayudaEn="bottom" style={{ color: palette.sidebarTextActive }} />
      </div>
    </header>
  );
}

/** Título estándar en dos líneas de las tarjetas de Garita */
function GaritaTitulo({ marginBottom = 28 }: { marginBottom?: number }) {
  return (
    <>
      <Title
        level={2}
        style={{
          textAlign: 'center',
          margin: 0,
          fontWeight: 700,
          fontSize: 24,
          color: palette.text,
        }}
      >
        Control de acceso
      </Title>
      <Title
        level={3}
        style={{
          textAlign: 'center',
          margin: `6px 0 ${marginBottom}px`,
          fontWeight: 700,
          fontSize: 20,
          color: palette.text,
        }}
      >
        Ingreso / Egreso
      </Title>
    </>
  );
}

/**
 * Ficha con la foto, el nombre, el DNI, la Empresa y un aviso si no hay foto.
 * Cada Empresa o Monotributista carga sus propios datos del trabajador, así que la ficha muestra los del
 * vínculo que corresponde a la pantalla (el elegido, o el del ingreso activo) y no los mezcla (US-37 CA-3).
 */
function FichaTrabajador({
  dni,
  vinculo,
  nombreVinculo,
  marginBottom = 24,
}: {
  dni: string;
  vinculo: VinculoResultado | undefined;
  nombreVinculo?: string;
  marginBottom?: number;
}) {
  const foto = useFotoVinculo(dni, vinculo);
  const sinFoto = !vinculo?.tieneFoto || foto.error;
  return (
    <Flex gap={16} align="center" style={{ marginBottom }}>
      <Avatar
        // Grande para que el Guardia compare la cara con la persona. El tamaño es el mismo con o sin foto:
        // si cambiara al elegir otro vínculo, la lista de vínculos se correría debajo del mouse
        size={88}
        src={foto.url}
        alt={foto.url ? `Foto de ${vinculo?.nombre} ${vinculo?.apellido}` : undefined}
        icon={<UserOutlined />}
        style={{ backgroundColor: palette.primary, flexShrink: 0 }}
      />
      {/* minWidth 0: sin esto la columna no se achica más que su texto y en un celular de 320 px la ficha
          se sale de la tarjeta. Los nombres largos y el aviso pasan a la línea siguiente en lugar de cortarse */}
      <Flex vertical style={{ minWidth: 0, flex: 1, overflowWrap: 'anywhere' }}>
        <Title level={4} style={{ margin: 0, fontWeight: 700, fontSize: 17 }}>
          {vinculo?.nombre} {vinculo?.apellido}
        </Title>
        <Text style={{ fontSize: 15, color: palette.textSecondary }}>
          DNI: {dni}
        </Text>
        {nombreVinculo && (
          <Text strong style={{ fontSize: 14, color: palette.textSecondary, marginTop: 2 }}>
            {nombreVinculo}
          </Text>
        )}
        {sinFoto && (
          <Tag
            color="warning"
            icon={<ExclamationCircleOutlined />}
            // El Tag no corta el texto por defecto (nowrap): en pantallas angostas el aviso ocupa dos líneas
            style={{ marginTop: 4, width: 'fit-content', maxWidth: '100%', whiteSpace: 'normal', fontSize: 12 }}
          >
            Sin foto: solicitar DNI físico
          </Tag>
        )}
      </Flex>
    </Flex>
  );
}

/** Tarjeta blanca contenedora principal */
function GaritaCard({
  children,
  padding = '36px 24px',
}: {
  children: React.ReactNode;
  padding?: string;
}) {
  return (
    <Card
      variant="outlined"
      style={{
        borderRadius: 8,
        borderColor: palette.border,
        backgroundColor: palette.surface,
      }}
      styles={{ body: { padding } }}
    >
      {children}
    </Card>
  );
}

/* ========================================================================= */
/* PÁGINA PRINCIPAL DE GARITA (US-37, US-38, US-39, US-40)                    */
/* ========================================================================= */
export function GaritaPage() {
  const user = useCurrentUser();
  const { message } = App.useApp();

  // Estados del flujo
  const [paso, setPaso] = useState<PasoGarita>('BUSQUEDA');
  const [trabajador, setTrabajador] = useState<BusquedaDniResponse | null>(null);
  const [vinculoSeleccionado, setVinculoSeleccionado] = useState<VinculoResultado | null>(null);
  const [errorBusqueda, setErrorBusqueda] = useState<string | null>(null);
  const [motivoDenegado, setMotivoDenegado] = useState<string>('');

  const buscarMutation = useBuscarPorDni();
  const verificarMutation = useVerificarAcceso();
  const ingresoMutation = useRegistrarIngreso();
  const egresoMutation = useRegistrarEgreso();

  // Detecta si el motivo de denegación es un ingreso activo (para ofrecer registrar egreso)
  const esIngresoActivo = motivoDenegado.includes('ya tiene un ingreso activo');

  // ── US-37: Búsqueda por DNI ────────────────────────────────────────────────
  const onBuscar = (values: { dni: string }) => {
    const limpio = values.dni?.trim();
    if (!limpio) return;

    setErrorBusqueda(null);
    setMotivoDenegado('');

    buscarMutation.mutate(limpio, {
      onSuccess: (data) => {
        setTrabajador(data);

        // US-37 CA-4: Si tiene ingreso activo en el barrio -> Pantalla REGISTRAR EGRESO directa (amarilla)
        if (data.ingresoActivo) {
          setPaso('REGISTRAR_EGRESO');
        } else if (data.vinculosBusqueda.length > 1) {
          // Si tiene más de una empresa/vínculo -> Pantalla de selección
          setVinculoSeleccionado(data.vinculosBusqueda[0]);
          setPaso('SELECCION_EMPRESA');
        } else if (data.vinculosBusqueda.length === 1) {
          // Si tiene una sola empresa -> Verificar directo (US-38)
          const unico = data.vinculosBusqueda[0];
          setVinculoSeleccionado(unico);
          ejecutarVerificacion(unico);
        } else {
          setErrorBusqueda('No se encontró un trabajador con este DNI');
        }
      },
      onError: (err) => {
        setTrabajador(null);
        setErrorBusqueda(getErrorMessage(err));
      },
    });
  };

  // ── US-38: Verificación de Acceso ──────────────────────────────────────────
  const ejecutarVerificacion = (vinculo: VinculoResultado) => {
    if (!vinculo.trabajadorId) return;

    verificarMutation.mutate(vinculo.trabajadorId, {
      onSuccess: (res) => {
        if (res.habilitado) {
          setPaso('HABILITADO');
        } else {
          setMotivoDenegado(res.motivo || 'No habilitado para ingresar');
          setPaso('DENEGADO');
        }
      },
      onError: (err) => {
        setMotivoDenegado(getErrorMessage(err));
        setPaso('DENEGADO');
      },
    });
  };

  // ── US-39: Registrar ingreso ───────────────────────────────────────────────
  const onRegistrarIngreso = () => {
    if (!vinculoSeleccionado?.trabajadorId) return;

    ingresoMutation.mutate(vinculoSeleccionado.trabajadorId, {
      onSuccess: () => {
        message.success('Ingreso registrado correctamente');
        volverABusqueda();
      },
      onError: (err) => {
        message.error(getErrorMessage(err));
      },
    });
  };

  // ── US-40: Registrar egreso ────────────────────────────────────────────────
  const onRegistrarEgreso = (trabajadorId: number) => {
    egresoMutation.mutate(trabajadorId, {
      onSuccess: () => {
        message.success('Egreso registrado correctamente');
        volverABusqueda();
      },
      onError: (err) => {
        message.error(getErrorMessage(err));
      },
    });
  };

  const volverABusqueda = () => {
    setPaso('BUSQUEDA');
    setTrabajador(null);
    setVinculoSeleccionado(null);
    setErrorBusqueda(null);
    setMotivoDenegado('');
  };

  const volverASeleccionOABusqueda = () => {
    if (trabajador && trabajador.vinculosBusqueda.length > 1) {
      setPaso('SELECCION_EMPRESA');
    } else {
      volverABusqueda();
    }
  };

  return (
    <ConfigProvider theme={garitaTheme} componentSize="large">
      <div
        style={{
          minHeight: '100vh',
          backgroundColor: palette.background,
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
        }}
      >
        {/* Barra superior fija */}
        <GaritaHeader nombreGuardia={user?.nombre ?? user?.email ?? 'Guardia'} />

        {/* Contenedor central (ancho móvil 420px centrado) */}
        <div
          style={{
            width: '100%',
            maxWidth: 420,
            boxSizing: 'border-box',
            padding: '60px 16px 40px',
          }}
        >
          {/* ========================================================================= */}
          {/* PANTALLA 1: BÚSQUEDA POR DNI (Wireframe Screen 2)                         */}
          {/* ========================================================================= */}
          {paso === 'BUSQUEDA' && (
            <Flex vertical gap={16}>
              <GaritaCard padding="40px 24px">
                <GaritaTitulo marginBottom={36} />

                {errorBusqueda && (
                  <Alert
                    type="error"
                    showIcon
                    title={errorBusqueda}
                    style={{
                      marginBottom: 28,
                      borderRadius: 6,
                    }}
                  />
                )}

                <Form
                  layout="vertical"
                  onFinish={onBuscar}
                  requiredMark={false}
                  onValuesChange={() => setErrorBusqueda(null)}
                >
                  <Form.Item
                    name="dni"
                    rules={[
                      { required: true, message: 'Ingrese el número de DNI' },
                      { pattern: /^[0-9]+$/, message: 'Solo números, sin puntos' },
                    ]}
                    style={{ marginBottom: 60 }}
                  >
                    <Input
                      placeholder="Ingrese número de DNI..."
                      maxLength={8}
                      allowClear
                      autoFocus
                      inputMode="numeric"
                      style={{
                        height: 50,
                        fontSize: 16,
                        borderColor: palette.border,
                        borderRadius: 6,
                        marginTop: 10,
                        marginBottom: 10,
                      }}
                    />
                  </Form.Item>

                  <Flex justify="center" style={{ marginTop: 8 }}>
                    <Button
                      type="primary"
                      htmlType="submit"
                      loading={buscarMutation.isPending}
                      icon={<SearchOutlined />}
                      style={{
                        height: 48,
                        paddingInline: 40,
                        fontSize: 16,
                        fontWeight: 600,
                        borderRadius: 6,
                      }}
                    >
                      Buscar Trabajador
                    </Button>
                  </Flex>
                </Form>
              </GaritaCard>

              {/* US-07 */}
              <BotonCambiarPassword forma="boton" />
            </Flex>
          )}

          {/* Spinner durante la verificación */}
          {verificarMutation.isPending && (
            <Flex justify="center" align="center" style={{ padding: 48 }}>
              <Spin size="large" description="Verificando habilitación..." />
            </Flex>
          )}

          {/* ========================================================================= */}
          {/* PANTALLA 2: ELEGIR EMPRESA (Wireframe Screen 3)                           */}
          {/* ========================================================================= */}
          {!verificarMutation.isPending && paso === 'SELECCION_EMPRESA' && trabajador && (
            <GaritaCard>
              <GaritaTitulo />

              {/* La ficha muestra el vínculo marcado en la lista; al buscar queda marcado el primero */}
              <FichaTrabajador
                dni={trabajador.dni}
                vinculo={vinculoSeleccionado ?? trabajador.vinculosBusqueda[0]}
                marginBottom={20}
              />

              <Paragraph style={{ fontSize: 14, color: palette.textSecondary, marginBottom: 18, marginTop: 25 }}>
                El trabajador tiene más de un vínculo registrado.
                <br />
                <Text strong style={{ color: palette.text, fontSize: 15 }}>
                  ¿Bajo qué Empresa o Monotributista ingresa hoy?
                </Text>
              </Paragraph>

              <Radio.Group
                value={vinculoSeleccionado?.trabajadorId}
                onChange={(e) => {
                  const sel = trabajador.vinculosBusqueda.find(
                    (v) => v.trabajadorId === e.target.value,
                  );
                  if (sel) setVinculoSeleccionado(sel);
                }}
                style={{ width: '100%', marginBottom: 28 }}
              >
                <Flex vertical gap={10}>
                  {trabajador.vinculosBusqueda.map((v) => (
                    <Card
                      key={v.trabajadorId}
                      size="small"
                      hoverable
                      onClick={() => setVinculoSeleccionado(v)}
                      style={{
                        cursor: 'pointer',
                        borderRadius: 6,
                        borderColor:
                          vinculoSeleccionado?.trabajadorId === v.trabajadorId
                            ? palette.primary
                            : palette.borderSoft,
                      }}
                      styles={{ body: { padding: '10px 14px' } }}
                    >
                      <Radio value={v.trabajadorId} style={{ width: '100%' }}>
                        <Text strong style={{ fontSize: 15, color: palette.text }}>
                          {v.nombreVinculo}
                        </Text>
                      </Radio>
                    </Card>
                  ))}
                </Flex>
              </Radio.Group>

              <Flex gap={12} wrap>
                <Button
                  type="primary"
                  onClick={() => vinculoSeleccionado && ejecutarVerificacion(vinculoSeleccionado)}
                  style={{ flex: 2, height: 46, fontSize: 15, fontWeight: 600 }}
                >
                  Continuar con el ingreso
                </Button>
                <Button
                  onClick={volverABusqueda}
                  style={{ flex: 1, height: 46, fontSize: 15 }}
                >
                  Cancelar
                </Button>
              </Flex>
            </GaritaCard>
          )}

          {/* ========================================================================= */}
          {/* PANTALLA: REGISTRAR EGRESO (Wireframe pantalla amarilla / US-37 CA-4)     */}
          {/* ========================================================================= */}
          {!verificarMutation.isPending && paso === 'REGISTRAR_EGRESO' && trabajador?.ingresoActivo && (
            <GaritaCard>
              <GaritaTitulo />

              {/* En el egreso no se elige vínculo: la ficha muestra el vínculo con el que entró */}
              <FichaTrabajador
                dni={trabajador.dni}
                vinculo={
                  trabajador.vinculosBusqueda.find(
                    (v) => v.trabajadorId === trabajador.ingresoActivo?.trabajadorId,
                  ) ?? trabajador.vinculosBusqueda[0]
                }
                nombreVinculo={trabajador.ingresoActivo.nombreVinculo}
                marginBottom={28}
              />

              <div
                style={{
                  backgroundColor: palette.warning,
                  color: palette.surface,
                  textAlign: 'center',
                  padding: '16px 12px',
                  borderRadius: 6,
                  fontWeight: 700,
                  fontSize: 18,
                  letterSpacing: '0.5px',
                  marginBottom: 60,
                  marginTop: 40,
                  boxShadow: '0 2px 4px rgba(183,110,0,0.2)',
                }}
              >
                REGISTRAR EGRESO
              </div>

              <Flex gap={12} wrap>
                <Button
                  type="primary"
                  loading={egresoMutation.isPending}
                  onClick={() => {
                    if (!trabajador.ingresoActivo?.trabajadorId) return;
                    onRegistrarEgreso(trabajador.ingresoActivo.trabajadorId);
                  }}
                  style={{
                    flex: 1,
                    height: 46,
                    fontSize: 15,
                    fontWeight: 600,
                    backgroundColor: palette.warning,
                    borderColor: palette.warning,
                  }}
                >
                  Registrar egreso
                </Button>
                <Button
                  onClick={volverABusqueda}
                  style={{ flex: 1, height: 46, fontSize: 15 }}
                >
                  Cancelar
                </Button>
              </Flex>
            </GaritaCard>
          )}

          {/* ========================================================================= */}
          {/* PANTALLA 3: ACCESO HABILITADO (Wireframe Screen 7) — US-39                */}
          {/* ========================================================================= */}
          {!verificarMutation.isPending && paso === 'HABILITADO' && trabajador && (
            <GaritaCard>
              <GaritaTitulo />

              <FichaTrabajador
                dni={trabajador.dni}
                vinculo={vinculoSeleccionado ?? trabajador.vinculosBusqueda[0]}
                nombreVinculo={vinculoSeleccionado?.nombreVinculo}
                marginBottom={28}
              />

              <div
                style={{
                  backgroundColor: palette.success,
                  color: palette.surface,
                  textAlign: 'center',
                  padding: '16px 12px',
                  borderRadius: 6,
                  fontWeight: 700,
                  fontSize: 18,
                  letterSpacing: '0.5px',
                  marginBottom: 60,
                  marginTop: 40,
                  boxShadow: '0 2px 4px rgba(30,123,74,0.2)',
                }}
              >
                ACCESO HABILITADO
              </div>

              <Flex gap={12} wrap>
                <Button
                  type="primary"
                  icon={<LoginOutlined />}
                  loading={ingresoMutation.isPending}
                  onClick={onRegistrarIngreso}
                  style={{ flex: 1, height: 46, fontSize: 15, fontWeight: 600 }}
                >
                  Registrar ingreso
                </Button>
                <Button
                  onClick={volverABusqueda}
                  disabled={ingresoMutation.isPending}
                  style={{ flex: 1, height: 46, fontSize: 15 }}
                >
                  Cancelar
                </Button>
              </Flex>
            </GaritaCard>
          )}

          {/* ========================================================================= */}
          {/* PANTALLA 4: ACCESO DENEGADO (Wireframe Screen 5)                          */}
          {/* ========================================================================= */}
          {!verificarMutation.isPending && paso === 'DENEGADO' && trabajador && (
            <GaritaCard>
              <GaritaTitulo />

              <FichaTrabajador
                dni={trabajador.dni}
                vinculo={vinculoSeleccionado ?? trabajador.vinculosBusqueda[0]}
                nombreVinculo={vinculoSeleccionado?.nombreVinculo}
                marginBottom={24}
              />

              <div
                style={{
                  backgroundColor: palette.error,
                  color: palette.surface,
                  textAlign: 'center',
                  padding: '16px 12px',
                  borderRadius: 6,
                  fontWeight: 700,
                  fontSize: 18,
                  letterSpacing: '0.5px',
                  marginBottom: 16,
                  boxShadow: '0 2px 4px rgba(179,38,30,0.2)',
                }}
              >
                ACCESO DENEGADO
              </div>

              {!esIngresoActivo && (
                <div style={{ textAlign: 'center', marginBottom: 28 }}>
                  <Text strong style={{ fontSize: 15, color: palette.text }}>
                    Motivo: {motivoDenegado}
                  </Text>
                </div>
              )}

              {esIngresoActivo && trabajador?.ingresoActivo && (
                <div
                  style={{
                    backgroundColor: estadoTonos.aviso.background,
                    border: `1px solid ${estadoTonos.aviso.borderColor}`,
                    borderRadius: 6,
                    padding: '12px 16px',
                    marginBottom: 24,
                    textAlign: 'center',
                  }}
                >
                  <Text style={{ fontSize: 14, color: estadoTonos.aviso.color }}>
                    Ingresó bajo <Text strong>{trabajador.ingresoActivo.nombreVinculo}</Text>.
                    Registre su egreso para habilitarlo.
                  </Text>
                </div>
              )}

              <Flex gap={12} wrap>
                <Button
                  type="primary"
                  onClick={volverABusqueda}
                  style={{ flex: 1, height: 46, fontSize: 15, fontWeight: 600 }}
                >
                  Nueva búsqueda
                </Button>

                {esIngresoActivo && trabajador?.ingresoActivo ? (
                  <Button
                    loading={egresoMutation.isPending}
                    icon={<CheckCircleOutlined />}
                    onClick={() => {
                      if (!trabajador?.ingresoActivo?.trabajadorId) return;
                      onRegistrarEgreso(trabajador.ingresoActivo!.trabajadorId);
                    }}
                    style={{
                      flex: 1,
                      height: 46,
                      fontSize: 15,
                      fontWeight: 600,
                      backgroundColor: palette.warning,
                      borderColor: palette.warning,
                      color: palette.surface,
                    }}
                  >
                    Registrar egreso
                  </Button>
                ) : (
                  <Button
                    onClick={volverASeleccionOABusqueda}
                    style={{ flex: 1, height: 46, fontSize: 15 }}
                  >
                    Volver
                  </Button>
                )}
              </Flex>
            </GaritaCard>
          )}
        </div>
      </div>
    </ConfigProvider>
  );
}
