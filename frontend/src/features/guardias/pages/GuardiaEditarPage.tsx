import { Alert, Button, Flex, Form, Skeleton, App as AntdApp } from 'antd';
import { rutaListado } from '../../../shared/hooks/useParametrosUrl';
import { useNavigate, useParams } from 'react-router';
import { marcarErroresDeGuardia, useGuardia, useModificarGuardia } from '../api/guardias';
import { GuardiaForm } from '../components/GuardiaForm';
import { getErrorMessage } from '../../../shared/lib/apiError';
import { PATHS } from '../../../routes/paths';
import { NotFoundPage } from '../../../routes/NotFoundPage';
import { idDeRuta } from '../../../shared/lib/idDeRuta';
import { PaginaFormulario } from '../../../shared/components/PaginaFormulario';
import { useEnvioUnico } from '../../../shared/hooks/useEnvioUnico';

// US-32: modificar un Guardia del barrio (Operador). La contraseña es opcional: en blanco no se cambia.
export function GuardiaEditarPage() {
  const { id: parametro } = useParams();
  // Un id que no es un número (/guardias/abc/editar) no llega al backend: "página no encontrada"
  const idValido = idDeRuta(parametro);
  const id = idValido === null ? undefined : String(idValido);
  const navigate = useNavigate();
  const { message } = AntdApp.useApp();
  const [form] = Form.useForm();
  const { data: guardia, error, isLoading } = useGuardia(id);
  const modificar = useModificarGuardia(id ?? '');
  const puedeEnviar = useEnvioUnico(modificar.isPending);

  const volver = () => navigate(rutaListado(PATHS.guardias));

  if (idValido === null) {
    return <NotFoundPage />;
  }

  return (
    <PaginaFormulario titulo="Editar Guardia">
      {error && (
        <Flex vertical gap={16} align="center">
          {/* Un Guardia de otro barrio responde 404, igual que uno inexistente (US-42) */}
          <Alert type="error" showIcon title="No se pudo cargar el Guardia" description={getErrorMessage(error)} style={{ width: '100%' }} />
          <Button onClick={volver}>Volver al listado</Button>
        </Flex>
      )}

      {isLoading && <Skeleton active />}

      {guardia && (
        <GuardiaForm
          form={form}
          edicion
          initialValues={{ nombre: guardia.nombre, apellido: guardia.apellido, email: guardia.email }}
          loading={modificar.isPending}
          textoBoton="Confirmar"
          onCancel={volver}
          onFinish={({ nombre, apellido, email, password }) => {
            // Doble clic o Enter dos veces: el segundo envío se descarta (ver useEnvioUnico)
            if (!puedeEnviar()) return;
            modificar.mutate(
              { nombre, apellido, email, password: password || undefined },
              {
                onSuccess: () => {
                  message.success('Guardia actualizado.');
                  volver();
                },
                onError: (err) => {
                  if (!marcarErroresDeGuardia(form, err)) {
                    message.error(getErrorMessage(err));
                  }
                },
              },
            );
          }}
        />
      )}
    </PaginaFormulario>
  );
}
