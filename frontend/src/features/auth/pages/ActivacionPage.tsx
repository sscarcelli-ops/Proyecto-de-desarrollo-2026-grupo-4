import { useState } from 'react';
import { Alert, Button, Flex, Form, Input, Skeleton, Typography } from 'antd';
import { useNavigate } from 'react-router';
import { useActivacionDisponible, useActivar, useValidarActivacion, type ActivacionRequest } from '../api/activacion';
import { NotFoundPage } from '../../../routes/NotFoundPage';
import { getApiProblem, getErrorMessage, toFormFieldErrors } from '../../../shared/lib/apiError';
import { CampoConfirmarPassword, CampoPasswordNueva } from '../../../shared/components/CamposPassword';
import { PATHS } from '../../../routes/paths';
import { recortarEmail } from '../../../shared/lib/email';
import { useEnvioUnico } from '../../../shared/hooks/useEnvioUnico';

type DatosDeCuenta = Omit<ActivacionRequest, 'token'>;

/** Lo que el login recibe al terminar: muestra "Cuenta creada" y deja el email cargado. */
export interface CuentaCreadaState {
  cuentaCreada: string;
}

/**
 * US-01: activación del Administrador inicial (wireframes "Activación de cuenta" y "Registrate").
 * Paso 1: el código del manual de instalación se valida sin consumirse. Paso 2: email y contraseña; al confirmar
 * se crea el Administrador, se consume el código y va al login. El código queda solo en memoria (no en la URL).
 * Con el Administrador ya creado la pantalla no existe: muestra "página no encontrada", sin el campo del código.
 */
export function ActivacionPage() {
  const [codigo, setCodigo] = useState<string | null>(null);
  const disponible = useActivacionDisponible();

  if (disponible.isPending) {
    return <Skeleton active style={{ maxWidth: 360, margin: '0 auto' }} />;
  }
  if (disponible.isError) {
    return (
      <Alert
        type="error"
        showIcon
        title="No se pudo cargar la activación"
        description={getErrorMessage(disponible.error)}
        style={{ maxWidth: 360, margin: '0 auto' }}
      />
    );
  }
  // Mientras se completa "Registrate" no se vuelve a preguntar: al crear la cuenta pasa al login
  if (!disponible.data && codigo === null) {
    return <NotFoundPage />;
  }

  return codigo === null ? (
    <PasoCodigo onValido={setCodigo} />
  ) : (
    <PasoRegistrate codigo={codigo} />
  );
}

// Mismo texto que TOKEN_UTILIZADO del backend (ActivacionService)
const MENSAJE_UTILIZADO =
  'Este código de activación ya fue utilizado. Si ya configuró su cuenta, por favor inicie sesión con sus credenciales';

/**
 * Error del backend, con el botón "Iniciar sesión" si el código ya se usó (CA-6).
 * Un 404 también es "ya utilizado": la activación deja de existir apenas se crea el Administrador, así que si otra
 * persona la completó mientras esta llenaba "Registrate", el backend responde como si no existiera.
 */
function ErrorDeActivacion({ error }: { error: unknown }) {
  const navigate = useNavigate();
  const problema = getApiProblem(error);
  const cerrada = problema?.status === 404;
  const utilizado = problema?.code === 'TOKEN_UTILIZADO' || cerrada;

  // El botón va debajo del texto (no al costado): en el celular el mensaje queda legible
  return (
    <Alert
      type="error"
      showIcon
      title={cerrada ? MENSAJE_UTILIZADO : getErrorMessage(error)}
      description={
        utilizado && (
          <Button size="small" onClick={() => navigate(PATHS.login)} style={{ marginTop: 8 }}>
            Iniciar sesión
          </Button>
        )
      }
      style={{ marginBottom: 24 }}
    />
  );
}

function PasoCodigo({ onValido }: { onValido: (codigo: string) => void }) {
  const validar = useValidarActivacion();

  const onFinish = ({ token }: { token: string }) =>
    validar.mutate({ token }, { onSuccess: () => onValido(token) });

  return (
    <Flex vertical style={{ width: '100%', maxWidth: 360, margin: '0 auto' }}>
      <Typography.Title level={2} style={{ marginTop: 0, marginBottom: 32, textAlign: 'center' }}>
        Activación de cuenta
      </Typography.Title>

      {validar.isError && <ErrorDeActivacion error={validar.error} />}

      <Form
        layout="vertical"
        size="large"
        requiredMark={false}
        onFinish={onFinish}
        onValuesChange={() => validar.isError && validar.reset()}
      >
        <Form.Item
          label="Ingrese el Token del manual de instalación"
          name="token"
          rules={[{ required: true, whitespace: true, message: 'El código de activación es obligatorio' }]}
        >
          <Input placeholder="Token" autoComplete="off" spellCheck={false} maxLength={100} />
        </Form.Item>

        <Button type="primary" htmlType="submit" block loading={validar.isPending} style={{ marginTop: 8 }}>
          Continuar
        </Button>
      </Form>
    </Flex>
  );
}

function PasoRegistrate({ codigo }: { codigo: string }) {
  const navigate = useNavigate();
  const [form] = Form.useForm<DatosDeCuenta>();
  const activar = useActivar();
  const puedeEnviar = useEnvioUnico(activar.isPending);

  const onFinish = ({ email, password }: DatosDeCuenta) => {
    // Doble clic o Enter dos veces: el segundo envío se descarta (ver useEnvioUnico)
    if (!puedeEnviar()) return;
    activar.mutate(
      { token: codigo, email, password },
      {
        onSuccess: () => {
          const state: CuentaCreadaState = { cuentaCreada: email };
          navigate(PATHS.login, { replace: true, state });
        },
        onError: (error) => {
          // Email ya registrado: se marca en su campo. El resto (código usado o vencido) va en el aviso de arriba
          if (getApiProblem(error)?.code === 'EMAIL_DUPLICADO') {
            form.setFields([{ name: 'email', errors: [getErrorMessage(error)] }]);
            activar.reset();
          } else {
            form.setFields(toFormFieldErrors(error));
          }
        },
      },
    );
  };

  return (
    <Flex vertical style={{ width: '100%', maxWidth: 360, margin: '0 auto' }}>
      <Typography.Title level={2} style={{ marginTop: 0, marginBottom: 32 }}>
        Registrate
      </Typography.Title>

      {activar.isError && !getApiProblem(activar.error)?.errors && <ErrorDeActivacion error={activar.error} />}

      <Form
        form={form}
        layout="vertical"
        size="large"
        requiredMark={false}
        onFinish={onFinish}
        onValuesChange={() => activar.isError && activar.reset()}
      >
        <Form.Item
          label="Ingrese su Email"
          name="email"
          normalize={recortarEmail}
          rules={[
            { required: true, message: 'El email es obligatorio' },
            { type: 'email', message: 'Formato de e-mail no válido' },
          ]}
        >
          <Input placeholder="Email" autoComplete="username" inputMode="email" maxLength={255} />
        </Form.Item>

        <CampoPasswordNueva label="Genere su contraseña" placeholder="Contraseña" />
        <CampoConfirmarPassword label="Repita su contraseña" placeholder="Repetir contraseña" />

        <Button type="primary" htmlType="submit" block loading={activar.isPending} style={{ marginTop: 8 }}>
          Crear Cuenta
        </Button>
      </Form>
    </Flex>
  );
}
