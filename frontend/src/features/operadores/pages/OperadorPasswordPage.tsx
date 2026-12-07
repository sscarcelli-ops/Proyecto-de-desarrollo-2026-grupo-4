import { Alert, Button, Flex, Form, Skeleton, Typography, App as AntdApp } from 'antd';
import { useNavigate, useParams } from 'react-router';
import { rutaListado } from '../../../shared/hooks/useParametrosUrl';
import { CampoConfirmarPassword, CampoPasswordNueva } from '../../../shared/components/CamposPassword';
import { PaginaFormulario } from '../../../shared/components/PaginaFormulario';
import { NotFoundPage } from '../../../routes/NotFoundPage';
import { PATHS } from '../../../routes/paths';
import { getErrorMessage, toFormFieldErrors } from '../../../shared/lib/apiError';
import { idDeRuta } from '../../../shared/lib/idDeRuta';
import { useCambiarPasswordOperador, useOperador } from '../api/operadores';
import { useEnvioUnico } from '../../../shared/hooks/useEnvioUnico';

interface Valores {
  password: string;
  confirmarPassword: string;
}

// US-17: el Administrador define una contraseña nueva para un Operador (RF-07, RNF-09). Se llega desde el menú "⋯" del
// listado de Operadores. La contraseña cumple la política de US-44 (mismos campos que el alta) y no se pide la anterior.
export function OperadorPasswordPage() {
  const { id: parametro } = useParams();
  // Un id que no es un número (/operadores/abc/contrasena) no llega al backend: "página no encontrada"
  const idValido = idDeRuta(parametro);
  const id = idValido === null ? undefined : String(idValido);
  const navigate = useNavigate();
  const { message } = AntdApp.useApp();
  const [form] = Form.useForm<Valores>();
  const { data: operador, error, isLoading } = useOperador(id);
  const cambiar = useCambiarPasswordOperador(id ?? '');
  const puedeEnviar = useEnvioUnico(cambiar.isPending);

  const volver = () => navigate(rutaListado(PATHS.operadores));

  const onFinish = ({ password }: Valores) => {
    // Doble clic o Enter dos veces: el segundo envío se descarta (ver useEnvioUnico)
    if (!puedeEnviar()) return;
    cambiar.mutate(
      { password },
      {
        onSuccess: () => {
          message.success('Contraseña actualizada.');
          volver();
        },
        onError: (err) => {
          form.setFields(toFormFieldErrors(err));
          message.error(getErrorMessage(err));
        },
      },
    );
  };

  if (idValido === null) {
    return <NotFoundPage />;
  }

  return (
    <PaginaFormulario titulo="Cambiar contraseña">
      {error && (
        <Flex vertical gap={16} align="center">
          <Alert type="error" showIcon title="No se pudo cargar el Operador" description={getErrorMessage(error)} style={{ width: '100%' }} />
          <Button onClick={volver}>Volver al listado</Button>
        </Flex>
      )}

      {isLoading && <Skeleton active />}

      {operador && (
        <Form form={form} layout="vertical" onFinish={onFinish}>
          <Typography.Paragraph type="secondary">
            Definí una contraseña nueva para {operador.nombre} {operador.apellido} ({operador.email}). La anterior
            deja de servir y se cierran sus sesiones abiertas.
          </Typography.Paragraph>
          <CampoPasswordNueva label="Contraseña nueva" />
          <CampoConfirmarPassword />

          <Flex justify="flex-end" gap={8} wrap>
            <Button onClick={volver}>Cancelar</Button>
            <Button type="primary" htmlType="submit" loading={cambiar.isPending}>Cambiar contraseña</Button>
          </Flex>
        </Form>
      )}
    </PaginaFormulario>
  );
}
