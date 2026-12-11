package plugins;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.CRC32;

import play.Logger;
import play.Play;
import play.PlayPlugin;
import play.db.DB;

/**
 * Aplica os scripts de db/migration (V1__nome.sql, V2__...) pelo JDBC, sem biblioteca externa.
 * Ordem dos plugins: DBPlugin (300) abre o pool, este plugin (350) migra, JPAPlugin (400) sobe o
 * Hibernate com jpa.ddl=validate.
 *
 * Como funciona: a tabela nivora_migracoes guarda versão, nome e checksum do que já foi aplicado.
 * Na subida, aplica só o que falta, em ordem. Se um script já aplicado foi editado (checksum
 * diferente), PARA com erro, para ninguém "consertar" um banco sem perceber. Nunca apaga nada.
 * Limitação: no MySQL o DDL não volta atrás; se um script falhar no meio, o que já rodou nele fica,
 * e é preciso corrigir o banco à mão antes de subir de novo.
 */
public class MigracoesPlugin extends PlayPlugin {

    static final String TABELA = "nivora_migracoes";
    private static final Pattern NOME = Pattern.compile("V(\\d+)__(.+)\\.sql");
    private static final Charset UTF8 = Charset.forName("UTF-8");

    @Override
    public void onApplicationStart() {
        if (!"true".equals(Play.configuration.getProperty("nivora.migracoes.enabled", "true"))) {
            Logger.info("Migrações desligadas (nivora.migracoes.enabled=false): nenhuma será aplicada");
            return;
        }
        if (DB.datasource == null) {
            Logger.warn("Migrações: nenhum banco configurado (db.url), nada a fazer");
            return;
        }
        try {
            Connection c = DB.datasource.getConnection();
            try {
                int n = aplicar(c, Play.getFile("db/migration"));
                Logger.info("Migrações: %s aplicada(s)", n);
            } finally {
                c.close();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Falha ao aplicar as migrações: " + e.getMessage(), e);
        } catch (IOException e) {
            throw new RuntimeException("Falha ao ler as migrações: " + e.getMessage(), e);
        }
    }

    /** Aplica o que falta e devolve quantas migrações rodou. Público para poder ser testado. */
    public static int aplicar(Connection c, File pasta) throws SQLException, IOException {
        File[] arquivos = pasta.listFiles();
        if (arquivos == null) {
            throw new IOException("Pasta de migrações não encontrada: " + pasta);
        }
        List<File> scripts = new ArrayList<File>();
        for (File f : arquivos) {
            if (NOME.matcher(f.getName()).matches()) scripts.add(f);
        }
        Collections_sort(scripts);

        Statement st = c.createStatement();
        try {
            st.execute("create table if not exists " + TABELA + " (versao int primary key, nome varchar(200) not null,"
                    + " checksum bigint not null, aplicada_em timestamp not null default current_timestamp)");
        } finally {
            st.close();
        }
        Map<Integer, Long> aplicadas = lerHistorico(c);

        int rodadas = 0;
        for (File f : scripts) {
            Matcher m = NOME.matcher(f.getName());
            m.matches();
            int versao = Integer.parseInt(m.group(1));
            String sql = new String(Files.readAllBytes(f.toPath()), UTF8);
            long soma = checksum(sql);
            Long antes = aplicadas.get(versao);
            if (antes != null) {
                if (antes.longValue() != soma) {
                    throw new IllegalStateException("A migração " + f.getName() + " já foi aplicada e depois foi alterada."
                            + " Não edite scripts antigos: crie uma nova versão.");
                }
                continue;
            }
            for (String comando : Sql.dividir(sql)) {
                Statement s = c.createStatement();
                try {
                    s.execute(comando);
                } catch (SQLException e) {
                    throw new SQLException("Erro em " + f.getName() + ": " + e.getMessage() + " | comando: " + resumo(comando), e);
                } finally {
                    s.close();
                }
            }
            PreparedStatement ins = c.prepareStatement("insert into " + TABELA + " (versao, nome, checksum) values (?, ?, ?)");
            try {
                ins.setInt(1, versao);
                ins.setString(2, f.getName());
                ins.setLong(3, soma);
                ins.executeUpdate();
            } finally {
                ins.close();
            }
            Logger.info("Migração aplicada: %s", f.getName());
            rodadas++;
        }
        return rodadas;
    }

    private static Map<Integer, Long> lerHistorico(Connection c) throws SQLException {
        Map<Integer, Long> mapa = new HashMap<Integer, Long>();
        Statement st = c.createStatement();
        try {
            ResultSet rs = st.executeQuery("select versao, checksum from " + TABELA);
            while (rs.next()) mapa.put(rs.getInt(1), rs.getLong(2));
        } finally {
            st.close();
        }
        return mapa;
    }

    /** Ignora fim de linha (CRLF do Windows x LF do Git) para o checksum não mudar de um computador para outro. */
    static long checksum(String sql) {
        CRC32 crc = new CRC32();
        crc.update(sql.replace("\r\n", "\n").replace("\r", "\n").getBytes(UTF8));
        return crc.getValue();
    }

    private static void Collections_sort(List<File> scripts) {
        java.util.Collections.sort(scripts, new Comparator<File>() {
            public int compare(File a, File b) {
                return Integer.compare(versao(a), versao(b));
            }
        });
    }

    private static int versao(File f) {
        Matcher m = NOME.matcher(f.getName());
        m.matches();
        return Integer.parseInt(m.group(1));
    }

    private static String resumo(String s) {
        String t = s.trim().replaceAll("\\s+", " ");
        return t.length() > 160 ? t.substring(0, 160) + "..." : t;
    }

    /** Divide um script em comandos, respeitando aspas e comentários. */
    public static final class Sql {

        public static List<String> dividir(String script) {
            List<String> saida = new ArrayList<String>();
            StringBuilder atual = new StringBuilder();
            char aspas = 0;
            int n = script.length();
            for (int i = 0; i < n; i++) {
                char ch = script.charAt(i);
                if (aspas != 0) {
                    atual.append(ch);
                    if (ch == '\\' && aspas != '`' && i + 1 < n) {
                        atual.append(script.charAt(++i)); // escape do MySQL: \' fica dentro do texto
                    } else if (ch == aspas) {
                        if (i + 1 < n && script.charAt(i + 1) == aspas) {
                            atual.append(script.charAt(++i)); // '' dentro de texto
                        } else {
                            aspas = 0;
                        }
                    }
                } else if (ch == '\'' || ch == '"' || ch == '`') {
                    aspas = ch;
                    atual.append(ch);
                } else if (ch == '-' && i + 1 < n && script.charAt(i + 1) == '-') {
                    while (i < n && script.charAt(i) != '\n') i++; // comentário de linha
                    atual.append('\n');
                } else if (ch == ';') {
                    adicionar(saida, atual);
                } else {
                    atual.append(ch);
                }
            }
            adicionar(saida, atual);
            return saida;
        }

        private static void adicionar(List<String> saida, StringBuilder atual) {
            String comando = atual.toString().trim();
            if (!comando.isEmpty()) saida.add(comando);
            atual.setLength(0);
        }
    }
}
