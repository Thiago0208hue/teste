import java.util.concurrent.Callable;

import play.Invoker;

/**
 * Roda um trecho de teste em uma transação própria (thread nova) e confirma no final. Os testes
 * funcionais executam as ações do Play em outra thread, então os dados do teste precisam estar
 * gravados de verdade para a ação enxergá-los.
 */
public class Banco {

    public static <T> T transacao(final Callable<T> tarefa) {
        final Object[] resultado = new Object[1];
        final Throwable[] erro = new Throwable[1];
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                Invoker.invokeInThread(new Invoker.DirectInvocation() {
                    @Override
                    public void execute() {
                        try {
                            resultado[0] = tarefa.call();
                        } catch (Throwable e) {
                            erro[0] = e;
                            throw new RuntimeException(e); // faz o Play desfazer a transação
                        }
                    }
                });
            }
        });
        thread.start();
        try {
            thread.join();
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        if (erro[0] != null) {
            throw new RuntimeException(erro[0]);
        }
        @SuppressWarnings("unchecked")
        T valor = (T) resultado[0];
        return valor;
    }
}
