import java.io.File;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import org.junit.Test;

import play.Play;
import plugins.MigracoesPlugin;

/** Migrações por JDBC: ordem, histórico, idempotência, proteção contra script alterado e divisão de comandos. */
public class MigracoesTest extends Util {

    private static final Charset UTF8 = Charset.forName("UTF-8");

    private static Connection novoBanco(String nome) throws Exception {
        Class.forName("org.h2.Driver");
        return DriverManager.getConnection("jdbc:h2:mem:" + nome + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
    }

    private static File pastaTemporaria() throws Exception {
        File d = Files.createTempDirectory("migracoes").toFile();
        d.deleteOnExit();
        return d;
    }

    private static void escrever(File pasta, String nome, String conteudo) throws Exception {
        File f = new File(pasta, nome);
        Files.write(f.toPath(), conteudo.getBytes(UTF8));
        f.deleteOnExit();
    }

    private static long contar(Connection c, String tabela) throws Exception {
        Statement st = c.createStatement();
        try {
            ResultSet rs = st.executeQuery("select count(*) from " + tabela);
            rs.next();
            return rs.getLong(1);
        } finally {
            st.close();
        }
    }

    @Test
    public void divideComandosRespeitandoTextoEComentarios() {
        List<String> cmds = MigracoesPlugin.Sql.dividir(
                "-- comentário; com ponto e vírgula\n"
                + "insert into t values ('a;b', 'it''s; ok');\n"
                + "insert into t values (\"x;y\"); -- fim; da linha\n"
                + "insert into t values ('barra \\' ; ainda texto');\n\n"
                + "update t set a = 1");
        assertEquals(4, cmds.size());
        assertEquals("insert into t values ('a;b', 'it''s; ok')", cmds.get(0));
        assertEquals("insert into t values (\"x;y\")", cmds.get(1));
        assertTrue(cmds.get(2), cmds.get(2).contains("barra \\' ; ainda texto"));
        assertEquals("update t set a = 1", cmds.get(3));
    }

    @Test
    public void aplicaEmOrdemNumericaEGravaOHistorico() throws Exception {
        File pasta = pastaTemporaria();
        // V10 só funciona se rodar depois da V2 (ordem numérica, não alfabética)
        escrever(pasta, "V10__terceira.sql", "insert into t (id) values (10);");
        escrever(pasta, "V1__primeira.sql", "create table t (id int primary key);");
        escrever(pasta, "V2__segunda.sql", "insert into t (id) values (2);\ninsert into t (id) values (3);");
        escrever(pasta, "leia-me.txt", "não é migração");
        Connection c = novoBanco("mig_ordem");

        assertEquals(3, MigracoesPlugin.aplicar(c, pasta));

        assertEquals(3, contar(c, "t"));
        assertEquals(3, contar(c, "nivora_migracoes"));
        c.close();
    }

    @Test
    public void rodarDeNovoNaoAplicaNadaEAplicaSoOQueFalta() throws Exception {
        File pasta = pastaTemporaria();
        escrever(pasta, "V1__a.sql", "create table t (id int primary key);");
        Connection c = novoBanco("mig_idem");
        assertEquals(1, MigracoesPlugin.aplicar(c, pasta));
        assertEquals(0, MigracoesPlugin.aplicar(c, pasta));

        escrever(pasta, "V2__b.sql", "insert into t (id) values (1);");
        assertEquals(1, MigracoesPlugin.aplicar(c, pasta));

        assertEquals(1, contar(c, "t"));
        assertEquals(2, contar(c, "nivora_migracoes"));
        c.close();
    }

    @Test
    public void scriptJaAplicadoQueFoiEditadoParaComErro() throws Exception {
        File pasta = pastaTemporaria();
        escrever(pasta, "V1__a.sql", "create table t (id int primary key);");
        Connection c = novoBanco("mig_edit");
        MigracoesPlugin.aplicar(c, pasta);

        escrever(pasta, "V1__a.sql", "create table t (id int primary key, extra int);");
        try {
            MigracoesPlugin.aplicar(c, pasta);
            fail("deveria recusar script alterado");
        } catch (IllegalStateException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("V1__a.sql"));
        }
        c.close();
    }

    @Test
    public void fimDeLinhaDoWindowsNaoMudaOChecksum() throws Exception {
        File pasta = pastaTemporaria();
        escrever(pasta, "V1__a.sql", "create table t (id int primary key);\ninsert into t values (1);\n");
        Connection c = novoBanco("mig_crlf");
        MigracoesPlugin.aplicar(c, pasta);

        escrever(pasta, "V1__a.sql", "create table t (id int primary key);\r\ninsert into t values (1);\r\n");

        assertEquals(0, MigracoesPlugin.aplicar(c, pasta)); // o Git do Windows converte LF em CRLF
        c.close();
    }

    @Test
    public void erroNoScriptMostraQualArquivoEOComando() throws Exception {
        File pasta = pastaTemporaria();
        escrever(pasta, "V1__quebrada.sql", "create table t (id int primary key);\ninsert into naoexiste values (1);");
        Connection c = novoBanco("mig_erro");
        try {
            MigracoesPlugin.aplicar(c, pasta);
            fail("deveria falhar");
        } catch (java.sql.SQLException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("V1__quebrada.sql"));
            assertTrue(e.getMessage(), e.getMessage().contains("naoexiste"));
        }
        assertEquals(0, contar(c, "nivora_migracoes")); // falhou: não foi registrada como aplicada
        c.close();
    }

    @Test
    public void asSeteMigracoesDoProjetoAplicamEmUmBancoVazio() throws Exception {
        Connection c = novoBanco("mig_projeto");

        assertEquals(7, MigracoesPlugin.aplicar(c, Play.getFile("db/migration")));
        assertEquals(0, MigracoesPlugin.aplicar(c, Play.getFile("db/migration")));

        assertTrue(contar(c, "usuario") == 0);
        assertTrue(contar(c, "questao") > 0); // V5 traz as questões de exemplo
        c.close();
    }
}
