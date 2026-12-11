package plugins;

import java.util.Properties;

import play.Play;
import play.PlayPlugin;

/**
 * Lê as credenciais do banco de variáveis de ambiente (DB_URL, DB_USER, DB_PASSWORD), como o projeto
 * Spring fazia, para que senhas nunca fiquem no código nem no GitHub. Sem a variável, vale o padrão
 * do application.conf. Nos modos test e demo (H2 em memória) não mexe em nada.
 */
public class BancoPorAmbientePlugin extends PlayPlugin {

    @Override
    public void onConfigurationRead() {
        if ("test".equals(Play.id) || "demo".equals(Play.id)) {
            return;
        }
        copiar(Play.configuration, "DB_URL", "db.url");
        copiar(Play.configuration, "DB_USER", "db.user");
        copiar(Play.configuration, "DB_PASSWORD", "db.pass");
    }

    static void copiar(Properties conf, String variavel, String chave) {
        String valor = System.getProperty(variavel);
        if (valor == null) {
            valor = System.getenv(variavel);
        }
        if (valor != null && !valor.isEmpty()) {
            conf.setProperty(chave, valor);
        }
    }
}
